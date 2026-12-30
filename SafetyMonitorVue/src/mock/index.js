import {
  seedDeviceTypes,
  seedLocations,
  seedAssets,
  dashboardData,
  seedMonitorPoints,
  seedEnvPoints,
  seedEnvHistory,
  seedSprayTasks,
  seedSprayRecords,
  seedEnvAlarms,
  seedOverviewAssets,
  seedOnOfflineRecords,
  seedDeviceAlarms,
  seedCameras,
  seedAiAlerts
} from './data'

const STORAGE_KEY = 'safety_monitor_mock_db_v1'

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

function createSeedDb() {
  return {
    types: clone(seedDeviceTypes),
    locations: clone(seedLocations),
    assets: clone(seedAssets),
    monitorPoints: clone(seedMonitorPoints),
    envPoints: clone(seedEnvPoints),
    envHistory: clone(seedEnvHistory),
    sprayTasks: clone(seedSprayTasks),
    sprayRecords: clone(seedSprayRecords),
    envAlarms: clone(seedEnvAlarms),
    onOfflineRecords: clone(seedOnOfflineRecords),
    deviceAlarms: clone(seedDeviceAlarms),
    cameras: clone(seedCameras),
    aiAlerts: clone(seedAiAlerts)
  }
}

function readDb() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (parsed && Array.isArray(parsed.types) && Array.isArray(parsed.locations) && Array.isArray(parsed.assets)) {
        // 兼容旧缓存：任务 4/5 新增的集合缺失时用种子数据补齐
        return {
          types: parsed.types,
          locations: parsed.locations,
          assets: parsed.assets,
          monitorPoints: Array.isArray(parsed.monitorPoints) ? parsed.monitorPoints : clone(seedMonitorPoints),
          envPoints: Array.isArray(parsed.envPoints) ? parsed.envPoints : clone(seedEnvPoints),
          envHistory: Array.isArray(parsed.envHistory) ? parsed.envHistory : clone(seedEnvHistory),
          sprayTasks: Array.isArray(parsed.sprayTasks) ? parsed.sprayTasks : clone(seedSprayTasks),
          sprayRecords: Array.isArray(parsed.sprayRecords) ? parsed.sprayRecords : clone(seedSprayRecords),
          envAlarms: Array.isArray(parsed.envAlarms) ? parsed.envAlarms : clone(seedEnvAlarms),
          onOfflineRecords: Array.isArray(parsed.onOfflineRecords) ? parsed.onOfflineRecords : clone(seedOnOfflineRecords),
          deviceAlarms: Array.isArray(parsed.deviceAlarms) ? parsed.deviceAlarms : clone(seedDeviceAlarms),
          cameras: Array.isArray(parsed.cameras) ? parsed.cameras : clone(seedCameras),
          aiAlerts: Array.isArray(parsed.aiAlerts) ? parsed.aiAlerts : clone(seedAiAlerts)
        }
      }
    }
  } catch (e) {
    // 忽略损坏的本地缓存，回退到种子数据
  }
  return createSeedDb()
}

let db = readDb()

function saveDb() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(db))
  } catch (e) {
    // 无痕模式或配额不足时忽略持久化，本次会话内仍可用
  }
}

export function resetMockDb() {
  db = createSeedDb()
  saveDb()
}

function findNode(nodes, id, parent = null) {
  for (const node of nodes) {
    if (Number(node.typeId ?? node.locationId) === Number(id)) {
      return { node, parent, siblings: nodes }
    }
    if (node.children?.length) {
      const found = findNode(node.children, id, node)
      if (found) return found
    }
  }
  return null
}

function flatten(nodes, idKey, out = []) {
  for (const node of nodes) {
    out.push(node)
    if (node.children?.length) flatten(node.children, idKey, out)
  }
  return out
}

function nextId(nodes, idKey) {
  return flatten(nodes, idKey).reduce((max, item) => Math.max(max, Number(item[idKey]) || 0), 0) + 1
}

function stripChildren(nodes) {
  return nodes.map((node) => ({
    ...node,
    children: node.children?.length ? stripChildren(node.children) : []
  }))
}

function ok(data, msg = 'success') {
  return { code: 0, msg, data }
}

function fail(msg, code = 1) {
  return { code, msg, data: null }
}

function normalizePath(url) {
  return (url || '').split('?')[0].replace(/\/+$/, '') || '/'
}

function handleTypeSave(payload) {
  const { typeId, typePid, typeCode, typeName, sort } = payload || {}
  if (!typeCode || !typeName || sort === undefined || sort === null || String(sort).trim() === '') {
    return fail('请填写所有必填字段')
  }
  const all = flatten(db.types, 'typeId')
  const duplicate = all.find((item) => item.typeCode === String(typeCode).trim() && Number(item.typeId) !== Number(typeId))
  if (duplicate) return fail('类型编号已存在')

  if (typeId) {
    const found = findNode(db.types, typeId)
    if (!found) return fail('待编辑的设备类型不存在')
    Object.assign(found.node, {
      typeCode: String(typeCode).trim(),
      typeName: String(typeName).trim(),
      sort: String(sort),
      typePid: Number(typePid) || 0
    })
    return ok(found.node, '保存成功')
  }

  const pid = Number(typePid) || 0
  const node = {
    typeId: nextId(db.types, 'typeId'),
    typePid: pid,
    typeCode: String(typeCode).trim(),
    typeName: String(typeName).trim(),
    sort: String(sort),
    children: []
  }
  if (pid === 0) db.types.push(node)
  else {
    const parent = findNode(db.types, pid)
    if (!parent) return fail('上级设备类型不存在')
    parent.node.children = parent.node.children || []
    parent.node.children.push(node)
  }
  return ok(node, '保存成功')
}

function handleLocationSave(payload) {
  const { locationId, locationPid, locationCode, locationName, sort } = payload || {}
  if (!locationCode || !locationName || sort === undefined || sort === null || String(sort).trim() === '') {
    return fail('请填写所有必填字段')
  }
  const all = flatten(db.locations, 'locationId')
  const duplicate = all.find((item) => item.locationCode === String(locationCode).trim() && Number(item.locationId) !== Number(locationId))
  if (duplicate) return fail('位置编号已存在')

  if (locationId) {
    const found = findNode(db.locations, locationId)
    if (!found) return fail('待编辑的设备位置不存在')
    Object.assign(found.node, {
      locationCode: String(locationCode).trim(),
      locationName: String(locationName).trim(),
      sort: String(sort),
      locationPid: Number(locationPid) || 0
    })
    return ok(found.node, '保存成功')
  }

  const pid = Number(locationPid) || 0
  const node = {
    locationId: nextId(db.locations, 'locationId'),
    locationPid: pid,
    locationCode: String(locationCode).trim(),
    locationName: String(locationName).trim(),
    sort: String(sort),
    children: []
  }
  if (pid === 0) db.locations.push(node)
  else {
    const parent = findNode(db.locations, pid)
    if (!parent) return fail('上级设备位置不存在')
    parent.node.children = parent.node.children || []
    parent.node.children.push(node)
  }
  return ok(node, '保存成功')
}

