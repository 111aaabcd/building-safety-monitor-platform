import request from '@/utils/request'

export async function selectCateData() {
  const res = await request.post('/equipmentType/queryTreeList', {})
  return res.data || []
}

export async function selectDeviceData(requestData = { pageType: 0 }) {
  const res = await request.post('/equipmentAssets/list', requestData)
  return res.data?.records || []
}

export async function addDevice(requestData) {
  return request.post('/equipmentAssets/save', requestData)
}

export async function delDevice(assetId) {
  return request.post('/equipmentAssets/delete', { assetId })
}