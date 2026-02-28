import type {
  AnalyzeResponse,
  Ingredient,
  IngredientUpsertRequest,
  LoginRequest,
  LoginResponse,
  RecipeResponse,
} from '../types'
import { http } from './http'

function asRecord(value: unknown): Record<string, unknown> {
  return value && typeof value === 'object' ? (value as Record<string, unknown>) : {}
}

function pickString(target: Record<string, unknown>, keys: string[]): string {
  for (const key of keys) {
    const value = target[key]
    if (typeof value === 'string' && value.trim()) {
      return value.trim()
    }
  }
  return ''
}

function pickNumber(target: Record<string, unknown>, keys: string[]): number {
  for (const key of keys) {
    const value = target[key]
    if (typeof value === 'number' && Number.isFinite(value)) {
      return value
    }
    if (typeof value === 'string' && value.trim() && Number.isFinite(Number(value))) {
      return Number(value)
    }
  }
  return 0
}

function normalizeLoginResponse(payload: unknown): LoginResponse {
  const source = asRecord(payload)
  const level1 = asRecord(source.data)
  const level2 = asRecord(level1.data)
  const user0 = asRecord(source.user)
  const user1 = asRecord(level1.user)
  const candidates = [source, level1, level2, user0, user1]

  let tokenValue = ''
  for (const item of candidates) {
    tokenValue = pickString(item, ['tokenValue', 'token', 'accessToken', 'access_token'])
    if (tokenValue) {
      break
    }
  }
  if (!tokenValue) {
    throw new Error('登录响应缺少 token，请检查后端登录接口返回结构')
  }

  let tokenName = ''
  for (const item of candidates) {
    tokenName = pickString(item, ['tokenName', 'token_name', 'header'])
    if (tokenName) {
      break
    }
  }

  let username = ''
  for (const item of candidates) {
    username = pickString(item, ['username', 'userName', 'nickname', 'nickName'])
    if (username) {
      break
    }
  }

  let userId = 0
  for (const item of candidates) {
    userId = pickNumber(item, ['userId', 'id', 'uid'])
    if (userId) {
      break
    }
  }

  return {
    tokenName: tokenName || 'satoken',
    tokenValue,
    userId,
    username,
  }
}

export async function login(payload: LoginRequest): Promise<LoginResponse> {
  const { data } = await http.post<unknown>('/auth/login', payload)
  return normalizeLoginResponse(data)
}

export async function register(payload: LoginRequest): Promise<LoginResponse> {
  const { data } = await http.post<unknown>('/auth/register', payload)
  return normalizeLoginResponse(data)
}

export async function listIngredients(): Promise<Ingredient[]> {
  const { data } = await http.get<Ingredient[]>('/ingredients')
  return data
}

export async function createIngredient(payload: IngredientUpsertRequest): Promise<Ingredient> {
  const { data } = await http.post<Ingredient>('/ingredients', payload)
  return data
}

export async function updateIngredient(
  id: number,
  payload: IngredientUpsertRequest,
): Promise<Ingredient> {
  const { data } = await http.put<Ingredient>(`/ingredients/${id}`, payload)
  return data
}

export async function deleteIngredient(id: number): Promise<void> {
  await http.delete(`/ingredients/${id}`)
}

export async function analyzeImage(file: File): Promise<AnalyzeResponse> {
  const formData = new FormData()
  formData.append('image', file)
  const { data } = await http.post<AnalyzeResponse>('/ai/analyze-image', formData)
  return data
}

export async function suggestRecipes(style: string): Promise<RecipeResponse> {
  const { data } = await http.post<RecipeResponse>('/ai/recipes', { style })
  return data
}
