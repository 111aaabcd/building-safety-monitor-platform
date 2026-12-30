import request from '@/utils/request'

// 查询环境监测点列表
export async function selectEnvMntData() {
  const response = await request.post('/environmentMonitorPoint/list', {})
  return response.data || []
}

// 保存环境监测点报警阈值配置
export async function updMsg(requestData) {
  return request.post('/environmentMonitorPoint/update', requestData)
}