function handleAssetSave(payload) {
  const body = payload || {}
  const all = flatten(db.types, 'typeId')
  const allLocations = flatten(db.locations, 'locationId')

  if (body.assetId) {
    const target = db.assets.find((item) => Number(item.assetId) === Number(body.assetId))
    if (!target) return fail('待编辑的设备不存在')
    // 对接配置、启用开关等局部更新只带少量字段，直接合并即可
    const next = { ...target, ...body }
    if (body.locationId) {
      const loc = allLocations.find((item) => Number(item.locationId) === Number(body.locationId))
      if (loc) next.locationName = loc.locationName
    }
    if (body.typeId) {
      const type = all.find((item) => Number(item.typeId) === Number(body.typeId))
      if (type) next.typeName = type.typeName
    }
    Object.assign(target, next)
    return ok(target, '保存成功')
  }

  const required = ['assetName', 'assetCode', 'locationId', 'typeId', 'brand', 'specification', 'model', 'status']
  for (const field of required) {
    if (body[field] === undefined || body[field] === null || String(body[field]).trim() === '') {
      return fail('请填写所有必填字段')
    }
  }
  if (db.assets.some((item) => item.assetCode === String(body.assetCode).trim())) {
    return fail('设备编号已存在')
  }
  const type = all.find((item) => Number(item.typeId) === Number(body.typeId))
  const loc = allLocations.find((item) => Number(item.locationId) === Number(body.locationId))
  const asset = {
    ...body,
    assetId: db.assets.reduce((max, item) => Math.max(max, Number(item.assetId) || 0), 0) + 1,
    typeName: type?.typeName || body.typeName || '',
    locationName: loc?.locationName || body.locationName || '',
    openStatus: body.openStatus === undefined ? 1 : Number(body.openStatus),
    sort: Number(body.sort) || 0
  }
  db.assets.push(asset)
  return ok(asset, '保存成功')
}

/* ============================================================
 * 任务 4 ~ 任务 5：监测点、环境、喷淋与报警相关 Mock 处理
 * ============================================================ */
function isBlank(value) {
  return value === undefined || value === null || String(value).trim() === ''
}

function paginate(list, payload = {}) {
  const page = Math.max(1, Number(payload.page) || 1)
  const limit = Math.max(1, Number(payload.limit) || 10)
  const start = (page - 1) * limit
  return {
    records: clone(list.slice(start, start + limit)),
    total: list.length,
    page,
    limit
  }
}

function padNum(n) {
  return String(n).padStart(2, '0')
}

function stampLocal(date) {
  return `${date.getFullYear()}-${padNum(date.getMonth() + 1)}-${padNum(date.getDate())} ${padNum(date.getHours())}:${padNum(date.getMinutes())}:${padNum(date.getSeconds())}`
}

function attachEquipmentName(item) {
  const equipment = db.assets.find((asset) => Number(asset.assetId) === Number(item.equipmentId))
  return { ...item, equipmentName: equipment ? equipment.assetName : item.equipmentName || '' }
}

function handleMonitorPointSave(payload = {}) {
  const body = { ...payload }
  const requiredFields = [
    ['pointCode', '监测点编号'],
    ['pointName', '监测点名称'],
    ['monitorType', '监测点类型'],
    ['equipmentId', '所属设备'],
    ['unit', '单位'],
    ['sort', '排序']
  ]
  for (const [field, label] of requiredFields) {
    if (isBlank(body[field])) return fail(`${label}不能为空`)
  }

  const locationParts = String(body.pointLocation || '').split(',')
  const lx = isBlank(body.pointLocation_x) ? locationParts[0] : body.pointLocation_x
  const ly = isBlank(body.pointLocation_y) ? locationParts[1] : body.pointLocation_y
  const lz = isBlank(body.pointLocation_z) ? locationParts[2] : body.pointLocation_z
  if (isBlank(lx) || isBlank(ly) || isBlank(lz)) return fail('位置信息不能为空')
  body.pointLocation = `${String(lx).trim()},${String(ly).trim()},${String(lz).trim()}`
  body.pointLocation_x = String(lx).trim()
  body.pointLocation_y = String(ly).trim()
  body.pointLocation_z = String(lz).trim()

  const equipment = db.assets.find((asset) => Number(asset.assetId) === Number(body.equipmentId))
  if (!equipment) return fail('所属设备不存在')
  body.equipmentId = Number(body.equipmentId)
  body.equipmentName = equipment.assetName
  body.monitorType = Number(body.monitorType)
  body.monitorSonType = isBlank(body.monitorSonType) ? '' : Number(body.monitorSonType)
  body.statisticalType = String(body.statisticalType ?? '1')
  body.isSpraySystem = String(body.isSpraySystem ?? '0')

  const duplicate = db.monitorPoints.find(
    (item) => item.pointCode === String(body.pointCode).trim() && Number(item.id) !== Number(body.id)
  )
  if (duplicate) return fail('监测点编号已存在')

  if (!isBlank(body.id)) {
    const target = db.monitorPoints.find((item) => Number(item.id) === Number(body.id))
    if (!target) return fail('待修改的监测点不存在')
    Object.assign(target, body, { id: target.id })
    return ok(attachEquipmentName(target), '保存成功')
  }

  const newId = db.monitorPoints.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1
  const created = {
    ...body,
    id: newId,
    status: '1',
    value: null
  }
  db.monitorPoints.push(created)
  return ok(attachEquipmentName(created), '保存成功')
}

function handleEnvPointUpdate(payload = {}) {
  const requiredFields = [
    ['warnUpper', '预警上限阈值'],
    ['warnLower', '预警下限阈值'],
    ['alarmUpper', '报警上限阈值'],
    ['alarmLower', '报警下限阈值'],
    ['deviceCode', '设备数据编码'],
    ['unit', '单位']
  ]
  for (const [field, label] of requiredFields) {
    if (isBlank(payload[field])) return fail(`${label}不能为空`)
  }
  const target = db.envPoints.find((item) => Number(item.id) === Number(payload.id))
  if (!target) return fail('环境监测点不存在')
  for (const field of ['warnUpper', 'warnLower', 'alarmUpper', 'alarmLower']) {
    const num = Number(payload[field])
    if (Number.isNaN(num)) return fail('阈值必须为数字')
    target[field] = num
  }
  target.deviceCode = String(payload.deviceCode).trim()
  target.unit = String(payload.unit).trim()
  return ok(clone(target), '保存成功')
}

function handleSprayTaskSave(payload = {}) {
  const requiredFields = [
    ['taskName', '任务名称'],
    ['startTime', '启动时间'],
    ['duration', '喷淋时长(分钟)'],
    ['cycle', '执行周期'],
    ['cycleUnit', '执行周期单位'],
    ['isEnable', '启停状态'],
    ['nextTime', '下次执行时间']
  ]
  for (const [field, label] of requiredFields) {
    if (isBlank(payload[field])) return fail(`${label}不能为空`)
  }
  const body = {
    ...payload,
    taskName: String(payload.taskName).trim(),
    duration: Number(payload.duration),
    cycle: Number(payload.cycle),
    cycleUnit: String(payload.cycleUnit),
    isEnable: String(payload.isEnable)
  }
  if (!isBlank(body.id)) {
    const target = db.sprayTasks.find((item) => Number(item.id) === Number(body.id))
    if (!target) return fail('喷淋任务不存在')
    Object.assign(target, body, { id: target.id })
    return ok(clone(target), '保存成功')
  }
  const newId = db.sprayTasks.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1
  const created = { ...body, id: newId }
  db.sprayTasks.unshift(created)
  return ok(clone(created), '保存成功')
}

function handleEnvAlarmUpdate(payload = {}) {
  if (isBlank(payload.id)) return fail('报警记录不存在')
  const requiredFields = [
    ['handleBy', '处理人'],
    ['handleMeasures', '处理内容'],
    ['handleConclu', '处理总结']
  ]
  for (const [field, label] of requiredFields) {
    if (isBlank(payload[field])) return fail(`${label}不能为空`)
  }
  const target = db.envAlarms.find((item) => Number(item.id) === Number(payload.id))
  if (!target) return fail('报警记录不存在')
  target.handleBy = String(payload.handleBy).trim()
  target.handleMeasures = String(payload.handleMeasures).trim()
  target.handleConclu = String(payload.handleConclu).trim()
  target.handleState = '1'
  return ok(clone(target), '处理成功')
}

