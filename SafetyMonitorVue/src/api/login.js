import request from '@/utils/request'

export async function login(requestData) {
  return request.post('/login', requestData)
}

export async function logout() {
  return request.post('/logout', {}, { silent: true }).catch(() => null)
}