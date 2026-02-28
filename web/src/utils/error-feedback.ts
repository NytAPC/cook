import { createDiscreteApi } from 'naive-ui'

export type NotifiedError = Error & {
  notified?: boolean
}

const { dialog } = createDiscreteApi(['dialog'])

let activeDialogKey = ''

function normalizeMessage(message: string): string {
  const trimmed = message.trim()
  return trimmed || '请求失败，请稍后重试'
}

export function showErrorDialog(message: string, title = '请求失败'): void {
  const normalizedMessage = normalizeMessage(message)
  const dialogKey = `${title}:${normalizedMessage}`
  if (activeDialogKey === dialogKey) {
    return
  }

  activeDialogKey = dialogKey
  dialog.error({
    title,
    content: normalizedMessage,
    positiveText: '我知道了',
    maskClosable: false,
    onClose: () => {
      activeDialogKey = ''
    },
    onPositiveClick: () => {
      activeDialogKey = ''
    },
  })
}

export function createNotifiedError(message: string): NotifiedError {
  const error = new Error(normalizeMessage(message)) as NotifiedError
  error.notified = true
  return error
}

export function isNotifiedError(error: unknown): boolean {
  return Boolean(error && typeof error === 'object' && (error as NotifiedError).notified)
}

export function getErrorMessage(error: unknown): string {
  if (error instanceof Error && error.message.trim()) {
    return error.message.trim()
  }
  return '请求失败，请稍后重试'
}
