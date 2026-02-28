<script setup lang="ts">
import dayjs from 'dayjs'
import { computed, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NEmpty,
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NModal,
  NRadioButton,
  NRadioGroup,
  NSpace,
  NTag,
  useMessage,
} from 'naive-ui'
import {
  analyzeImage,
  createIngredient,
  deleteIngredient,
  listIngredients,
  updateIngredient,
} from '../api/services'
import type { AnalyzeResponse, Ingredient, IngredientUpsertRequest } from '../types'
import { getErrorMessage, isNotifiedError } from '../utils/error-feedback'
import {
  fileToDataUrl,
  getIngredientImage,
  removeIngredientImage,
  setIngredientImage,
} from '../utils/ingredient-image'

type FilterMode = 'all' | 'soon' | 'expired'

const SWIPE_ACTION_WIDTH = 132

const message = useMessage()

const loading = ref(false)
const saving = ref(false)
const showModal = ref(false)
const editingId = ref<number | null>(null)
const filterMode = ref<FilterMode>('all')
const ingredients = ref<Ingredient[]>([])

const swipeOffsets = reactive<Record<number, number>>({})
const openedSwipeId = ref<number | null>(null)
const touchState = reactive({
  id: null as number | null,
  startX: 0,
  startY: 0,
  moved: false,
})

const showImageModal = ref(false)
const previewImageTitle = ref('')
const previewImageSource = ref('')

const aiAnalyzing = ref(false)
const aiFile = ref<File | null>(null)
const aiPreviewUrl = ref('')
const aiResult = ref<AnalyzeResponse | null>(null)

const formModel = reactive<IngredientUpsertRequest>({
  name: '',
  quantity: 1,
  unit: '份',
  expireDate: '',
  note: '',
})

const isEditing = computed(() => editingId.value !== null)

const filteredIngredients = computed(() => {
  if (filterMode.value === 'all') {
    return ingredients.value
  }
  if (filterMode.value === 'soon') {
    return ingredients.value.filter((item) => {
      const days = daysToExpire(item.expireDate)
      return days >= 0 && days <= 3
    })
  }
  return ingredients.value.filter((item) => daysToExpire(item.expireDate) < 0)
})

function daysToExpire(dateValue: string): number {
  if (!dayjs(dateValue).isValid()) {
    return 9999
  }
  return dayjs(dateValue).startOf('day').diff(dayjs().startOf('day'), 'day')
}

function formatDate(value: string): string {
  return value ? dayjs(value).format('YYYY-MM-DD') : '-'
}

function formatDateTime(value: string): string {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
}

function expiryTagMeta(value: string): { type: 'default' | 'warning' | 'error'; text: string } {
  const days = daysToExpire(value)
  if (days < 0) {
    return { type: 'error', text: `已过期 ${Math.abs(days)} 天` }
  }
  if (days === 0) {
    return { type: 'warning', text: '今天到期' }
  }
  if (days <= 3) {
    return { type: 'warning', text: `剩余 ${days} 天` }
  }
  return { type: 'default', text: `到期 ${formatDate(value)}` }
}

function getSwipeOffset(id: number): number {
  return swipeOffsets[id] ?? 0
}

function closeOtherSwipes(keepId?: number): void {
  for (const key of Object.keys(swipeOffsets)) {
    const id = Number(key)
    if (keepId === undefined || id !== keepId) {
      swipeOffsets[id] = 0
    }
  }
}

function handleItemTouchStart(id: number, event: TouchEvent): void {
  const touch = event.touches[0]
  if (!touch) {
    return
  }
  touchState.id = id
  touchState.startX = touch.clientX
  touchState.startY = touch.clientY
  touchState.moved = false

  if (openedSwipeId.value !== id) {
    closeOtherSwipes(id)
  }
}

function handleItemTouchMove(id: number, event: TouchEvent): void {
  if (touchState.id !== id) {
    return
  }

  const touch = event.touches[0]
  if (!touch) {
    return
  }
  const dx = touch.clientX - touchState.startX
  const dy = touch.clientY - touchState.startY

  if (Math.abs(dx) < 6 && Math.abs(dy) < 6) {
    return
  }

  if (Math.abs(dx) <= Math.abs(dy)) {
    return
  }

  touchState.moved = true

  const base = openedSwipeId.value === id ? -SWIPE_ACTION_WIDTH : 0
  const next = Math.min(0, Math.max(-SWIPE_ACTION_WIDTH, base + dx))
  swipeOffsets[id] = next
}

function handleItemTouchEnd(id: number): void {
  if (touchState.id !== id) {
    return
  }

  const offset = getSwipeOffset(id)
  if (offset <= -SWIPE_ACTION_WIDTH / 2) {
    swipeOffsets[id] = -SWIPE_ACTION_WIDTH
    openedSwipeId.value = id
    closeOtherSwipes(id)
  } else {
    swipeOffsets[id] = 0
    if (openedSwipeId.value === id) {
      openedSwipeId.value = null
    }
  }

  touchState.id = null
}

