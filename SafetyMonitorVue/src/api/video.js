import request from '@/utils/request'

// 查询摄像头 / 视频监控设备列表
export async function selectVideoData(requestData = {}) {
  const response = await request.post('/camera/list', requestData, {
    headers: {
      'Admin-Token': window.localStorage.token,
      'Content-Type': 'application/json;charset=UTF-8'
    }
  })
  return response.data
}

// 更新摄像头推流码、AI 识别类别与启用状态
export async function updVideoData(requestData) {
  return request.post('/camera/update', requestData, {
    headers: {
      'Admin-Token': window.localStorage.token,
      'Content-Type': 'application/json;charset=UTF-8'
    }
  })
}

// 查询 AI 风险报警记录
export async function selectVideoAIAlert(requestData = {}) {
  const response = await request.post('/aiAlert/selectPage', requestData, {
    headers: {
      'Admin-Token': window.localStorage.token,
      'Content-Type': 'application/json;charset=UTF-8'
    }
  })
  return response.data
}

// 处理 AI 风险报警
export async function updVideoAIAlert(requestData) {
  return request.post('/aiAlert/update', requestData, {
    headers: {
      'Admin-Token': window.localStorage.token,
      'Content-Type': 'application/json;charset=UTF-8'
    }
  })
}