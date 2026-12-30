import request from '@/utils/request'

// 任务 6-4 高支模监测分析：高支模设备列表
export async function highFList() {
  const response = await request.post('/hfAndDfp/hfList', {})
  return response.data || []
}

// 任务 6-5 深基坑监测分析：深基坑设备列表
export async function deepEList() {
  const response = await request.post('/hfAndDfp/dfpList', {})
  return response.data || []
}

// 任务 6-4 / 6-5：高支模或深基坑实时监测数据（最新数据在数组第 0 项）
export async function hfAndDData(assetId) {
  const response = await request.post(`/hfAndDfp/monitor/${assetId}`, {})
  return response.data || null
}

// 任务 6-4 / 6-5：近 7 天预警报警趋势与累计报警类型占比
export async function hfAndDAlarmData(assetId) {
  const response = await request.post(`/hfAndDfp/alarm/${assetId}`, {})
  return response.data || null
}