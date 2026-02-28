<script setup lang="ts">
import dayjs from 'dayjs'
import { computed, onMounted, ref } from 'vue'
import { NButton, NCard, NEmpty, NSpace, NTag, useMessage } from 'naive-ui'
import { useRouter } from 'vue-router'
import { listIngredients } from '../api/services'
import type { Ingredient } from '../types'
import { getErrorMessage, isNotifiedError } from '../utils/error-feedback'

const router = useRouter()
const message = useMessage()

const loading = ref(false)
const ingredients = ref<Ingredient[]>([])

const totalCount = computed(() => ingredients.value.length)

const expiredCount = computed(() =>
  ingredients.value.filter((item) => daysToExpire(item.expireDate) < 0).length,
)

const expiringSoonCount = computed(() =>
  ingredients.value.filter((item) => {
    const days = daysToExpire(item.expireDate)
    return days >= 0 && days <= 3
  }).length,
)

const healthyRate = computed(() => {
  if (totalCount.value === 0) {
    return 100
  }
  const rate = ((totalCount.value - expiredCount.value) / totalCount.value) * 100
  return Number(rate.toFixed(1))
})

const reminderList = computed(() =>
  ingredients.value
    .filter((item) => daysToExpire(item.expireDate) <= 3)
    .sort((a, b) => dayjs(a.expireDate).valueOf() - dayjs(b.expireDate).valueOf())
    .slice(0, 6),
)

function daysToExpire(expireDate: string): number {
  return dayjs(expireDate).startOf('day').diff(dayjs().startOf('day'), 'day')
}

function expireLabel(expireDate: string): string {
  const days = daysToExpire(expireDate)
  if (days < 0) {
    return `已过期 ${Math.abs(days)} 天`
  }
  if (days === 0) {
    return '今天到期'
  }
  return `剩余 ${days} 天`
}

function expireTagType(expireDate: string): 'error' | 'warning' | 'success' {
  const days = daysToExpire(expireDate)
  if (days < 0) {
    return 'error'
  }
  if (days <= 3) {
    return 'warning'
  }
  return 'success'
}

function formatDate(value: string): string {
  return dayjs(value).isValid() ? dayjs(value).format('YYYY-MM-DD') : '-'
}

async function loadStats(): Promise<void> {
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

function go(path: string): void {
  void router.push(path)
}

onMounted(() => {
  void loadStats()
})
</script>

<template>
  <div class="page-wrap home-page">
    <section class="section-head">
      <div>
        <span class="hero-badge">今日库存概览</span>
        <h2 class="section-title">先看库存，再做决定</h2>
        <p class="section-subtitle">重点关注快过期与已过期食材，减少浪费。</p>
      </div>
      <n-button round :loading="loading" @click="loadStats">刷新数据</n-button>
    </section>

    <section class="metrics-strip">
      <n-card class="card-soft metric-chip total" :bordered="false" content-style="padding: 10px 12px;">
        <div class="metric-label">总食材</div>
        <div class="metric-value">{{ totalCount }}</div>
      </n-card>
      <n-card class="card-soft metric-chip soon" :bordered="false" content-style="padding: 10px 12px;">
        <div class="metric-label">快过期</div>
        <div class="metric-value">{{ expiringSoonCount }}</div>
        <div class="metric-sub">3 天内</div>
      </n-card>
      <n-card class="card-soft metric-chip expired" :bordered="false" content-style="padding: 10px 12px;">
        <div class="metric-label">已过期</div>
        <div class="metric-value">{{ expiredCount }}</div>
        <div class="metric-sub">待处理</div>
      </n-card>
      <n-card class="card-soft metric-chip healthy" :bordered="false" content-style="padding: 10px 12px;">
        <div class="metric-label">健康度</div>
        <div class="metric-value">{{ healthyRate }}%</div>
      </n-card>
    </section>

    <n-card class="card-soft card-elevate" title="近期提醒" :bordered="false">
      <n-empty v-if="!reminderList.length" description="暂无需要提醒的食材" />
      <div v-else class="reminder-list">
        <article v-for="item in reminderList" :key="item.id" class="reminder-item">
          <div class="reminder-main">
            <div class="reminder-title">{{ item.name }}</div>
            <div class="reminder-desc">
              {{ item.quantity }}{{ item.unit }} · 到期日 {{ formatDate(item.expireDate) }}
            </div>
          </div>
          <n-tag round :type="expireTagType(item.expireDate)">
            {{ expireLabel(item.expireDate) }}
          </n-tag>
        </article>
      </div>
    </n-card>

    <n-card class="card-soft card-elevate" title="快捷操作" :bordered="false">
      <n-space vertical :size="10">
        <button class="quick-action" type="button" @click="go('/ingredients')">
          <div class="quick-title">管理食材清单</div>
          <div class="quick-desc">新增、编辑、删除库存</div>
        </button>
        <button class="quick-action" type="button" @click="go('/ai/analyze')">
          <div class="quick-title">拍照识别食材</div>
          <div class="quick-desc">上传图片，自动识别并估算保质期</div>
        </button>
        <button class="quick-action" type="button" @click="go('/ai/recipes')">
          <div class="quick-title">生成可做菜谱</div>
          <div class="quick-desc">基于当前食材给出做饭建议</div>
        </button>
      </n-space>
    </n-card>
  </div>
</template>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.metrics-strip {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 2px;
  scrollbar-width: none;
}

.metrics-strip::-webkit-scrollbar {
  display: none;
}

.metric-chip {
  min-width: 118px;
  flex: 1 0 118px;
}

.metric-label {
  font-size: 12px;
  color: var(--ink-soft);
}

.metric-value {
  margin-top: 4px;
  font-size: 26px;
  line-height: 1;
  font-weight: 800;
  color: #3d3025;
}

.metric-sub {
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink-soft);
}

.metric-chip.total {
  background: linear-gradient(160deg, rgba(255, 243, 228, 0.94), rgba(255, 252, 246, 0.9));
}

.metric-chip.soon {
  background: linear-gradient(160deg, rgba(255, 233, 204, 0.94), rgba(255, 249, 239, 0.9));
}

.metric-chip.expired {
  background: linear-gradient(160deg, rgba(255, 228, 220, 0.94), rgba(255, 247, 244, 0.9));
}

.metric-chip.healthy {
  background: linear-gradient(160deg, rgba(228, 245, 220, 0.94), rgba(247, 252, 243, 0.9));
}

.reminder-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.reminder-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px;
  border: 1px solid var(--line-soft);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.75);
}

.reminder-main {
  min-width: 0;
}

.reminder-title {
  font-size: 15px;
  font-weight: 700;
  color: #433429;
}

.reminder-desc {
  margin-top: 2px;
  font-size: 12px;
  color: var(--ink-soft);
}

.quick-action {
  width: 100%;
  text-align: left;
  border: 1px solid var(--line-soft);
  border-radius: 14px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.7);
  color: inherit;
}

.quick-title {
  font-size: 15px;
  font-weight: 700;
  color: #453527;
}

.quick-desc {
  margin-top: 3px;
  font-size: 12px;
  color: var(--ink-soft);
}

@media (min-width: 768px) {
  .metrics-strip {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    overflow: visible;
    gap: 10px;
  }

  .metric-chip {
    min-width: 0;
    flex: unset;
  }
}
</style>
