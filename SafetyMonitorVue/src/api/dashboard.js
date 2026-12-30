import request from '@/utils/request'

export async function selectDashboardData() {
  return request.post('/dashboard/selectDashboardData', {})
}