// 环境实时监测页面的聚合数据（与任务 5-1 的图表结构保持一致）
function buildEnvironmentInfo() {
  const now = new Date()
  const fixedHours = [12, 15, 18, 21, 0, 3, 6, 9]
  const stampAtHour = (hour) => {
    const d = new Date(now)
    d.setHours(hour, 0, 0, 0)
    return stampLocal(d)
  }
  const buildSeries = (values) =>
    fixedHours.map((hour) => ({ monitorTime: stampAtHour(hour), avgValue: values[hour] }))

  const pm25Values = { 12: 38.2, 15: 42.6, 18: 48.3, 21: 55.4, 0: 46.8, 3: 36.2, 6: 31.5, 9: 40.6 }
  const pm10Values = { 12: 58.4, 15: 63.2, 18: 71.5, 21: 82.3, 0: 68.9, 3: 54.1, 6: 49.6, 9: 60.2 }
  const noiseValues = { 12: 58.2, 15: 61.6, 18: 66.3, 21: 63.8, 0: 51.4, 3: 47.6, 6: 54.2, 9: 62.4 }

  const temperatureList = []
  const pm25AvgList = []
  const maxTempSeed = [31, 33, 30, 28, 32, 34, 29]
  const minTempSeed = [22, 23, 21, 19, 22, 24, 20]
  const avgSeed = [46, 68, 92, 112, 84, 58, 76]
  for (let i = 6; i >= 0; i--) {
    const d = new Date(now)
    d.setDate(d.getDate() - i)
    const datePart = `${d.getFullYear()}-${padNum(d.getMonth() + 1)}-${padNum(d.getDate())}`
    const idx = 6 - i
    temperatureList.push({
      monitorTime: `${datePart} 14:00:00`,
      maxValue: maxTempSeed[idx],
      minValue: minTempSeed[idx]
    })
    pm25AvgList.push({
      monitorTime: `${datePart} 12:00:00`,
      avgValue: avgSeed[idx]
    })
  }

  const sprayLabels = ['1#围挡喷淋主机', '塔吊喷淋主机', '雾炮机-01', '2#楼喷淋主机', '材料堆场喷淋主机', '基坑雾炮机-02']
  const sprayOffsets = [6, 22, 45, 78, 110, 156, 204, 268]
  const spraySystem = sprayOffsets.map((offsetMin, index) => {
    const d = new Date(now.getTime() - offsetMin * 60 * 1000)
    return {
      id: index + 1,
      assetName: sprayLabels[index % sprayLabels.length],
      operationType: index === 0 ? '0' : index === 1 ? '1' : index % 2 === 0 ? '1' : '0',
      operationTime: stampLocal(d)
    }
  })

  return {
    realTimeList: [
      { monitorPointCode: 'temp', name: '温度', value: 26.5, unit: '℃' },
      { monitorPointCode: 'humi', name: '湿度', value: 58, unit: '%' },
      { monitorPointCode: 'windSpeed', name: '风速', value: 3.2, unit: 'm/s' },
      { monitorPointCode: 'noise', name: '噪声', value: 62.4, unit: 'dB' },
      { monitorPointCode: 'windDir', name: '风向', value: '东南风', unit: '' },
      { monitorPointCode: 'airPres', name: '气压', value: 101.2, unit: 'kPa' },
      { monitorPointCode: 'pm25', name: 'PM2.5', value: 53, unit: 'μg/m³' },
      { monitorPointCode: 'pm10', name: 'PM10', value: 63.9, unit: 'μg/m³' },
      { monitorPointCode: 'tsp', name: 'TSP', value: 96, unit: 'μg/m³' }
    ],
    pm25List: buildSeries(pm25Values),
    pm10List: buildSeries(pm10Values),
    noiseList: buildSeries(noiseValues),
    temperatureList,
    pm25AvgList,
    spraySystem,
    airQuality: [
      { level: '优', count: 18 },
      { level: '良', count: 9 },
      { level: '轻度污染', count: 4 },
      { level: '中度污染', count: 1 }
    ]
  }
}

/* ============================================================
 * 任务 6-1 ~ 任务 6-3：机械设备总览、塔机与升降机监测 Mock
 * ============================================================ */
const OVERVIEW_TYPE_MONITOR_MAP = {
  145: 2,
  115: 3,
  148: 1,
  147: 4
}
const OVERVIEW_CATEGORY_STATS = {
  145: { alarm: 6, alarmYesterday: 1, alarmGrowth: '+12.5%', warn: 9, warnYesterday: 2, warnGrowth: '+8.3%' },
  115: { alarm: 2, alarmYesterday: 0, alarmGrowth: '-33.3%', warn: 4, warnYesterday: 1, warnGrowth: '+5.0%' },
  148: { alarm: 1, alarmYesterday: 0, alarmGrowth: '0.00%', warn: 3, warnYesterday: 0, warnGrowth: '-10.0%' },
  147: { alarm: 2, alarmYesterday: 1, alarmGrowth: '+100.0%', warn: 5, warnYesterday: 1, warnGrowth: '+25.0%' }
}

function formatDateKey(date) {
  return `${date.getFullYear()}-${padNum(date.getMonth() + 1)}-${padNum(date.getDate())}`
}

function findOverviewAsset(assetId) {
  const id = Number(assetId)
  const inDb = db.assets.find((item) => Number(item.assetId) === id)
  if (inDb) return inDb
  return seedOverviewAssets.find((item) => Number(item.assetId) === id) || null
}

// 机械设备总览使用的设备集合：现有设备档案 + 补充设备（不写入 db.assets）
function listOverviewAssets() {
  const fromDb = db.assets.filter((asset) => OVERVIEW_TYPE_MONITOR_MAP[Number(asset.typeId)])
  const usedIds = new Set(fromDb.map((item) => Number(item.assetId)))
  const extras = seedOverviewAssets.filter((item) => !usedIds.has(Number(item.assetId)))
  return [...fromDb, ...clone(extras)].map((asset) => {
    const typeId = Number(asset.typeId)
    const isOnline = String(asset.status) === '1' && Number(asset.openStatus ?? 1) !== 0
    const minutesAgo = isOnline ? (Number(asset.assetId) % 3) + 1 : 140 + (Number(asset.assetId) % 6) * 45
    const updateTime = new Date(Date.now() - minutesAgo * 60 * 1000)
    return {
      assetId: asset.assetId,
      assetName: asset.assetName,
      assetCode: asset.assetCode,
      typeId,
      typeName: asset.typeName,
      monitorType: OVERVIEW_TYPE_MONITOR_MAP[typeId],
      status: isOnline ? '1' : '0',
      openStatus: asset.openStatus,
      locationName: asset.locationName || '',
      planeCoordinatePc: asset.planeCoordinatePc || '',
      offlineDate: stampLocal(updateTime)
    }
  })
}

function buildEquipmentOverview(typeId) {
  const all = listOverviewAssets()
  const targetTypeId = Number(typeId) || 0
  const list = targetTypeId ? all.filter((item) => Number(item.typeId) === targetTypeId) : all
  const onlineCount = list.filter((item) => item.status === '1').length

  let alarmCount = { compare_day_count: 0, yesterday_count: 0, growth_rate: '0.00%' }
  let warnCount = { compare_day_count: 0, yesterday_count: 0, growth_rate: '0.00%' }

  if (targetTypeId && OVERVIEW_CATEGORY_STATS[targetTypeId]) {
    const stat = OVERVIEW_CATEGORY_STATS[targetTypeId]
    alarmCount = {
      compare_day_count: stat.alarm,
      yesterday_count: stat.alarmYesterday,
      growth_rate: stat.alarmGrowth
    }
    warnCount = {
      compare_day_count: stat.warn,
      yesterday_count: stat.warnYesterday,
      growth_rate: stat.warnGrowth
    }
  } else {
    const keys = Object.keys(OVERVIEW_CATEGORY_STATS).map(Number)
    const alarmTotal = keys.reduce((sum, key) => sum + OVERVIEW_CATEGORY_STATS[key].alarm, 0)
    const alarmYesterday = keys.reduce((sum, key) => sum + OVERVIEW_CATEGORY_STATS[key].alarmYesterday, 0)
    const warnTotal = keys.reduce((sum, key) => sum + OVERVIEW_CATEGORY_STATS[key].warn, 0)
    const warnYesterday = keys.reduce((sum, key) => sum + OVERVIEW_CATEGORY_STATS[key].warnYesterday, 0)
    alarmCount = { compare_day_count: alarmTotal, yesterday_count: alarmYesterday, growth_rate: '+14.6%' }
    warnCount = { compare_day_count: warnTotal, yesterday_count: warnYesterday, growth_rate: '+9.3%' }
  }

  return {
    alarmCount,
    warnCount,
    equipmentAssetsOnlineCount: onlineCount,
    equipmentAssetsCount: list.length,
    equipmentAssetsList: list
  }
}

