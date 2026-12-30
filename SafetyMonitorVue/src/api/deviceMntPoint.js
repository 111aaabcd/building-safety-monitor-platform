import request from '@/utils/request'

// 分页查询设备监测点
export async function selectPointData(requestData) {
  const response = await request.post('/equipmentMonitorPoint/list', requestData)
  return response.data
}

// 查询全部设备，用于“所属设备”下拉筛选与弹窗选择
export async function selectDeviceData() {
  const response = await request.post('/equipmentAssets/list', {})
  return response.data?.records || []
}

// 新增或修改监测点
export async function addPoint(requestData) {
  return request.post('/equipmentMonitorPoint/saveOrUpdate', requestData)
}

// 删除监测点
export async function delPoint(pointId) {
  return request.post('/equipmentMonitorPoint/delete', { id: pointId })
}