<script setup lang="ts">
import {
  NButton,
  NCard,
  NDivider,
  NEmpty,
  NInput,
  NSpace,
  NTag,
  NText,
  useMessage,
} from 'naive-ui'
import { ref } from 'vue'
import { suggestRecipes } from '../api/services'
import type { RecipeSuggestion } from '../types'
import { getErrorMessage, isNotifiedError } from '../utils/error-feedback'

const message = useMessage()
const loading = ref(false)
const style = ref('')
const recipes = ref<RecipeSuggestion[]>([])

function applyPreset(text: string): void {
  style.value = text
}

async function handleSuggestRecipes(): Promise<void> {
  loading.value = true
  try {
    const result = await suggestRecipes(style.value)
    recipes.value = result.items
    if (!result.items.length) {
      message.info('当前库存较少，暂时没有可推荐菜谱')
    }
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page-wrap recipe-page">
    <section class="section-head">
      <div>
        <span class="hero-badge">菜谱推荐</span>
        <h2 class="section-title">按库存生成可做菜单</h2>
        <p class="section-subtitle">补充口味和时间要求，结果会更贴近日常做饭习惯。</p>
      </div>
    </section>

    <n-card class="card-soft card-elevate" title="告诉 AI 你的偏好" :bordered="false">
      <n-space vertical :size="12">
        <n-space>
          <n-tag round class="preset-tag" @click="applyPreset('30 分钟内完成，少油少盐')">
            清淡快手
          </n-tag>
          <n-tag round class="preset-tag" @click="applyPreset('适合晚餐，口味偏家常，微辣')">
            家常晚餐
          </n-tag>
          <n-tag round class="preset-tag" @click="applyPreset('高蛋白，控制碳水，适合健身')">
            健身友好
          </n-tag>
        </n-space>
        <n-input
          v-model:value="style"
          type="textarea"
          :autosize="{ minRows: 3, maxRows: 6 }"
          placeholder="例如：20 分钟内完成，适合两人晚餐，不要太辣。"
        />
        <div class="recipe-toolbar">
          <n-button type="primary" :loading="loading" @click="handleSuggestRecipes">生成菜谱</n-button>
        </div>
      </n-space>
    </n-card>

    <n-empty v-if="!recipes.length" class="card-soft recipe-empty" description="生成后会在这里展示菜谱" />

    <section class="recipe-list">
      <n-card
        v-for="item in recipes"
        :key="item.title"
        class="card-soft card-elevate recipe-card"
        :title="item.title"
        :bordered="false"
      >
        <n-space vertical :size="10">
          <n-text>{{ item.description }}</n-text>
          <n-divider style="margin: 0;" />
          <div>
            <div class="recipe-label">需要食材</div>
            <n-space>
              <n-tag v-for="name in item.ingredients" :key="`${item.title}-${name}`" round>{{ name }}</n-tag>
            </n-space>
          </div>
          <div>
            <div class="recipe-label">步骤</div>
            <ol class="recipe-steps">
              <li v-for="(step, index) in item.steps" :key="`${item.title}-${index}`">
                <span class="step-index">{{ index + 1 }}</span>
                <span>{{ step }}</span>
              </li>
            </ol>
          </div>
        </n-space>
      </n-card>
    </section>
  </div>
</template>

<style scoped>
.recipe-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.preset-tag {
  cursor: pointer;
  user-select: none;
}

.recipe-toolbar {
  display: flex;
  justify-content: flex-end;
}

.recipe-empty {
  border-radius: var(--radius-xl);
  padding: 22px 0;
}

.recipe-list {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
}

.recipe-label {
  margin-bottom: 8px;
  font-weight: 700;
  color: #6f4e36;
}

.recipe-steps {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.recipe-steps li {
  display: flex;
  gap: 8px;
  align-items: flex-start;
}

.step-index {
  width: 22px;
  height: 22px;
  flex: 0 0 auto;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #9d5429;
  background: rgba(214, 128, 72, 0.18);
}

@media (min-width: 900px) {
  .recipe-list {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
