// 任务 6-4 / 6-5 公告阈值与监测状态公共逻辑

export const WARNING_THRESHOLD_MAP = {
  x倾角: 1,
  y倾角: 1,
  沉降: 3,
  '沉降量（mm）': 2,
  沉降值: 2,
  水平位移: 3,
  竖向位移: 3,
  支撑轴力: 50,
  锚杆拉力: 50,
  设备电量: 20
}

export const ALARM_THRESHOLD_MAP = {
  x倾角: 2,
  y倾角: 2,
  沉降: 5,
  '沉降量（mm）': 3,
  沉降值: 3,
  水平位移: 5,
  竖向位移: 5,
  支撑轴力: 60,
  锚杆拉力: 60,
  设备电量: 10
}

export function getWarningThreshold(type) {
  const key = String(type ?? '')
  if (Object.prototype.hasOwnProperty.call(WARNING_THRESHOLD_MAP, key)) return WARNING_THRESHOLD_MAP[key]
  if (key.includes('沉降量') || key.includes('沉降值')) return 2
  return 0
}

export function getAlarmThreshold(type) {
  const key = String(type ?? '')
  if (Object.prototype.hasOwnProperty.call(ALARM_THRESHOLD_MAP, key)) return ALARM_THRESHOLD_MAP[key]
  if (key.includes('沉降量') || key.includes('沉降值')) return 3
  return 0
}

// 监测值阈值状态：倾角/位移/轴力等越大越危险；设备电量越低越危险
export function getMonitorValueState(item) {
  const name = String(item?.name || '')
  const value = Number(item?.value)
  if (!Number.isFinite(value)) return 'normal'
  const warning = Math.abs(Number(item?.warningThreshold) || 0)
  const alarm = Math.abs(Number(item?.alarmThreshold) || 0)
  if (name.includes('电量')) {
    if (alarm > 0 && value <= alarm) return 'danger'
    if (warning > 0 && value <= warning) return 'warning'
    return 'normal'
  }
  const absValue = Math.abs(value)
  if (alarm > 0 && absValue > alarm) return 'danger'
  if (warning > 0 && absValue > warning) return 'warning'
  return 'normal'
}

// 沉降数据安全状态：≤2mm 正常，2~3mm 预警，>3mm 报警
export function getSettlementState(value) {
  const num = Number(value)
  if (!Number.isFinite(num)) return 'normal'
  if (num > 3) return 'danger'
  if (num > 2) return 'warning'
  return 'normal'
}

export function getSettlementStatus(value) {
  const state = getSettlementState(value)
  if (state === 'danger') return '报警'
  if (state === 'warning') return '预警'
  return '正常'
}

export function parseMonitorTime(value) {
  if (value === null || value === undefined || value === '') return new Date(NaN)
  if (value instanceof Date) return value
  if (typeof value === 'number') return new Date(value)
  const normalized = String(value).trim().replace(/^(\d{4})-(\d{2})-(\d{2})\s+/, '$1/$2/$3 ')
  return new Date(normalized)
}

export function emptyAlarmInfo() {
  return {
    todayWarning: 0,
    totalWarning: 0,
    todayAlarm: 0,
    totalAlarm: 0,
    alarmCountList: [],
    warnCountList: [],
    alarmTypeList: []
  }
}

export function normalizeAlarmInfo(raw) {
  const data = raw && typeof raw === 'object' ? raw : {}
  return {
    todayWarning: Number(data.todayWarning) || 0,
    totalWarning: Number(data.totalWarning) || 0,
    todayAlarm: Number(data.todayAlarm) || 0,
    totalAlarm: Number(data.totalAlarm) || 0,
    alarmCountList: Array.isArray(data.alarmCountList) ? data.alarmCountList : [],
    warnCountList: Array.isArray(data.warnCountList) ? data.warnCountList : [],
    alarmTypeList: Array.isArray(data.alarmTypeList) ? data.alarmTypeList : []
  }
}

export function formatClock(date = new Date(), withSeconds = true) {
  const pad = (n) => String(n).padStart(2, '0')
  const base = `${pad(date.getHours())}:${pad(date.getMinutes())}`
  return withSeconds ? `${base}:${pad(date.getSeconds())}` : base
}