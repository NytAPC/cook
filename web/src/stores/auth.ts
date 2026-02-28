import { defineStore } from 'pinia'

const TOKEN_STORAGE_KEY = 'cook_token'
const USERNAME_STORAGE_KEY = 'cook_username'

type AuthState = {
  token: string
  username: string
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    token: localStorage.getItem(TOKEN_STORAGE_KEY) ?? '',
    username: localStorage.getItem(USERNAME_STORAGE_KEY) ?? '',
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
  },
  actions: {
    setAuth(token: string, username: string): void {
      this.token = token
      this.username = username
      localStorage.setItem(TOKEN_STORAGE_KEY, token)
      localStorage.setItem(USERNAME_STORAGE_KEY, username)
    },
    logout(): void {
      this.token = ''
      this.username = ''
      localStorage.removeItem(TOKEN_STORAGE_KEY)
      localStorage.removeItem(USERNAME_STORAGE_KEY)
    },
  },
})