function buildDailyAlarmTrend(seed, maxValue, todayValue) {
  const list = []
  const today = new Date()
  for (let i = 29; i >= 0; i--) {
    const d = new Date(today)
    d.setDate(d.getDate() - i)
    let count
    if (i === 0) {
      count = todayValue
    } else {
      const wave = (Math.sin((i + seed) * 1.31) + 1) / 2
      count = Math.round(wave * maxValue + (i % 7 === 0 ? 0.6 : 0))
      if (count < 0) count = 0
    }
    list.push({ alarmDate: formatDateKey(d), alarmCount: count })
  }
  return list
}

function buildDeviceAlarmInfo(kind, assetId) {
  const numericId = Number(assetId) || 1
  const seedBase = kind === 'tower' ? numericId * 3 : numericId * 5 + 2
  const todayWarning = kind === 'tower' ? (numericId === 1 ? 1 : 0) : (numericId === 3 ? 1 : 2)
  const todayAlarm = kind === 'tower' ? (numericId === 1 ? 0 : 1) : (numericId === 3 ? 0 : 1)
  const days30Warning = buildDailyAlarmTrend(seedBase + 1, kind === 'tower' ? 1.8 : 1.5, todayWarning)
  const days30Alarm = buildDailyAlarmTrend(seedBase + 5, kind === 'tower' ? 1.2 : 1.0, todayAlarm)
  const sumWarning = days30Warning.reduce((sum, item) => sum + item.alarmCount, 0)
  const sumAlarm = days30Alarm.reduce((sum, item) => sum + item.alarmCount, 0)
  return {
    todayWarning,
    totalWarning: sumWarning,
    todayAlarm,
    totalAlarm: sumAlarm,
    days30Warning,
    days30Alarm
  }
}

function buildTowerWorkInfo(assetId) {
  const numericId = Number(assetId) || 1
  const alarmInfo = buildDeviceAlarmInfo('tower', numericId)
  const base = numericId === 1
    ? { totalWorkTime: 16920, totalTimes: 46, totalLoad: 128.6, totalEffect: 0.46 }
    : { totalWorkTime: 14580, totalTimes: 38, totalLoad: 96.4, totalEffect: 0.40 }
  return {
    ...base,
    totalAlarm: alarmInfo.todayAlarm
  }
}

function buildTowerRealtime(assetId) {
  const numericId = Number(assetId) || 1
  const base = numericId === 1
    ? { weight: 3.6, amplitude: 42.6, rotation: 136, obliguity: 0.6, windSpeed: 4.2, height: 68.4 }
    : { weight: 2.8, amplitude: 36.2, rotation: 212, obliguity: 0.4, windSpeed: 3.6, height: 52.0 }
  const now = Date.now()
  const list = []
  for (let i = 0; i < 7; i++) {
    const time = new Date(now - i * 60 * 1000)
    const phase = time.getTime() / 60000 + numericId * 2.3
    const wave = Math.sin(phase / 3.1)
    const cosWave = Math.cos(phase / 4.3)
    const weight = Number((base.weight + wave * 0.28).toFixed(2))
    const amplitude = Number((base.amplitude + cosWave * 1.6).toFixed(1))
    const rotationValue = (base.rotation + Math.round(Math.sin(phase / 5.2) * 14) + 360) % 360
    const obliguity = Number((base.obliguity + Math.abs(Math.sin(phase / 6.4)) * 0.16).toFixed(2))
    const windSpeed = Number((base.windSpeed + wave * 0.45).toFixed(1))
    const height = Number((base.height + Math.sin(phase / 7.6) * 0.8).toFixed(1))
    list.push({
      monitorTime: stampLocal(time),
      rotation: rotationValue,
      weight,
      amplitude,
      obliguity,
      windSpeed,
      height,
      moment: Number((weight * amplitude).toFixed(2))
    })
  }
  return list
}

function buildLiftRealtime(assetId) {
  const numericId = Number(assetId) || 3
  const isFirst = numericId === 3
  const base = isFirst
    ? { weight: 1680, height: 68.2, speed: 0.62, bias: 1.25, numberOfPeople: 8, liftingDirection: '2' }
    : { weight: 1880, height: 42.6, speed: 0.48, bias: 0.86, numberOfPeople: 6, liftingDirection: '2' }
  const now = Date.now()
  const list = []
  for (let i = 0; i < 7; i++) {
    const time = new Date(now - i * 60 * 1000)
    const phase = time.getTime() / 60000 + numericId * 1.7
    const wave = Math.sin(phase / 2.9)
    const cosWave = Math.cos(phase / 3.7)
    list.push({
      monitorTime: stampLocal(time),
      weight: Math.max(0, Math.round(base.weight + wave * 55)),
      height: Number(Math.max(0, base.height + cosWave * 2.2).toFixed(1)),
      speed: Number(Math.max(0, base.speed + wave * 0.08).toFixed(2)),
      bias: Number((base.bias + Math.abs(Math.sin(phase / 5.1)) * 0.18).toFixed(2)),
      numberOfPeople: base.numberOfPeople,
      liftingDirection: base.liftingDirection,
      beforeLock: '0',
      afterLock: '0'
    })
  }
  return list
}

/* ============================================================
 * 任务 6-4 ~ 任务 6-7：高支模/深基坑监测、上下线与报警 Mock
 * ============================================================ */
function buildMonitorSeries(assetId, keySeed, options) {
  const {
    latest,
    unit,
    location,
    pointName,
    count = 10,
    step = 0.05,
    decimals = 2,
    wave = 0.02
  } = options
  const now = Date.now()
  const seed = Number(assetId) + keySeed * 7
  const liveValue = latest + Math.sin(now / 12000 + seed) * wave
  const list = []
  for (let i = 0; i < count; i++) {
    const value = i === 0 ? liveValue : latest - step * i + Math.sin((i + seed) * 0.9) * wave * 0.5
    const time = new Date(now - i * 60 * 1000)
    list.push({
      id: Number(assetId) * 1000 + keySeed * 100 + i,
      monitorData: Number(value).toFixed(decimals),
      unit,
      monitorTime: stampLocal(time),
      monitorPointName: pointName,
      location
    })
  }
  return list
}

