import { defineStore } from 'pinia'
import { ref } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'

export const http = axios.create({
  baseURL: '/api'
})

export type UserProfile = {
  id: number
  username: string
  role: string
  fullName: string
  email: string
  institution: string
  positionType: string
  title?: string
  experience?: string
  phone?: string
  status: string
}

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('bsptp-token') || '')
  const currentUser = ref<UserProfile | null>(null)
  const router = useRouter()

  function setToken(newToken: string) {
    token.value = newToken
    localStorage.setItem('bsptp-token', newToken)
  }

  function clearToken() {
    token.value = ''
    currentUser.value = null
    localStorage.removeItem('bsptp-token')
  }

  async function fetchUser() {
    if (!token.value) return null
    try {
      const { data } = await http.get<UserProfile>('/auth/me')
      currentUser.value = data
      return data
    } catch {
      clearToken()
      if (router) router.push('/login')
      return null
    }
  }

  function logout() {
    clearToken()
    if (router) router.push('/login')
  }

  return { token, currentUser, setToken, clearToken, fetchUser, logout }
})

// Setup Axios Interceptor
http.interceptors.request.use((config) => {
  const token = localStorage.getItem('bsptp-token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})
