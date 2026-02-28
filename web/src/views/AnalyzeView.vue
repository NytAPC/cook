<script setup lang="ts">
import dayjs from 'dayjs'
import { computed, ref } from 'vue'
import {
  NAlert,
  NButton,
  NCard,
  NDescriptions,
  NDescriptionsItem,
  NEmpty,
  NSpace,
  NTag,
  useMessage,
} from 'naive-ui'
import { analyzeImage, createIngredient } from '../api/services'
import type { AnalyzeResponse } from '../types'
import { getErrorMessage, isNotifiedError } from '../utils/error-feedback'
import { fileToDataUrl, setIngredientImage } from '../utils/ingredient-image'

const message = useMessage()

const selectedFile = ref<File | null>(null)
const previewUrl = ref('')
const loading = ref(false)
const adding = ref(false)
const result = ref<AnalyzeResponse | null>(null)

const confidenceTagType = computed<'default' | 'success' | 'warning'>(() => {
  if (!result.value) {
    return 'default'
  }
  if (result.value.confidence >= 0.8) {
    return 'success'
  }
  if (result.value.confidence >= 0.55) {
    return 'warning'
  }
  return 'default'
})

function handleFileChange(event: Event): void {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0] ?? null
  selectedFile.value = file
  result.value = null

  if (!file) {
    previewUrl.value = ''
    return
  }
  previewUrl.value = URL.createObjectURL(file)
}

async function handleAnalyze(): Promise<void> {
  if (!selectedFile.value) {
    message.warning('请先选择图片')
    return
  }

  loading.value = true
  try {
    result.value = await analyzeImage(selectedFile.value)
    message.success('识别完成')
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  } finally {
    loading.value = false
  }
}

async function handleAddToFridge(): Promise<void> {
  if (!result.value) {
    return
  }

  adding.value = true
  try {
    const expireDate = dayjs(result.value.estimatedExpireDate).isValid()
      ? dayjs(result.value.estimatedExpireDate).format('YYYY-MM-DD')
      : dayjs().add(3, 'day').format('YYYY-MM-DD')

    const created = await createIngredient({
      name: result.value.name,
      quantity: 1,
      unit: '份',
      expireDate,
      note: `AI 置信度：${result.value.confidence}`,
    })
    if (selectedFile.value) {
      const dataUrl = await fileToDataUrl(selectedFile.value)
      setIngredientImage(created.id, dataUrl)
    }
    message.success('已加入食材清单')
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  } finally {
    adding.value = false
  }
}

function formatDate(value: string): string {
  return value && dayjs(value).isValid() ? dayjs(value).format('YYYY-MM-DD') : '-'
}
</script>

<template>
  <div class="page-wrap analyze-page">
    <section class="section-head">
      <div>
        <span class="hero-badge">图片识别</span>
        <h2 class="section-title">拍一张，就知道是什么食材</h2>
        <p class="section-subtitle">建议单个食材入镜、光线充足，识别会更稳定。</p>
      </div>
    </section>

    <n-card class="card-soft card-elevate" title="上传食材图片" :bordered="false">
      <n-space vertical :size="12">
        <n-alert type="info" :show-icon="false">支持 JPG、PNG、WEBP，图片大小建议 5MB 以内。</n-alert>
        <input class="file-input" type="file" accept="image/*" @change="handleFileChange" />
        <n-space>
          <n-button type="primary" :loading="loading" @click="handleAnalyze">开始识别</n-button>
          <n-button :disabled="!result" :loading="adding" @click="handleAddToFridge">加入食材清单</n-button>
        </n-space>
        <img v-if="previewUrl" class="preview-image" :src="previewUrl" alt="预览图" />
      </n-space>
    </n-card>

    <n-card class="card-soft card-elevate" title="识别结果" :bordered="false">
      <n-empty v-if="!result" description="识别完成后将在这里展示" />
      <n-descriptions v-else bordered label-placement="left" :column="1">
        <n-descriptions-item label="食材名称">{{ result.name }}</n-descriptions-item>
        <n-descriptions-item label="预计保质期">{{ formatDate(result.estimatedExpireDate) }}</n-descriptions-item>
        <n-descriptions-item label="置信度">
          <n-tag round :type="confidenceTagType">{{ result.confidence }}</n-tag>
        </n-descriptions-item>
        <n-descriptions-item label="说明">{{ result.comment }}</n-descriptions-item>
      </n-descriptions>
    </n-card>
  </div>
</template>

<style scoped>
.analyze-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
</style>