function buildFormworkMonitorData(assetId) {
  const id = Number(assetId)
  const isSecond = id === 704
  const yTop = isSecond ? 9.1 : 8.4
  const configs = isSecond
    ? [
        { key: 'x倾角', latest: 1.36, unit: '°', location: '-4.4,9.1,-4.4', pointName: 'LZ-03 立杆倾角', step: 0.02, wave: 0.03 },
        { key: 'y倾角', latest: 2.18, unit: '°', location: '4.4,9.1,4.4', pointName: 'LZ-14 立杆倾角', step: 0.03, wave: 0.03 },
        { key: '沉降量（mm）', latest: 3.36, unit: 'mm', location: '0,9.1,0', pointName: '模板跨中沉降', step: 0.12, wave: 0.04 },
        { key: '水平位移', latest: 4.24, unit: 'mm', location: '4.4,4.4,4.4', pointName: '架体水平位移', step: 0.08, wave: 0.06 },
        { key: '竖向位移', latest: 2.46, unit: 'mm', location: '-4.4,4.4,-4.4', pointName: '架体竖向位移', step: 0.04, wave: 0.04 },
        { key: '支撑轴力', latest: 56.2, unit: 'kN', location: '0,2.2,0', pointName: '立杆支撑轴力', step: 0.9, wave: 0.7 },
        { key: '锚杆拉力', latest: 44.6, unit: 'kN', location: '-4.4,2.2,4.4', pointName: '锚杆拉力', step: 0.5, wave: 0.4 },
        { key: '设备电量', latest: 12, unit: '%', location: '4.4,2.2,-4.4', pointName: '监测终端电量', step: 0.15, wave: 0.1 }
      ]
    : [
        { key: 'x倾角', latest: 0.86, unit: '°', location: '-6,8.4,-6', pointName: 'LZ-01 立杆倾角', step: 0.01, wave: 0.025 },
        { key: 'y倾角', latest: 0.72, unit: '°', location: '6,8.4,6', pointName: 'LZ-02 立杆倾角', step: 0.01, wave: 0.025 },
        { key: '沉降量（mm）', latest: 2.38, unit: 'mm', location: '0,8.4,0', pointName: '模板跨中沉降', step: 0.075, wave: 0.04 },
        { key: '水平位移', latest: 2.15, unit: 'mm', location: '6,4.2,6', pointName: '架体水平位移', step: 0.05, wave: 0.05 },
        { key: '竖向位移', latest: 1.84, unit: 'mm', location: '-6,4.2,6', pointName: '架体竖向位移', step: 0.04, wave: 0.04 },
        { key: '支撑轴力', latest: 42.6, unit: 'kN', location: '0,2.1,0', pointName: '立杆支撑轴力', step: 0.8, wave: 0.6 },
        { key: '锚杆拉力', latest: 37.8, unit: 'kN', location: '-6,2.1,0', pointName: '锚杆拉力', step: 0.4, wave: 0.3 },
        { key: '设备电量', latest: 86, unit: '%', location: '6,8.4,-6', pointName: '监测终端电量', step: 0.2, wave: 0.15 }
      ]
  const result = {}
  configs.forEach((cfg, index) => {
    const { key, ...rest } = cfg
    result[key] = buildMonitorSeries(id, index + 1, {
      ...rest,
      latest: Number(rest.latest),
      pointName: `${rest.pointName}${isSecond ? '-2#' : '-1#'}`
    })
  })
  // yTop 仅用于保持结构参数与设备档案一致，避免未使用变量告警
  void yTop
  return result
}

function buildFoundationMonitorData(assetId) {
  const id = Number(assetId)
  const isSecond = id === 705
  const configs = isSecond
    ? [
        { key: 'x倾角', latest: 0.48, unit: '°', location: '-10,-2,-6', pointName: 'WY-01 围护墙倾角', step: 0.01, wave: 0.02 },
        { key: 'y倾角', latest: 0.56, unit: '°', location: '10,-2,6', pointName: 'WY-02 围护墙倾角', step: 0.01, wave: 0.02 },
        { key: '沉降值', latest: 1.86, unit: 'mm', location: '0,-8.4,0', pointName: '坑底中部沉降', step: 0.06, wave: 0.03 },
        { key: '水平位移', latest: 2.26, unit: 'mm', location: '10,-4.2,0', pointName: '围护墙水平位移', step: 0.05, wave: 0.05 },
        { key: '竖向位移', latest: 1.64, unit: 'mm', location: '-10,-4.2,0', pointName: '围护墙竖向位移', step: 0.03, wave: 0.03 },
        { key: '支撑轴力', latest: 45.8, unit: 'kN', location: '0,-3.36,0', pointName: '第二道支撑轴力', step: 0.6, wave: 0.5 },
        { key: '锚杆拉力', latest: 34.2, unit: 'kN', location: '0,-5.04,-6', pointName: '锚杆拉力', step: 0.4, wave: 0.3 },
        { key: '设备电量', latest: 78, unit: '%', location: '6,-2,-6', pointName: '监测终端电量', step: 0.2, wave: 0.15 }
      ]
    : [
        { key: 'x倾角', latest: 0.74, unit: '°', location: '-12.5,-2,-7.5', pointName: 'WY-01 围护墙倾角', step: 0.01, wave: 0.025 },
        { key: 'y倾角', latest: 0.68, unit: '°', location: '12.5,-2,7.5', pointName: 'WY-02 围护墙倾角', step: 0.01, wave: 0.025 },
        { key: '沉降值', latest: 2.42, unit: 'mm', location: '0,-10,0', pointName: '坑底中部沉降', step: 0.08, wave: 0.04 },
        { key: '水平位移', latest: 3.62, unit: 'mm', location: '12.5,-4.2,0', pointName: '围护墙水平位移', step: 0.07, wave: 0.06 },
        { key: '竖向位移', latest: 2.14, unit: 'mm', location: '-12.5,-4.2,0', pointName: '围护墙竖向位移', step: 0.04, wave: 0.04 },
        { key: '支撑轴力', latest: 52.4, unit: 'kN', location: '0,-4.2,0', pointName: '第三道支撑轴力', step: 0.7, wave: 0.6 },
        { key: '锚杆拉力', latest: 36.6, unit: 'kN', location: '0,-6,-7.5', pointName: '锚杆拉力', step: 0.45, wave: 0.35 },
        { key: '设备电量', latest: 82, unit: '%', location: '6,-2,-7.5', pointName: '监测终端电量', step: 0.2, wave: 0.15 }
      ]
  const result = {}
  configs.forEach((cfg, index) => {
    const { key, ...rest } = cfg
    result[key] = buildMonitorSeries(id, index + 11, {
      ...rest,
      latest: Number(rest.latest),
      pointName: `${rest.pointName}${isSecond ? '-2#' : '-1#'}`
    })
  })
  return result
}

function buildMonitorAlarmData(assetId) {
  const id = Number(assetId)
  let warnSeed
  let alarmSeed
  let typeList
  if (id === 704) {
    warnSeed = [3, 2, 4, 3, 2, 4, 3]
    alarmSeed = [1, 0, 1, 1, 0, 1, 1]
    typeList = [
      { alarmType: '模板沉降', count: 9 },
      { alarmType: '立杆倾角', count: 7 },
      { alarmType: '水平位移', count: 4 },
      { alarmType: '支撑轴力', count: 3 },
      { alarmType: '锚杆拉力', count: 2 },
      { alarmType: '设备电量', count: 1 }
    ]
  } else if (id === 702) {
    warnSeed = [2, 1, 2, 1, 2, 3, 2]
    alarmSeed = [0, 1, 0, 0, 1, 0, 0]
    typeList = [
      { alarmType: '围护结构位移', count: 5 },
      { alarmType: '周边地表沉降', count: 4 },
      { alarmType: '支撑轴力', count: 3 },
      { alarmType: '地下水位', count: 2 },
      { alarmType: '锚杆拉力', count: 1 }
    ]
  } else if (id === 705) {
    warnSeed = [1, 1, 0, 2, 1, 1, 1]
    alarmSeed = [0, 0, 1, 0, 0, 0, 0]
    typeList = [
      { alarmType: '围护结构位移', count: 3 },
      { alarmType: '周边地表沉降', count: 2 },
      { alarmType: '支撑轴力', count: 2 },
      { alarmType: '地下水位', count: 1 }
    ]
  } else {
    warnSeed = [1, 2, 1, 0, 2, 1, 1]
    alarmSeed = [0, 0, 0, 1, 0, 0, 0]
    typeList = [
      { alarmType: '模板沉降', count: 4 },
      { alarmType: '立杆倾角', count: 3 },
      { alarmType: '水平位移', count: 2 },
      { alarmType: '支撑轴力', count: 1 }
    ]
  }
  const today = new Date()
  const warnCountList = []
  const alarmCountList = []
  for (let i = 6; i >= 0; i--) {
    const d = new Date(today)
    d.setDate(d.getDate() - i)
    const dateKey = formatDateKey(d)
    const index = 6 - i
    warnCountList.push({ alarmDate: dateKey, alarmCount: warnSeed[index] })
    alarmCountList.push({ alarmDate: dateKey, alarmCount: alarmSeed[index] })
  }
  const totalWarning = warnSeed.reduce((sum, n) => sum + n, 0)
  const totalAlarm = alarmSeed.reduce((sum, n) => sum + n, 0)
  return {
    todayWarning: warnSeed[warnSeed.length - 1],
    totalWarning,
    todayAlarm: alarmSeed[alarmSeed.length - 1],
    totalAlarm,
    alarmCountList,
    warnCountList,
    alarmTypeList: clone(typeList)
  }
}

