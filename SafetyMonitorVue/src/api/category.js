import request from '@/utils/request'

export async function selectCateData() {
  const res = await request.post('/equipmentType/queryTreeList', {})
  return res.data || []
}

export async function addMsg(requestData) {
  return request.post('/equipmentType/save', requestData)
}

export async function delMsg(typeId) {
  return request.post('/equipmentType/delete', { typeId })
}