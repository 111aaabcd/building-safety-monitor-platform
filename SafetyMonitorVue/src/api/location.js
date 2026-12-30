import request from '@/utils/request'

export async function selectLocatData() {
  const res = await request.post('/equipmentLocation/queryTreeList', {})
  return res.data || []
}

export async function addMsg(requestData) {
  return request.post('/equipmentLocation/save', requestData)
}

export async function delMsg(locationId) {
  return request.post('/equipmentLocation/delete', { locationId })
}