function listFormworkAssets() {
  return listOverviewAssets()
    .filter((item) => Number(item.typeId) === 147)
    .map((item) => {
      const assetId = Number(item.assetId)
      const status = assetId === 704 ? 'danger' : 'warning'
      return {
        assetId: item.assetId,
        assetName: item.assetName,
        assetCode: item.assetCode,
        status,
        statusText: status === 'danger' ? '报警' : status === 'warning' ? '预警' : '运行中'
      }
    })
}

function listFoundationAssets() {
  return listOverviewAssets()
    .filter((item) => Number(item.typeId) === 148)
    .map((item) => {
      const assetId = Number(item.assetId)
      const status = assetId === 702 ? 'warning' : 'success'
      return {
        assetId: item.assetId,
        assetName: item.assetName,
        assetCode: item.assetCode,
        status,
        statusText: status === 'warning' ? '预警' : '运行中'
      }
    })
}

function handleDeviceAlarmUpdate(payload = {}) {
  const requiredFields = [
    ['handleBy', '处理人'],
    ['handleMeasures', '处理内容'],
    ['handleConclu', '处理总结']
  ]
  for (const [field, label] of requiredFields) {
    if (isBlank(payload[field])) return fail(`${label}不能为空`)
  }
  const target = db.deviceAlarms.find((item) => Number(item.id) === Number(payload.id))
  if (!target) return null
  target.handleBy = String(payload.handleBy).trim()
  target.handleMeasures = String(payload.handleMeasures).trim()
  target.handleConclu = String(payload.handleConclu).trim()
  target.handleState = '1'
  return ok(clone(target), '处理成功')
}

function buildMonitorAlarmPage(payload = {}) {
  const isEnv = Number(payload.monitorAlertType) === 4
  let list = isEnv ? [...db.envAlarms] : [...db.deviceAlarms]
  if (!isBlank(payload.monitorAlertType) && !isEnv) {
    list = list.filter((item) => Number(item.monitorAlertType) === Number(payload.monitorAlertType))
  }
  if (!isBlank(payload.assetName)) {
    const kw = String(payload.assetName).trim().toLowerCase()
    list = list.filter((item) => String(item.assetName || '').toLowerCase().includes(kw))
  }
  if (!isBlank(payload.alertType)) {
    list = list.filter((item) => String(item.alarmType) === String(payload.alertType))
  }
  if (!isBlank(payload.handleState)) {
    list = list.filter((item) => String(item.handleState) === String(payload.handleState))
  }
  if (!isBlank(payload.startTime)) {
    list = list.filter((item) => String(item.createTime) >= String(payload.startTime))
  }
  if (!isBlank(payload.endTime)) {
    list = list.filter((item) => String(item.createTime) <= String(payload.endTime))
  }
  list.sort((a, b) => String(b.createTime).localeCompare(String(a.createTime)) || Number(b.id) - Number(a.id))
  return paginate(list, payload)
}

/* ============================================================
 * 任务 7-1 ~ 7-3：现场监控摄像头与 AI 风险报警 Mock
 * ============================================================ */
function buildCameraList(payload = {}) {
  let list = [...db.cameras]
  if (!isBlank(payload.assetName)) {
    const kw = String(payload.assetName).trim().toLowerCase()
    list = list.filter((item) => String(item.assetName || '').toLowerCase().includes(kw))
  }
  if (!isBlank(payload.assetCode)) {
    const kw = String(payload.assetCode).trim().toLowerCase()
    list = list.filter((item) => String(item.assetCode || '').toLowerCase().includes(kw))
  }
  list.sort((a, b) => Number(a.id) - Number(b.id))
  // 现场监控调用 /camera/list 不传分页参数时返回全部摄像头；风险识别设置走分页
  if (isBlank(payload.page) && isBlank(payload.limit)) {
    return { records: clone(list), total: list.length, page: 1, limit: list.length }
  }
  return paginate(list, payload)
}

