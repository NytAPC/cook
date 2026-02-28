<script setup lang="ts">
import { reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NForm,
  NFormItem,
  NGi,
  NGrid,
  NInput,
  NSpace,
  NTag,
  useMessage,
} from 'naive-ui'
import { useRoute, useRouter } from 'vue-router'
import { login, register } from '../api/services'
import { useAuthStore } from '../stores/auth'
import { getErrorMessage, isNotifiedError } from '../utils/error-feedback'

const message = useMessage()
const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const loading = ref(false)
const registerLoading = ref(false)
const formModel = reactive({
  username: '',
  password: '',
})

function resolveRedirectPath(): string {
  const redirect = route.query.redirect
  if (typeof redirect === 'string' && redirect.startsWith('/') && redirect !== '/login') {
    return redirect
  }
  return '/home'
}

function validateForm(): boolean {
  if (!formModel.username.trim() || !formModel.password.trim()) {
    message.warning('请输入用户名和密码')
    return false
  }
  return true
}

async function handleLogin(): Promise<void> {
  if (!validateForm()) {
    return
  }
  loading.value = true
  try {
    const result = await login(formModel)
    authStore.setAuth(result.tokenValue, result.username || formModel.username)
    await router.replace(resolveRedirectPath())
    message.success('登录成功')
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  } finally {
    loading.value = false
  }
}

async function handleRegister(): Promise<void> {
  if (!validateForm()) {
    return
  }
  registerLoading.value = true
  try {
    const result = await register(formModel)
    authStore.setAuth(result.tokenValue, result.username || formModel.username)
    await router.replace('/home')
    message.success('注册成功，已自动登录')
  } catch (error) {
    if (!isNotifiedError(error)) {
      message.error(getErrorMessage(error))
    }
  } finally {
    registerLoading.value = false
  }
}
</script>

<template>
  <div class="page-wrap login-page">
    <n-grid :cols="24" :x-gap="12" :y-gap="12">
      <n-gi :span="24" :md="13">
        <n-card class="card-soft card-elevate login-intro" :bordered="false">
          <n-space vertical :size="12">
            <span class="hero-badge">厨房食材助手</span>
            <h1 class="section-title">把冰箱管理变简单</h1>
            <p class="section-subtitle">
              拍照识别食材、追踪保质期、生成可做菜谱。
              每次做饭前，先看一眼库存，避免浪费。
            </p>
            <n-space>
              <n-tag round size="small">移动端优先</n-tag>
              <n-tag round size="small" type="success">温馨风格</n-tag>
              <n-tag round size="small" type="warning">快速记录</n-tag>
            </n-space>
          </n-space>
        </n-card>
      </n-gi>

      <n-gi :span="24" :md="11">
        <n-card class="card-soft card-elevate login-form" title="欢迎回来" :bordered="false">
          <n-form label-placement="top">
            <n-form-item label="用户名">
              <n-input
                v-model:value="formModel.username"
                placeholder="请输入用户名"
                maxlength="32"
                clearable
              />
            </n-form-item>
            <n-form-item label="密码">
              <n-input
                v-model:value="formModel.password"
                type="password"
                show-password-on="click"
                placeholder="请输入密码"
                maxlength="64"
                @keyup.enter="handleLogin"
              />
            </n-form-item>
            <n-space justify="end">
              <n-button :loading="registerLoading" @click="handleRegister">注册</n-button>
              <n-button type="primary" :loading="loading" @click="handleLogin">登录</n-button>
            </n-space>
          </n-form>
        </n-card>
      </n-gi>
    </n-grid>
  </div>
</template>

<style scoped>
.login-page {
  padding: 18px 0 20px;
}

.login-intro {
  background:
    radial-gradient(circle at 0% 0%, rgba(214, 128, 72, 0.24), transparent 42%),
    radial-gradient(circle at 92% 0%, rgba(93, 152, 103, 0.2), transparent 35%),
    rgba(255, 253, 249, 0.86);
  min-height: 100%;
}

.login-form {
  background: rgba(255, 252, 248, 0.92);
}
</style>
