import request from '@/utils/request'

// ============================================================
// 任务 5-1 环境实时监测
// ============================================================
export async function selectEnvData() {
  const response = await request.post('/environmentValue/getEnvironmentInfo', {})
  return response.data
}

// 任务 5-2 环境监测历史数据（分页）
export async function selectEnvHisData(requestData) {
  const response = await request.post('/environmentValue/list', requestData)
  return response.data
}

// 任务 5-3 喷淋任务
export async function selectSprayData(requestData) {
  const response = await request.post('/spraySystem/taskList', requestData)
  return response.data
}

export async function addSprayData(requestData) {
  return request.post('/spraySystem/update', requestData)
}

export async function delSprayData(id) {
  return request.post('/spraySystem/delete', { id })
}

// 任务 5-4 自动喷淋记录（分页）
export async function selectSprayList(requestData) {
  const response = await request.post('/spraySystem/list', requestData)
  return response.data
}

// 任务 5-5 环境监测报警记录
export async function selectEnvAlarmRecord(requestData) {
  const response = await request.post('/monitorPointAlert/selectPage', requestData)
  return response.data
}

export async function updHandleData(requestData) {
  return request.post('/monitorPointAlert/update', requestData)
}

// ============================================================
// 环境图表数据格式化工具
// ============================================================
// 固定时间点规则：key = 小时数，value = 显示文本，顺序即图表 X 轴顺序
export const FIXED_TIME_RULES = [
  { hour: 12, text: '12时' },
  { hour: 15, text: '15时' },
  { hour: 18, text: '18时' },
  { hour: 21, text: '21时' },
  { hour: 0, text: '00时' },
  { hour: 3, text: '03时' },
  { hour: 6, text: '06时' },
  { hour: 9, text: '09时' }
]

// 兼容 "YYYY-MM-DD HH:mm:ss" 与带时区的 ISO 字符串
export function parseMonitorTime(value) {
  if (!value) return new Date(NaN)
  if (value instanceof Date) return value
  const normalized = typeof value === 'string' ? value.replace(/^(\d{4})-(\d{2})-(\d{2})\s+/, '$1/$2/$3 ') : value
  return new Date(normalized)
}

function localDateKey(date) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function monthDay(date) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

// 从原始列表中提取指定小时的 avgValue，无数据补 0
export function getFixedHourValue(dataList, targetHour) {
  if (!Array.isArray(dataList)) return 0
  const matchedItem = dataList.find((item) => parseMonitorTime(item.monitorTime).getHours() === targetHour)
  return matchedItem ? Number(matchedItem.avgValue ?? 0) : 0
}

// 24 小时噪声数据：固定 8 个时间点
export function formatNoiseData(noiseList = []) {
  const hours = []
  const noise = []
  FIXED_TIME_RULES.forEach((rule) => {
    hours.push(rule.text)
    noise.push(getFixedHourValue(noiseList, rule.hour))
  })
  return { hours, noise }
}

// 24 小时空气质量：PM2.5 与 PM10 双折线，固定 8 个时间点
export function formatFixedAirQualityData(pm25List = [], pm10List = []) {
  const hours = []
  const pm25 = []
  const pm10 = []
  FIXED_TIME_RULES.forEach((rule) => {
    hours.push(rule.text)
    pm25.push(getFixedHourValue(pm25List, rule.hour))
    pm10.push(getFixedHourValue(pm10List, rule.hour))
  })
  return { hours, pm25, pm10 }
}

function fillMissingDays(list, total = 7) {
  const filled = [...list]
  while (filled.length < total) {
    const lastDate = filled.length ? filled[filled.length - 1].date : new Date()
    const fillDate = new Date(lastDate)
    fillDate.setDate(fillDate.getDate() - 1)
    fillDate.setHours(0, 0, 0, 0)
    filled.push({
      date: fillDate,
      dateKey: localDateKey(fillDate),
      item: { monitorTime: `${localDateKey(fillDate)} 00:00:00`, avgValue: 0, maxValue: 0, minValue: 0 }
    })
  }
  return filled
}

// 近 7 天最高 / 最低温度
export function formatTemperatureData(temperatureList = []) {
  if (!Array.isArray(temperatureList)) temperatureList = []
  const sorted = [...temperatureList].sort((a, b) => parseMonitorTime(b.monitorTime) - parseMonitorTime(a.monitorTime))
  const dateSet = new Set()
  const unique = []
  for (const item of sorted) {
    const date = parseMonitorTime(item.monitorTime)
    if (Number.isNaN(date.getTime())) continue
    const key = localDateKey(date)
    if (dateSet.has(key)) continue
    dateSet.add(key)
    date.setHours(0, 0, 0, 0)
    unique.push({ date, dateKey: key, item })
    if (unique.length >= 7) break
  }
  const full = fillMissingDays(unique, 7)
  full.sort((a, b) => a.date - b.date)
  return {
    days: full.map((entry) => monthDay(entry.date)),
    maxTemp: full.map((entry) => Number(entry.item.maxValue ?? 0)),
    minTemp: full.map((entry) => Number(entry.item.minValue ?? 0))
  }
}

// 近 7 日 PM2.5 日均值（作为 AQI 柱状图数据）
export function formatWeeklyAirQualityData(pm25AvgList = []) {
  if (!Array.isArray(pm25AvgList)) pm25AvgList = []
  const dateValueMap = new Map()
  pm25AvgList.forEach((item) => {
    const date = parseMonitorTime(item.monitorTime)
    if (Number.isNaN(date.getTime())) return
    dateValueMap.set(localDateKey(date), Number(item.avgValue ?? 0))
  })
  const latestDays = Array.from(dateValueMap.entries())
    .map(([key, value]) => {
      const [y, m, d] = key.split('-').map(Number)
      return { date: new Date(y, m - 1, d), dateKey: key, item: { avgValue: value } }
    })
    .sort((a, b) => b.date - a.date)
    .slice(0, 7)
  const full = fillMissingDays(latestDays, 7)
  full.sort((a, b) => a.date - b.date)
  return {
    days: full.map((entry) => monthDay(entry.date)),
    aqi: full.map((entry) => Number(entry.item.avgValue ?? 0))
  }
}