function handleCameraUpdate(payload = {}) {
  if (isBlank(payload.id)) return fail('摄像头设备不存在')
  const target = db.cameras.find((item) => Number(item.id) === Number(payload.id))
  if (!target) return fail('摄像头设备不存在')
  if (isBlank(payload.wvpOpenUrl)) return fail('推流码不能为空')
  const aiMonitorType = String(payload.aiMonitorType || '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
    .join(',')
  if (!aiMonitorType) return fail('请至少选择一个 AI 识别类别')
  const wvpOpenUrl = String(payload.wvpOpenUrl).trim().replace(/^\/+|\/+$/g, '')
  if (!wvpOpenUrl) return fail('推流码不能为空')
  if (db.cameras.some((item) => Number(item.id) !== Number(target.id) && item.wvpOpenUrl === wvpOpenUrl)) {
    return fail('推流码已被其他设备占用')
  }
  target.wvpOpenUrl = wvpOpenUrl
  target.aiMonitorType = aiMonitorType
  if (!isBlank(payload.status)) target.status = String(payload.status)
  if (!isBlank(payload.isEnable)) target.isEnable = String(payload.isEnable)
  target.updatedTime = stampLocal(new Date())
  return ok(clone(target), '保存成功')
}

function buildAiAlertPage(payload = {}) {
  let list = [...db.aiAlerts]
  if (!isBlank(payload.assetCode)) {
    const kw = String(payload.assetCode).trim().toLowerCase()
    list = list.filter((item) => String(item.assetCode || item.code || '').toLowerCase().includes(kw))
  }
  if (!isBlank(payload.alertType)) {
    list = list.filter((item) => String(item.alertType) === String(payload.alertType))
  }
  if (!isBlank(payload.startTime)) {
    list = list.filter((item) => String(item.alertTime) >= String(payload.startTime))
  }
  if (!isBlank(payload.endTime)) {
    list = list.filter((item) => String(item.alertTime) <= String(payload.endTime))
  }
  list.sort((a, b) => String(b.alertTime).localeCompare(String(a.alertTime)) || Number(b.id) - Number(a.id))
  return paginate(list, payload)
}

function handleAiAlertUpdate(payload = {}) {
  if (isBlank(payload.id)) return fail('报警记录不存在')
  if (isBlank(payload.handleBy)) return fail('处理人不能为空')
  if (isBlank(payload.handleContent)) return fail('处理内容不能为空')
  const target = db.aiAlerts.find((item) => Number(item.id) === Number(payload.id))
  if (!target) return fail('报警记录不存在')
  target.handleBy = String(payload.handleBy).trim()
  target.handleContent = String(payload.handleContent).trim()
  target.handleTime = stampLocal(new Date())
  target.handleState = '1'
  return ok(clone(target), '处理成功')
}

/**
 * 轻量 Mock 适配器：入参与 axios 请求配置保持一致，返回值模拟 response.data。
 * 仅在 VITE_USE_MOCK !== 'false' 时启用。
 */
export function mockAdapter(config = {}) {
  const method = (config.method || 'get').toUpperCase()
  const path = normalizePath(config.url)
  let payload = config.data
  if (typeof payload === 'string') {
    try {
      payload = JSON.parse(payload)
    } catch (e) {
      // 保留原始字符串
    }
  }

  return new Promise((resolve, reject) => {
    setTimeout(() => {
      try {
        if (path === '/login' && method === 'POST') {
          const username = String(payload?.username || '').trim()
          const password = String(payload?.password || '')
          const accounts = {
            admin: { password: 'qst123456', role: 'admin', realName: '系统管理员' },
            safety: { password: '123456', role: 'safety', realName: '安全员张工' }
          }
          const account = accounts[username]
          if (!account || account.password !== password) {
            resolve({ code: 1001, msg: '用户名或密码错误', data: null })
            return
          }
          resolve({
            code: 0,
            msg: '登录成功',
            data: {
              adminToken: `mock-token-${username}-${Date.now()}`,
              user: { username, realName: account.realName, role: account.role }
            }
          })
          return
        }

        if (path === '/dashboard/selectDashboardData' && method === 'POST') {
          resolve(ok(clone(dashboardData), 'success'))
          return
        }

        if (path === '/equipmentType/queryTreeList' && method === 'POST') {
          resolve(ok(stripChildren(db.types), 'success'))
          return
        }
        if (path === '/equipmentType/save' && method === 'POST') {
          const result = handleTypeSave(payload)
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }
        if (path === '/equipmentType/delete' && method === 'POST') {
          const found = findNode(db.types, payload?.typeId)
          if (!found) {
            resolve(fail('设备类型不存在'))
            return
          }
          if (found.node.children?.length) {
            resolve(fail('有子项存在，不能删除'))
            return
          }
          found.siblings.splice(found.siblings.indexOf(found.node), 1)
          saveDb()
          resolve(ok(null, '删除成功'))
          return
        }

        if (path === '/equipmentLocation/queryTreeList' && method === 'POST') {
          resolve(ok(stripChildren(db.locations), 'success'))
          return
        }
        if (path === '/equipmentLocation/save' && method === 'POST') {
          const result = handleLocationSave(payload)
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }
        if (path === '/equipmentLocation/delete' && method === 'POST') {
          const found = findNode(db.locations, payload?.locationId)
          if (!found) {
            resolve(fail('设备位置不存在'))
            return
          }
          if (found.node.children?.length) {
            resolve(fail('有子项存在，不能删除'))
            return
          }
          if (db.assets.some((item) => Number(item.locationId) === Number(found.node.locationId))) {
            resolve(fail('该位置下存在设备，不能删除'))
            return
          }
          found.siblings.splice(found.siblings.indexOf(found.node), 1)
          saveDb()
          resolve(ok(null, '删除成功'))
          return
        }

        if (path === '/equipmentAssets/list' && method === 'POST') {
          resolve(ok({ records: clone(db.assets), total: db.assets.length }, 'success'))
          return
        }
        if (path === '/equipmentAssets/save' && method === 'POST') {
          const result = handleAssetSave(payload)
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }
        if (path === '/equipmentAssets/delete' && method === 'POST') {
          const index = db.assets.findIndex((item) => Number(item.assetId) === Number(payload?.assetId))
          if (index < 0) {
            resolve(fail('设备不存在'))
            return
          }
          db.assets.splice(index, 1)
          saveDb()
          resolve(ok(null, '删除成功'))
          return
        }

        /* ---------------- 任务 6-1 ~ 6-3 机械设备总览与监测分析 ---------------- */
        const assetGetMatch = path.match(/^\/equipmentAssets\/get\/([^/]+)$/)
        if (assetGetMatch && method === 'POST') {
          const asset = findOverviewAsset(assetGetMatch[1])
          if (!asset) {
            resolve(fail('设备不存在'))
            return
          }
          resolve(ok(clone(asset), 'success'))
          return
        }
        if (path === '/equipmentOverview/selectAllEquipData' && method === 'POST') {
          resolve(ok(buildEquipmentOverview(0), 'success'))
          return
        }
        if (path === '/equipmentOverview/selectEquipDataByType' && method === 'POST') {
          resolve(ok(buildEquipmentOverview(payload?.id), 'success'))
          return
        }
        if (path === '/tower/selectAllTower' && method === 'POST') {
          const list = listOverviewAssets()
            .filter((item) => Number(item.typeId) === 145)
            .map((item) => ({
              assetId: item.assetId,
              assetName: item.assetName,
              assetCode: item.assetCode,
              status: Number(item.assetId) === 1 ? 'success' : 'warning',
              statusText: Number(item.assetId) === 1 ? '运行中' : '预警'
            }))
          resolve(ok(list, 'success'))
          return
        }
        const towerAlarmMatch = path.match(/^\/tower\/getTowerAlarmInfo\/([^/]+)$/)
        if (towerAlarmMatch && method === 'POST') {
          resolve(ok(buildDeviceAlarmInfo('tower', towerAlarmMatch[1]), 'success'))
          return
        }
        const towerWorkMatch = path.match(/^\/tower\/getTowerWorkInfo\/([^/]+)$/)
        if (towerWorkMatch && method === 'POST') {
          resolve(ok(buildTowerWorkInfo(towerWorkMatch[1]), 'success'))
          return
        }
        const towerDataMatch = path.match(/^\/tower\/getData\/([^/]+)$/)
        if (towerDataMatch && method === 'POST') {
          resolve(ok(buildTowerRealtime(towerDataMatch[1]), 'success'))
          return
        }
        if (path === '/elevator/selectAllElevator' && method === 'POST') {
          const list = listOverviewAssets()
            .filter((item) => Number(item.typeId) === 115)
            .map((item) => ({
              assetId: item.assetId,
              assetName: item.assetName,
              assetCode: item.assetCode,
              status: Number(item.assetId) === 3 ? 'success' : 'warning',
              statusText: Number(item.assetId) === 3 ? '运行中' : '预警'
            }))
          resolve(ok(list, 'success'))
          return
        }
        const liftAlarmMatch = path.match(/^\/elevator\/getElevatorAlarmInfo\/([^/]+)$/)
        if (liftAlarmMatch && method === 'POST') {
          resolve(ok(buildDeviceAlarmInfo('lift', liftAlarmMatch[1]), 'success'))
          return
        }
        const liftDataMatch = path.match(/^\/elevator\/getData\/([^/]+)$/)
        if (liftDataMatch && method === 'POST') {
          resolve(ok(buildLiftRealtime(liftDataMatch[1]), 'success'))
          return
        }

        /* ---------------- 任务 6-4 ~ 6-5 高支模与深基坑监测 ---------------- */
        if (path === '/hfAndDfp/hfList' && method === 'POST') {
          resolve(ok(listFormworkAssets(), 'success'))
          return
        }
        if (path === '/hfAndDfp/dfpList' && method === 'POST') {
          resolve(ok(listFoundationAssets(), 'success'))
          return
        }
        const hfMonitorMatch = path.match(/^\/hfAndDfp\/monitor\/([^/]+)$/)
        if (hfMonitorMatch && method === 'POST') {
          const monitorAssetId = hfMonitorMatch[1]
          const asset = findOverviewAsset(monitorAssetId)
          const isFormwork = asset && Number(asset.typeId) === 147
          resolve(ok(isFormwork ? buildFormworkMonitorData(monitorAssetId) : buildFoundationMonitorData(monitorAssetId), 'success'))
          return
        }
        const hfAlarmMatch = path.match(/^\/hfAndDfp\/alarm\/([^/]+)$/)
        if (hfAlarmMatch && method === 'POST') {
          resolve(ok(buildMonitorAlarmData(hfAlarmMatch[1]), 'success'))
          return
        }

        /* ---------------- 任务 6-6 设备上下线记录 ---------------- */
        if (path === '/equipmentOffline/selectPage' && method === 'POST') {
          let list = [...db.onOfflineRecords]
          if (!isBlank(payload?.equipmentName)) {
            const kw = String(payload.equipmentName).trim().toLowerCase()
            list = list.filter((item) => String(item.equipmentName || '').toLowerCase().includes(kw))
          }
          if (!isBlank(payload?.equipmentId)) {
            const kw = String(payload.equipmentId).trim().toLowerCase()
            list = list.filter((item) => String(item.equipmentId || '').toLowerCase().includes(kw))
          }
          if (!isBlank(payload?.startTime)) {
            list = list.filter((item) => String(item.monitorTime) >= String(payload.startTime))
          }
          if (!isBlank(payload?.endTime)) {
            list = list.filter((item) => String(item.monitorTime) <= String(payload.endTime))
          }
          list.sort((a, b) => String(b.monitorTime).localeCompare(String(a.monitorTime)) || Number(b.id) - Number(a.id))
          resolve(ok(paginate(list, payload), 'success'))
          return
        }

        /* ---------------- 任务 4-1 设备监测点 ---------------- */
        if (path === '/equipmentMonitorPoint/list' && method === 'POST') {
          let list = db.monitorPoints.map(attachEquipmentName)
          if (!isBlank(payload?.monitorType)) {
            list = list.filter((item) => Number(item.monitorType) === Number(payload.monitorType))
          }
          if (!isBlank(payload?.equipmentId)) {
            list = list.filter((item) => Number(item.equipmentId) === Number(payload.equipmentId))
          }
          if (!isBlank(payload?.pointName)) {
            const kw = String(payload.pointName).trim().toLowerCase()
            list = list.filter((item) => String(item.pointName || '').toLowerCase().includes(kw))
          }
          list = [...list].sort((a, b) => Number(a.sort || 0) - Number(b.sort || 0) || Number(a.id) - Number(b.id))
          resolve(ok(paginate(list, payload), 'success'))
          return
        }
        if (path === '/equipmentMonitorPoint/saveOrUpdate' && method === 'POST') {
          const result = handleMonitorPointSave(payload)
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }
        if (path === '/equipmentMonitorPoint/delete' && method === 'POST') {
          const index = db.monitorPoints.findIndex((item) => Number(item.id) === Number(payload?.id))
          if (index < 0) {
            resolve(fail('监测点不存在'))
            return
          }
          db.monitorPoints.splice(index, 1)
          saveDb()
          resolve(ok(null, '删除成功'))
          return
        }

        /* ---------------- 任务 4-2 环境监测管理 ---------------- */
        if (path === '/environmentMonitorPoint/list' && method === 'POST') {
          resolve(ok(clone(db.envPoints), 'success'))
          return
        }
        if (path === '/environmentMonitorPoint/update' && method === 'POST') {
          const result = handleEnvPointUpdate(payload)
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }

        /* ---------------- 任务 5-1 环境实时监测 ---------------- */
        if (path === '/environmentValue/getEnvironmentInfo' && method === 'POST') {
          resolve(ok(buildEnvironmentInfo(), 'success'))
          return
        }

        /* ---------------- 任务 5-2 环境监测历史数据 ---------------- */
        if (path === '/environmentValue/list' && method === 'POST') {
          let list = [...db.envHistory]
          if (!isBlank(payload?.monitorPointName)) {
            const kw = String(payload.monitorPointName).trim().toLowerCase()
            list = list.filter((item) => String(item.pointName || '').toLowerCase().includes(kw))
          }
          if (!isBlank(payload?.startTime)) {
            list = list.filter((item) => String(item.monitorTime) >= String(payload.startTime))
          }
          if (!isBlank(payload?.endTime)) {
            list = list.filter((item) => String(item.monitorTime) <= String(payload.endTime))
          }
          list.sort((a, b) => String(b.monitorTime).localeCompare(String(a.monitorTime)) || Number(b.id) - Number(a.id))
          resolve(ok(paginate(list, payload), 'success'))
          return
        }

        /* ---------------- 任务 5-3 喷淋任务 ---------------- */
        if (path === '/spraySystem/taskList' && method === 'POST') {
          let list = [...db.sprayTasks]
          if (!isBlank(payload?.taskName)) {
            const kw = String(payload.taskName).trim().toLowerCase()
            list = list.filter((item) => String(item.taskName || '').toLowerCase().includes(kw))
          }
          if (!isBlank(payload?.isEnable)) {
            list = list.filter((item) => String(item.isEnable) === String(payload.isEnable))
          }
          resolve(ok(paginate(list, payload), 'success'))
          return
        }
        if (path === '/spraySystem/update' && method === 'POST') {
          const result = handleSprayTaskSave(payload)
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }
        if (path === '/spraySystem/delete' && method === 'POST') {
          const index = db.sprayTasks.findIndex((item) => Number(item.id) === Number(payload?.id))
          if (index < 0) {
            resolve(fail('喷淋任务不存在'))
            return
          }
          db.sprayTasks.splice(index, 1)
          saveDb()
          resolve(ok(null, '删除成功'))
          return
        }

        /* ---------------- 任务 5-4 自动喷淋记录 ---------------- */
        if (path === '/spraySystem/list' && method === 'POST') {
          let list = [...db.sprayRecords]
          if (!isBlank(payload?.operationType)) {
            list = list.filter((item) => String(item.operationType) === String(payload.operationType))
          }
          if (!isBlank(payload?.assetName)) {
            const kw = String(payload.assetName).trim().toLowerCase()
            list = list.filter((item) => String(item.assetName || '').toLowerCase().includes(kw))
          }
          if (!isBlank(payload?.startTime)) {
            list = list.filter((item) => String(item.operationTime) >= String(payload.startTime))
          }
          if (!isBlank(payload?.endTime)) {
            list = list.filter((item) => String(item.operationTime) <= String(payload.endTime))
          }
          list.sort((a, b) => String(b.operationTime).localeCompare(String(a.operationTime)) || Number(b.id) - Number(a.id))
          resolve(ok(paginate(list, payload), 'success'))
          return
        }

        /* ---------------- 任务 5-5 环境报警 & 任务 6-7 设备报警 ---------------- */
        if (path === '/monitorPointAlert/selectPage' && method === 'POST') {
          resolve(ok(buildMonitorAlarmPage(payload || {}), 'success'))
          return
        }
        if (path === '/monitorPointAlert/update' && method === 'POST') {
          const deviceResult = handleDeviceAlarmUpdate(payload || {})
          if (deviceResult) {
            if (deviceResult.code === 0) saveDb()
            resolve(deviceResult)
            return
          }
          const result = handleEnvAlarmUpdate(payload || {})
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }

        /* ---------------- 任务 7-1 ~ 7-2 现场监控与风险识别设置 ---------------- */
        if (path === '/camera/list' && method === 'POST') {
          resolve(ok(buildCameraList(payload || {}), 'success'))
          return
        }
        if (path === '/camera/update' && method === 'POST') {
          const result = handleCameraUpdate(payload || {})
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }

        /* ---------------- 任务 7-3 AI 风险识别与处理 ---------------- */
        if (path === '/aiAlert/selectPage' && method === 'POST') {
          resolve(ok(buildAiAlertPage(payload || {}), 'success'))
          return
        }
        if (path === '/aiAlert/update' && method === 'POST') {
          const result = handleAiAlertUpdate(payload || {})
          if (result.code === 0) saveDb()
          resolve(result)
          return
        }

        reject({ response: { status: 404, data: { code: 404, msg: `Mock 未实现的接口：${method} ${path}` } } })
      } catch (error) {
        reject({ response: { status: 500, data: { code: 500, msg: error.message || 'Mock 处理异常' } } })
      }
    }, 60)
  })
}