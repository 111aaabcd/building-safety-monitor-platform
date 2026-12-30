import request from '@/utils/request'

// 任务 6-3 升降机监测分析：升降机列表
export async function elevatorList() {
  const response = await request.post('/elevator/selectAllElevator', {})
  return response.data || []
}

// 任务 6-3：升降机报警统计与近 30 日报警趋势
export async function elevatorAlarmData(assetId) {
  const response = await request.post(`/elevator/getElevatorAlarmInfo/${assetId}`, {})
  return response.data
}

// 任务 6-3：升降机设备档案与扩展参数
export async function elevatorEqpData(assetId) {
  const response = await request.post(`/equipmentAssets/get/${assetId}`, {})
  return response.data
}

// 任务 6-3：升降机实时工作数据（最新 7 个采样点）
export async function elevatorRealTimeWorkData(assetId) {
  const response = await request.post(`/elevator/getData/${assetId}`, {})
  return response.data || []
}