function handleItemClick(item: Ingredient): void {
  if (touchState.moved) {
    touchState.moved = false
    return
  }

  if (openedSwipeId.value === item.id) {
    swipeOffsets[item.id] = 0
    openedSwipeId.value = null
    return
  }

  previewImageTitle.value = item.name
  previewImageSource.value = getIngredientImage(item.id)
  showImageModal.value = true
}

function resetAiAssist(): void {
  aiFile.value = null
  aiResult.value = null
  if (aiPreviewUrl.value) {
    URL.revokeObjectURL(aiPreviewUrl.value)
  }
  aiPreviewUrl.value = ''
}

function resetForm(): void {
  formModel.name = ''
  formModel.quantity = 1
  formModel.unit = '份'
  formModel.expireDate = ''
  formModel.note = ''
}

function openCreateModal(): void {
  editingId.value = null
  resetForm()
  resetAiAssist()
  showModal.value = true
}

function openEditModal(item: Ingredient): void {
  editingId.value = item.id
  formModel.name = item.name
  formModel.quantity = item.quantity
  formModel.unit = item.unit
  formModel.expireDate = item.expireDate
  formModel.note = item.note
  resetAiAssist()
  showModal.value = true
}

function handleAiFileChange(event: Event): void {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0] ?? null
  aiFile.value = file
  aiResult.value = null

  if (aiPreviewUrl.value) {
    URL.revokeObjectURL(aiPreviewUrl.value)
    aiPreviewUrl.value = ''
  }
  if (file) {
    aiPreviewUrl.value = URL.createObjectURL(file)
  }
}

async function handleAiRecognize(): Promise<void> {
  if (!aiFile.value) {
    message.warning('请先选择图片')
    return
  }

  aiAnalyzing.value = true
  try {
    const result = await analyzeImage(aiFile.value)
    aiResult.value = result
    if (result.name?.trim()) {
      formModel.name = result.name.trim()
    }
    if (dayjs(result.estimatedExpireDate).isValid()) {
      formModel.expireDate = dayjs(result.estimatedExpireDate).format('YYYY-MM-DD')
    }
    if (!formModel.note.trim() && result.comment?.trim()) {
      formModel.note = `AI识别：${result.comment.trim()}（置信度 ${result.confidence}）`
    }
    message.success('识别完成，已自动填充')
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  } finally {
    aiAnalyzing.value = false
  }
}

async function loadIngredients(): Promise<void> {
  loading.value = true
  try {
    ingredients.value = await listIngredients()
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  } finally {
    loading.value = false
  }
}

async function handleSubmit(): Promise<void> {
  if (!formModel.name.trim() || !formModel.expireDate) {
    message.warning('请填写食材名称和保质期')
    return
  }

  saving.value = true
  try {
    if (isEditing.value && editingId.value !== null) {
      const updated = await updateIngredient(editingId.value, formModel)
      if (aiFile.value) {
        const dataUrl = await fileToDataUrl(aiFile.value)
        setIngredientImage(updated.id, dataUrl)
      }
      message.success('食材已更新')
    } else {
      const created = await createIngredient(formModel)
      if (aiFile.value) {
        const dataUrl = await fileToDataUrl(aiFile.value)
        setIngredientImage(created.id, dataUrl)
      }
      message.success('食材已添加')
    }

    showModal.value = false
    resetAiAssist()
    await loadIngredients()
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  } finally {
    saving.value = false
  }
}

async function handleDelete(id: number): Promise<void> {
  try {
    await deleteIngredient(id)
    removeIngredientImage(id)
    message.success('食材已删除')
    await loadIngredients()
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  }
}

onMounted(() => {
  void loadIngredients()
})
</script>

