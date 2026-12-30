import { createStore } from 'vuex'

export default createStore({
  state: {
    token: localStorage.getItem('token') || '',
    user: JSON.parse(localStorage.getItem('user') || 'null')
  },
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    username: (state) => state.user?.username || ''
  },
  mutations: {
    setToken(state, token) {
      state.token = token || ''
      if (token) localStorage.setItem('token', token)
      else localStorage.removeItem('token')
    },
    setUser(state, user) {
      state.user = user || null
      if (user) localStorage.setItem('user', JSON.stringify(user))
      else localStorage.removeItem('user')
    },
    clearToken(state) {
      state.token = ''
      state.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }
})