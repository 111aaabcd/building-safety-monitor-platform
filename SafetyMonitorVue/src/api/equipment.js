import request from '@/utils/request'

// 任务 6-1 机械设备总览：全部设备聚合数据
export async function selectAllEquipData() {
  const response = await request.post('/equipmentOverview/selectAllEquipData', {})
  return response.data
}

// 任务 6-1 机械设备总览：按设备类型查询聚合数据
export async function selectEquipDataByType(requestData = {}) {
  const response = await request.post('/equipmentOverview/selectEquipDataByType', requestData)
  return response.data
}

// 任务 6-6 设备上下线记录（分页 + 多条件筛选）
export async function selectOnOffLineData(requestData = {}) {
  const response = await request.post('/equipmentOffline/selectPage', requestData)
  return response.data
}

// 任务 6-7 监测报警记录（分页 + 多条件筛选）
export async function selectAlarmData(requestData = {}) {
  const response = await request.post('/monitorPointAlert/selectPage', requestData)
  return response.data
}

// 任务 6-7 更新报警处理信息
export async function updAlertHandleMsg(requestData = {}) {
  return request.post('/monitorPointAlert/update', requestData)
}