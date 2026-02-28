<script setup lang="ts">
import { computed } from 'vue'
import {
  dateZhCN,
  NButton,
  NConfigProvider,
  NLayout,
  NLayoutContent,
  NLayoutFooter,
  NLayoutHeader,
  NMessageProvider,
  NNotificationProvider,
  zhCN,
  type GlobalThemeOverrides,
} from 'naive-ui'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'

type TabItem = {
  label: string
  path: string
}

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const themeOverrides: GlobalThemeOverrides = {
  common: {
    primaryColor: '#d68048',
    primaryColorHover: '#c1713a',
    primaryColorPressed: '#ad6130',
    successColor: '#5d9867',
    warningColor: '#dba14d',
    errorColor: '#cf6b5c',
    borderRadius: '16px',
    fontFamily: "'Outfit', 'Noto Sans SC', 'PingFang SC', 'Microsoft YaHei', sans-serif",
  },
}

const tabs: TabItem[] = [
  { label: '首页', path: '/home' },
  { label: '食材', path: '/ingredients' },
  { label: '识别', path: '/ai/analyze' },
  { label: '菜谱', path: '/ai/recipes' },
]

const showShell = computed(() => route.meta.layout !== 'blank')

const activeTab = computed(() => {
  if (route.path.startsWith('/home')) {
    return '/home'
  }
  if (route.path.startsWith('/ingredients')) {
    return '/ingredients'
  }
  if (route.path.startsWith('/ai/analyze')) {
    return '/ai/analyze'
  }
  if (route.path.startsWith('/ai/recipes')) {
    return '/ai/recipes'
  }
  return '/home'
})

const pageTitle = computed(() => {
  const map: Record<string, string> = {
    '/home': '冰箱概览',
    '/ingredients': '食材清单',
    '/ai/analyze': '拍照识别',
    '/ai/recipes': '菜谱推荐',
  }
  return map[activeTab.value] ?? '厨房管理'
})

const greetingText = computed(() => {
  const hour = new Date().getHours()
  if (hour < 12) {
    return '上午好'
  }
  if (hour < 18) {
    return '下午好'
  }
  return '晚上好'
})

const todayText = computed(() =>
  new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    weekday: 'short',
  }).format(new Date()),
)

function switchTab(path: string): void {
  if (route.path !== path) {
    void router.push(path)
  }
}

function handleLogout(): void {
  authStore.logout()
  void router.push('/login')
}
</script>

<template>
  <n-config-provider :locale="zhCN" :date-locale="dateZhCN" :theme-overrides="themeOverrides">
    <n-message-provider>
      <n-notification-provider>
        <n-layout class="shell-root">
          <template v-if="showShell">
            <div class="page-light light-a" />
            <div class="page-light light-b" />

            <n-layout-header class="shell-header">
              <div class="header-copy">
                <div class="header-tip">Cook · 温馨厨房</div>
                <div class="header-title">{{ pageTitle }}</div>
                <div class="header-date">{{ greetingText }} · {{ todayText }}</div>
              </div>
              <n-button quaternary type="error" class="logout-btn" @click="handleLogout">退出</n-button>
            </n-layout-header>

            <n-layout-content content-style="padding: 12px 12px 96px;">
              <router-view v-slot="{ Component }">
                <transition name="page-rise" mode="out-in">
                  <component :is="Component" />
                </transition>
              </router-view>
            </n-layout-content>

            <n-layout-footer class="shell-tabbar">
              <button
                v-for="item in tabs"
                :key="item.path"
                type="button"
                class="tab-item"
                :class="{ active: activeTab === item.path }"
                @click="switchTab(item.path)"
              >
                {{ item.label }}
              </button>
            </n-layout-footer>
          </template>

          <template v-else>
            <router-view />
          </template>
        </n-layout>
      </n-notification-provider>
    </n-message-provider>
  </n-config-provider>
</template>
