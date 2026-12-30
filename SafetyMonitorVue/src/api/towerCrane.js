import request from '@/utils/request'

// 任务 6-2 塔机监测分析：塔吊列表
export async function towerList() {
  const response = await request.post('/tower/selectAllTower', {})
  return response.data || []
}

// 任务 6-2：塔吊报警统计与近 30 日报警趋势
export async function towerAlarmData(assetId) {
  const response = await request.post(`/tower/getTowerAlarmInfo/${assetId}`, {})
  return response.data
}

// 任务 6-2：塔吊设备档案与扩展参数
export async function towerEqpData(assetId) {
  const response = await request.post(`/equipmentAssets/get/${assetId}`, {})
  return response.data
}

// 任务 6-2：塔吊今日工作状态
export async function towerWorkInfoData(assetId) {
  const response = await request.post(`/tower/getTowerWorkInfo/${assetId}`, {})
  return response.data
}

// 任务 6-2：塔吊实时工作数据（最新 7 个采样点）
export async function towerRealTimeWorkData(assetId) {
  const response = await request.post(`/tower/getData/${assetId}`, {})
  return response.data || []
}