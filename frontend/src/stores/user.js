import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi, familyApi } from '@/api'
import router from '@/router'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const refreshToken = ref(localStorage.getItem('refreshToken') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))
  const currentFamily = ref(JSON.parse(localStorage.getItem('currentFamily') || 'null'))

  const isLoggedIn = computed(() => !!token.value)

  function setAuth(data) {
    token.value = data.accessToken
    refreshToken.value = data.refreshToken
    userInfo.value = data.user
    localStorage.setItem('token', data.accessToken)
    localStorage.setItem('refreshToken', data.refreshToken)
    localStorage.setItem('userInfo', JSON.stringify(data.user))
  }

  function setCurrentFamily(family) {
    currentFamily.value = family
    localStorage.setItem('currentFamily', JSON.stringify(family))
  }

  async function fetchCurrentFamily() {
    try {
      const res = await familyApi.getList()
      if (res.code === 200 && res.data && res.data.length > 0) {
        setCurrentFamily(res.data[0])
        return res.data[0]
      }
    } catch (error) {
      console.error('获取家庭信息失败', error)
    }
    return null
  }

  function logout() {
    token.value = ''
    refreshToken.value = ''
    userInfo.value = null
    currentFamily.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem('userInfo')
    localStorage.removeItem('currentFamily')
    router.push('/login')
  }

  async function login(credentials) {
    const res = await authApi.login(credentials)
    if (res.code === 200) {
      setAuth(res.data)
      await fetchCurrentFamily()
    }
    return res
  }

  async function register(data) {
    const res = await authApi.register(data)
    if (res.code === 200) {
      setAuth(res.data)
      await fetchCurrentFamily()
    }
    return res
  }

  return {
    token,
    refreshToken,
    userInfo,
    currentFamily,
    isLoggedIn,
    setAuth,
    setCurrentFamily,
    fetchCurrentFamily,
    logout,
    login,
    register
  }
})
