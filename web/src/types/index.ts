export type LoginRequest = {
  username: string
  password: string
}

export type LoginResponse = {
  tokenName: string
  tokenValue: string
  userId: number
  username: string
}

export type Ingredient = {
  id: number
  name: string
  quantity: number
  unit: string
  expireDate: string
  note: string
  createdAt: string
  updatedAt: string
}

export type IngredientUpsertRequest = {
  name: string
  quantity: number
  unit: string
  expireDate: string
  note: string
}

export type AnalyzeResponse = {
  name: string
  estimatedExpireDate: string
  confidence: number
  comment: string
}

export type RecipeSuggestion = {
  title: string
  description: string
  ingredients: string[]
  steps: string[]
}

export type RecipeResponse = {
  items: RecipeSuggestion[]
}