<template>
  <div class="page-wrap ingredient-page">
    <section class="section-head">
      <div>
        <span class="hero-badge">食材列表</span>
        <h2 class="section-title">左滑操作，点击看图</h2>
        <p class="section-subtitle">列表仅保留核心信息：名称、加入时间、到期时间。</p>
      </div>
      <n-button type="primary" round @click="openCreateModal">新增食材</n-button>
    </section>

    <n-card class="card-soft card-elevate toolbar-card" :bordered="false">
      <div class="toolbar-row">
        <n-radio-group v-model:value="filterMode" size="small">
          <n-space>
            <n-radio-button value="all">全部</n-radio-button>
            <n-radio-button value="soon">快过期</n-radio-button>
            <n-radio-button value="expired">已过期</n-radio-button>
          </n-space>
        </n-radio-group>
        <n-button secondary :loading="loading" @click="loadIngredients">刷新</n-button>
      </div>
    </n-card>

    <n-empty
      v-if="!loading && !filteredIngredients.length"
      class="card-soft empty-card"
      description="暂无食材，点击右上角新增"
    />

    <section v-else class="ingredient-list">
      <article
        v-for="item in filteredIngredients"
        :key="item.id"
        class="swipe-item"
      >
        <div class="swipe-actions">
          <button type="button" class="swipe-btn edit" @click.stop="openEditModal(item)">编辑</button>
          <button type="button" class="swipe-btn delete" @click.stop="handleDelete(item.id)">删除</button>
        </div>
        <div
          class="swipe-content card-soft card-elevate"
          :style="{ transform: `translateX(${getSwipeOffset(item.id)}px)` }"
          @touchstart="handleItemTouchStart(item.id, $event)"
          @touchmove="handleItemTouchMove(item.id, $event)"
          @touchend="handleItemTouchEnd(item.id)"
          @click="handleItemClick(item)"
        >
          <div class="item-head">
            <div class="item-name">{{ item.name }}</div>
            <n-tag round :type="expiryTagMeta(item.expireDate).type">{{ expiryTagMeta(item.expireDate).text }}</n-tag>
          </div>
          <div class="item-time">加入时间：{{ formatDateTime(item.createdAt) }}</div>
          <div class="item-time">到期时间：{{ formatDate(item.expireDate) }}</div>
        </div>
      </article>
    </section>

    <n-modal
      v-model:show="showModal"
      preset="dialog"
      :title="isEditing ? '编辑食材' : '新增食材'"
      positive-text="保存"
      negative-text="取消"
      :positive-button-props="{ loading: saving }"
      @positive-click="handleSubmit"
    >
      <n-space vertical :size="12" style="margin-top: 8px;">
        <n-card v-if="!isEditing" class="card-soft ai-assist-card" :bordered="false" content-style="padding: 10px;">
          <n-space vertical :size="8">
            <div class="ai-title">拍照识别后自动填充</div>
            <input class="file-input" type="file" accept="image/*" capture="environment" @change="handleAiFileChange" />
            <n-space align="center">
              <n-button type="primary" size="small" :loading="aiAnalyzing" @click="handleAiRecognize">
                AI 识别并填充
              </n-button>
              <n-tag v-if="aiResult" round type="success">置信度 {{ aiResult.confidence }}</n-tag>
            </n-space>
            <img v-if="aiPreviewUrl" class="ai-preview" :src="aiPreviewUrl" alt="识别预览图" />
          </n-space>
        </n-card>

        <n-form label-placement="top">
          <n-form-item label="食材名称">
            <n-input v-model:value="formModel.name" placeholder="例如：鸡胸肉" />
          </n-form-item>

          <div class="mobile-stack">
            <n-form-item label="数量" style="margin: 0;">
              <n-input-number v-model:value="formModel.quantity" :min="0.1" style="width: 100%;" />
            </n-form-item>
            <n-form-item label="单位" style="margin: 0;">
              <n-input v-model:value="formModel.unit" placeholder="份 / 克 / 盒" />
            </n-form-item>
          </div>

          <n-form-item label="保质期" style="margin-top: 12px;">
            <input v-model="formModel.expireDate" class="native-date-input" type="date" />
          </n-form-item>

          <n-form-item label="备注">
            <n-input
              v-model:value="formModel.note"
              type="textarea"
              :autosize="{ minRows: 2, maxRows: 4 }"
              placeholder="可填写品牌、位置、处理方式"
            />
          </n-form-item>
        </n-form>
      </n-space>
    </n-modal>

    <n-modal v-model:show="showImageModal" preset="dialog" :title="previewImageTitle" positive-text="关闭">
      <n-empty v-if="!previewImageSource" description="暂无食品图片" />
      <img v-else class="preview-modal-image" :src="previewImageSource" alt="食品图片" />
    </n-modal>
  </div>
</template>

<style scoped>
.ingredient-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.toolbar-card {
  margin-top: 2px;
}

.toolbar-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.ingredient-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.swipe-item {
  position: relative;
  border-radius: var(--radius-xl);
  overflow: hidden;
  background: #fffcf8;
  isolation: isolate;
}

.swipe-actions {
  position: absolute;
  top: 0;
  right: 0;
  bottom: 0;
  width: 132px;
  display: grid;
  grid-template-columns: 1fr 1fr;
  z-index: 0;
  border-radius: inherit;
  overflow: hidden;
}

.swipe-btn {
  border: 0;
  color: #fff;
  font-size: 13px;
  font-weight: 700;
}

.swipe-btn.edit {
  background: #d29a50;
}

.swipe-btn.delete {
  background: #d66a5c;
}

.swipe-content {
  position: relative;
  z-index: 1;
  padding: 12px;
  background: #fffcf8;
  border-radius: inherit;
  transition: transform 0.2s ease;
}

.item-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.item-name {
  font-size: 17px;
  font-weight: 800;
  color: #3d2e22;
}

.item-time {
  margin-top: 6px;
  font-size: 12px;
  color: var(--ink-soft);
}

.empty-card {
  border-radius: var(--radius-xl);
  padding: 22px 0;
}

.ai-assist-card {
  border-radius: 14px;
  background: linear-gradient(160deg, rgba(255, 240, 224, 0.92), rgba(255, 252, 246, 0.86));
}

.ai-title {
  font-size: 13px;
  font-weight: 700;
  color: #8e4d24;
}

.ai-preview {
  width: 100%;
  border: 1px solid var(--line-soft);
  border-radius: 12px;
}

.preview-modal-image {
  width: 100%;
  border-radius: 12px;
  border: 1px solid var(--line-soft);
}
</style>
