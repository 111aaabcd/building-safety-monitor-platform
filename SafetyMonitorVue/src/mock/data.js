// 本地演示数据：仅用于没有后端时的前端联调与验收，不等同于真实生产数据。
export const seedDeviceTypes = [
  {
    typeId: 100,
    typePid: 0,
    typeCode: 'LARGE',
    typeName: '大型机械设备',
    sort: '1',
    children: [
      { typeId: 145, typePid: 100, typeCode: 'TOWER', typeName: '塔吊监测', sort: '1', children: [] },
      { typeId: 115, typePid: 100, typeCode: 'HOIST', typeName: '升降机监测', sort: '2', children: [] }
    ]
  },
  {
    typeId: 200,
    typePid: 0,
    typeCode: 'ENV',
    typeName: '施工环境与安防',
    sort: '2',
    children: [
      { typeId: 507, typePid: 200, typeCode: 'ENV-MON', typeName: '扬尘噪声监测', sort: '1', children: [] },
      { typeId: 520, typePid: 200, typeCode: 'SPRAY', typeName: '喷淋降尘设备', sort: '2', children: [] },
      { typeId: 530, typePid: 200, typeCode: 'CAMERA', typeName: 'AI 摄像头', sort: '3', children: [] }
    ]
  }
]

export const seedLocations = [
  {
    locationId: 1,
    locationPid: 0,
    locationCode: 'SITE',
    locationName: '滨江智慧工地',
    sort: '1',
    children: [
      { locationId: 101, locationPid: 1, locationCode: 'BLD-01', locationName: '1#楼施工区', sort: '1', children: [] },
      { locationId: 102, locationPid: 1, locationCode: 'BLD-02', locationName: '2#楼施工区', sort: '2', children: [] },
      { locationId: 103, locationPid: 1, locationCode: 'CRANE-ZONE', locationName: '塔吊作业区', sort: '3', children: [] },
      {
        locationId: 104,
        locationPid: 1,
        locationCode: 'MAT-ZONE',
        locationName: '材料堆场与加工区',
        sort: '4',
        children: [
          { locationId: 1041, locationPid: 104, locationCode: 'MAT-REBAR', locationName: '钢筋加工棚', sort: '1', children: [] }
        ]
      }
    ]
  }
]

export const seedAssets = [
  {
    assetId: 1,
    assetName: '1#塔吊',
    assetCode: 'T-001',
    locationId: 101,
    locationName: '1#楼施工区',
    typeId: 145,
    typeName: '塔吊监测',
    sort: 1,
    status: '1',
    openStatus: 1,
    brand: '中联重科',
    specification: 'QTP125',
    model: 'ZJ125',
    level: '高',
    factory: '中联重科股份有限公司',
    productionDate: '2022-03-18',
    supplier: '华东建机租赁有限公司',
    supplyDate: '2022-05-06',
    acceptanceDate: '2022-05-20',
    installDate: '2022-05-22',
    startDate: '2022-06-01',
    scrapPre: '2032-06-01',
    serviceTerm: 24,
    scrapDate: '2032-06-01',
    serviceDate: '2028-06-01',
    original: 128,
    originalPre: 96,
    remarks: '主楼结构吊装主力设备',
    planeCoordinatePc: '-12,18',
    planeCoordinatePc_x: '-12',
    planeCoordinatePc_y: '18',
    platform: 'platform1',
    platformEqCode: 'TCP-TOWER-001',
    extraParams: {
      id: 1,
      forwardArmLength: '55',
      backwardArmLength: '14',
      ratedLoad: '8',
      maxLoad: '10',
      maxHeight: '120',
      ratedMoment: '1250'
    }
  },
  {
    assetId: 2,
    assetName: '2#塔吊',
    assetCode: 'T-002',
    locationId: 102,
    locationName: '2#楼施工区',
    typeId: 145,
    typeName: '塔吊监测',
    sort: 2,
    status: '1',
    openStatus: 1,
    brand: '徐工机械',
    specification: 'XGT100',
    model: 'XGT100A',
    level: '高',
    factory: '徐工集团工程机械股份有限公司',
    productionDate: '2023-01-10',
    supplier: '华东建机租赁有限公司',
    supplyDate: '2023-03-02',
    acceptanceDate: '2023-03-16',
    installDate: '2023-03-18',
    startDate: '2023-04-01',
    scrapPre: '2033-04-01',
    serviceTerm: 24,
    scrapDate: '2033-04-01',
    serviceDate: '2029-04-01',
    original: 116,
    originalPre: 88,
    remarks: '',
    planeCoordinatePc: '16,-8',
    planeCoordinatePc_x: '16',
    planeCoordinatePc_y: '-8',
    platform: 'platform1',
    platformEqCode: 'TCP-TOWER-002',
    extraParams: {
      id: 2,
      forwardArmLength: '50',
      backwardArmLength: '12',
      ratedLoad: '6',
      maxLoad: '8',
      maxHeight: '110',
      ratedMoment: '1000'
    }
  },
  {
    assetId: 3,
    assetName: '1#施工升降机',
    assetCode: 'H-001',
    locationId: 101,
    locationName: '1#楼施工区',
    typeId: 115,
    typeName: '升降机监测',
    sort: 3,
    status: '1',
    openStatus: 1,
    brand: '中联重科',
    specification: 'SC200/200',
    model: 'SC200/200G',
    level: '高',
    factory: '中联重科股份有限公司',
    productionDate: '2022-08-09',
    supplier: '华东建机租赁有限公司',
    supplyDate: '2022-10-11',
    acceptanceDate: '2022-10-25',
    installDate: '2022-10-28',
    startDate: '2022-11-05',
    scrapPre: '2032-11-05',
    serviceTerm: 24,
    scrapDate: '2032-11-05',
    serviceDate: '2028-11-05',
    original: 42,
    originalPre: 33,
    remarks: '双笼变频施工升降机',
    planeCoordinatePc: '4,6',
    planeCoordinatePc_x: '4',
    planeCoordinatePc_y: '6',
    platform: 'platform1',
    platformEqCode: 'TCP-HOIST-001',
    extraParams: {
      id: 3,
      ratedWeight: '2t',
      basicHeight: '6m',
      ascendingSpeed: '1.0m/s',
      ratedLoad: '20',
      cabinSize: '3.2m×1.5m×2.5m',
      maxAscendingHeight: '150m'
    }
  },
  {
    assetId: 4,
    assetName: '扬尘噪声监测点',
    assetCode: 'E-001',
    locationId: 103,
    locationName: '塔吊作业区',
    typeId: 507,
    typeName: '扬尘噪声监测',
    sort: 4,
    status: '1',
    openStatus: 1,
    brand: '海康威视',
    specification: 'HK-ENV-200',
    model: 'HK-ENV-200',
    level: '中',
    factory: '杭州海康威视数字技术股份有限公司',
    productionDate: '2023-06-15',
    supplier: '上海智联安防有限公司',
    supplyDate: '2023-07-01',
    acceptanceDate: '2023-07-10',
    installDate: '2023-07-12',
    startDate: '2023-07-15',
    scrapPre: '2030-07-15',
    serviceTerm: 18,
    scrapDate: '2030-07-15',
    serviceDate: '2027-07-15',
    original: 8.6,
    originalPre: 6.2,
    remarks: '实时监测 PM2.5、PM10、噪声、温湿度',
    planeCoordinatePc: '-2,-20',
    planeCoordinatePc_x: '-2',
    planeCoordinatePc_y: '-20',
    platform: 'platform2',
    platformEqCode: 'HW-IOT-ENV-001',
    extraParams: null
  },
  {
    assetId: 5,
    assetName: '南门 AI 摄像头',
    assetCode: 'C-001',
    locationId: 1,
    locationName: '滨江智慧工地',
    typeId: 530,
    typeName: 'AI 摄像头',
    sort: 5,
    status: '1',
    openStatus: 1,
    brand: '大华股份',
    specification: 'DH-IPC-HFW',
    model: 'DH-IPC-HFW4443',
    level: '中',
    factory: '浙江大华技术股份有限公司',
    productionDate: '2023-09-20',
    supplier: '上海智联安防有限公司',
    supplyDate: '2023-10-08',
    acceptanceDate: '2023-10-15',
    installDate: '2023-10-16',
    startDate: '2023-10-20',
    scrapPre: '2029-10-20',
    serviceTerm: 18,
    scrapDate: '2029-10-20',
    serviceDate: '2026-10-20',
    original: 1.8,
    originalPre: 1.2,
    remarks: '出入口人脸与安全帽识别',
    planeCoordinatePc: '0,30',
    planeCoordinatePc_x: '0',
    planeCoordinatePc_y: '30',
    platform: 'platform3',
    platformEqCode: 'MQTT-CAM-001',
    extraParams: null
  },
  {
    assetId: 6,
    assetName: '围挡喷淋主机',
    assetCode: 'S-001',
    locationId: 103,
    locationName: '塔吊作业区',
    typeId: 520,
    typeName: '喷淋降尘设备',
    sort: 6,
    status: '0',
    openStatus: 0,
    brand: '南京润邦',
    specification: 'RB-PL-30',
    model: 'RB-PL-30',
    level: '低',
    factory: '南京润邦环保科技有限公司',
    productionDate: '2023-04-02',
    supplier: '南京润邦环保科技有限公司',
    supplyDate: '2023-04-18',
    acceptanceDate: '2023-04-25',
    installDate: '2023-04-26',
    startDate: '2023-05-01',
    scrapPre: '2030-05-01',
    serviceTerm: 12,
    scrapDate: '2030-05-01',
    serviceDate: '2026-05-01',
    original: 3.6,
    originalPre: 2.4,
    remarks: '围挡喷淋与塔吊喷淋联动',
    planeCoordinatePc: '8,26',
    planeCoordinatePc_x: '8',
    planeCoordinatePc_y: '26',
    platform: 'platform2',
    platformEqCode: 'HW-IOT-SPRAY-001',
    extraParams: null
  }
]

export const dashboardData = {
  realTimeList: [
    { monitorPointCode: 'temp', name: '温度', value: '26.5', unit: '℃' },
    { monitorPointCode: 'humi', name: '湿度', value: '58', unit: '%' },
    { monitorPointCode: 'windSpeed', name: '风力', value: '3', unit: '级' },
    { monitorPointCode: 'noise', name: '噪音', value: '62.4', unit: 'dB' },
    { monitorPointCode: 'pm25', name: 'PM2.5', value: '53.0', unit: 'μg/m³' },
    { monitorPointCode: 'pm10', name: 'PM10', value: '63.9', unit: 'μg/m³' }
  ],
  buildAssetCount: [
    { type_name: '塔吊', total_equipment: 2, online_equipment: 2, alert_count: 1 },
    { type_name: '升降机', total_equipment: 1, online_equipment: 1, alert_count: 0 },
    { type_name: '高支模监测', total_equipment: 4, online_equipment: 4, alert_count: 1 },
    { type_name: '基坑监测', total_equipment: 3, online_equipment: 2, alert_count: 1 }
  ],
  alertTypeAndCount: [
    { content: '未戴安全帽', numb: 8 },
    { content: '未穿安全衣', numb: 6 },
    { content: '塔吊超载', numb: 3 },
    { content: '明火烟雾', numb: 2 },
    { content: '吸烟', numb: 5 },
    { content: '升降机超载', numb: 4 },
    { content: '深基坑位移', numb: 1 }
  ],
  spraySystemList: [
    { assetLocation: '1#楼东侧围挡', pointName: '自动喷淋', assetName: '喷淋主机-01', operationTime: '2026-12-28T08:35:00+08:00', operationType: '1' },
    { assetLocation: '2#楼北侧道路', pointName: '雾炮机', assetName: '雾炮机-02', operationTime: '2026-12-28T09:10:00+08:00', operationType: '2' },
    { assetLocation: '塔吊作业区', pointName: '塔吊喷淋', assetName: '喷淋主机-03', operationTime: '2026-12-28T09:42:00+08:00', operationType: '1' },
    { assetLocation: '材料堆场', pointName: '自动喷淋', assetName: '喷淋主机-01', operationTime: '2026-12-28T10:05:00+08:00', operationType: '1' },
    { assetLocation: '南门出入口', pointName: '雾炮机', assetName: '雾炮机-01', operationTime: '2026-12-28T10:26:00+08:00', operationType: '2' }
  ],
  alertList: [
    { content: '未佩戴安全帽（2人）', locationName: '1#楼施工区', createTime: '2026-12-28 10:32:18', alertType: '1', handleState: '0' },
    { content: '塔吊力矩达到额定值 92%', locationName: '1#塔吊', createTime: '2026-12-28 10:18:05', alertType: '1', handleState: '0' },
    { content: '裸露垃圾未覆盖', locationName: '材料堆场与加工区', createTime: '2026-12-28 09:54:37', alertType: '2', handleState: '0' },
    { content: 'PM10 小时均值接近限值', locationName: '2#楼施工区', createTime: '2026-12-28 09:21:12', alertType: '2', handleState: '1' },
    { content: '升降机超载报警', locationName: '1#施工升降机', createTime: '2026-12-28 08:47:50', alertType: '1', handleState: '1' },
    { content: '深基坑水平位移 +2.1mm', locationName: '基坑东侧', createTime: '2026-12-28 08:12:06', alertType: '2', handleState: '1' }
  ]
}
// ============================================================
// 任务 4 ~ 任务 5 演示种子数据（仅用于本地 Mock 联调）
// ============================================================
const seedPad = (n) => String(n).padStart(2, '0')
function seedDateTime(date) {
  return `${date.getFullYear()}-${seedPad(date.getMonth() + 1)}-${seedPad(date.getDate())} ${seedPad(date.getHours())}:${seedPad(date.getMinutes())}:${seedPad(date.getSeconds())}`
}
function seedDateOnly(date) {
  return `${date.getFullYear()}-${seedPad(date.getMonth() + 1)}-${seedPad(date.getDate())}`
}
// 以今天为基准，daysOffset 可为负数；返回 YYYY-MM-DD HH:mm:ss
export function seedDateTimeOffset(daysOffset = 0, hour = 9, minute = 0, second = 0) {
  const d = new Date()
  d.setDate(d.getDate() + daysOffset)
  d.setHours(hour, minute, second, 0)
  return seedDateTime(d)
}

// ---------------- 4-1 设备监测点 ----------------
const monitorPointDefs = [
  // 1#塔吊（设备 1，类型 13）
  { code: 'T1-WEIGHT', name: '1#塔吊-吊重', eq: 1, type: 13, sub: 1301, subName: '吊重', param: 'weight', unit: 't', stat: '2', wu: 6, wl: 0, au: 8, al: 0 },
  { code: 'T1-AMPLITUDE', name: '1#塔吊-幅度', eq: 1, type: 13, sub: 1302, subName: '幅度', param: 'amplitude', unit: 'm', stat: '2', wu: 50, wl: 0, au: 55, al: 0 },
  { code: 'T1-OBLIQUITY', name: '1#塔吊-倾角', eq: 1, type: 13, sub: 1303, subName: '倾角', param: 'obliguity', unit: '°', stat: '2', wu: 3, wl: -3, au: 5, al: -5 },
  { code: 'T1-WIND', name: '1#塔吊-风速', eq: 1, type: 13, sub: 1304, subName: '风速', param: 'windSpeed', unit: 'm/s', stat: '1', wu: 8, wl: 0, au: 10, al: 0 },
  { code: 'T1-MOMENT', name: '1#塔吊-力矩', eq: 1, type: 13, sub: 1305, subName: '力矩', param: 'moment', unit: 'kN·m', stat: '2', wu: 1100, wl: 0, au: 1250, al: 0 },
  { code: 'T1-HEIGHT', name: '1#塔吊-高度', eq: 1, type: 13, sub: 1306, subName: '高度', param: 'height', unit: 'm', stat: '2', wu: 100, wl: 0, au: 115, al: 0 },
  { code: 'T1-ROTATION', name: '1#塔吊-转角', eq: 1, type: 13, sub: 1307, subName: '转角', param: 'rotation_angle', unit: '°', stat: '1', wu: 540, wl: -540, au: 600, al: -600 },
  // 2#塔吊（设备 2，类型 13）
  { code: 'T2-WEIGHT', name: '2#塔吊-吊重', eq: 2, type: 13, sub: 1301, subName: '吊重', param: 'weight', unit: 't', stat: '2', wu: 5, wl: 0, au: 6, al: 0 },
  { code: 'T2-AMPLITUDE', name: '2#塔吊-幅度', eq: 2, type: 13, sub: 1302, subName: '幅度', param: 'amplitude', unit: 'm', stat: '2', wu: 45, wl: 0, au: 50, al: 0 },
  { code: 'T2-MOMENT', name: '2#塔吊-力矩', eq: 2, type: 13, sub: 1305, subName: '力矩', param: 'moment', unit: 'kN·m', stat: '2', wu: 880, wl: 0, au: 1000, al: 0 },
  { code: 'T2-HEIGHT', name: '2#塔吊-高度', eq: 2, type: 13, sub: 1306, subName: '高度', param: 'height', unit: 'm', stat: '2', wu: 95, wl: 0, au: 110, al: 0 },
  // 1#施工升降机（设备 3，类型 14）
  { code: 'H1-HEIGHT', name: '1#升降机-高度', eq: 3, type: 14, sub: 1405, subName: '高度', param: 'height', unit: 'm', stat: '2', wu: 140, wl: 0, au: 150, al: 0 },
  { code: 'H1-SPEED', name: '1#升降机-速度', eq: 3, type: 14, sub: 1406, subName: '速度', param: 'speed', unit: 'm/s', stat: '2', wu: 0.8, wl: 0, au: 1, al: 0 },
  { code: 'H1-WEIGHT', name: '1#升降机-吊重', eq: 3, type: 14, sub: 1407, subName: '吊重', param: 'weight', unit: 't', stat: '2', wu: 1.8, wl: 0, au: 2, al: 0 },
  { code: 'H1-PEOPLE', name: '1#升降机-人数', eq: 3, type: 14, sub: 1408, subName: '人数', param: 'numberOfPeople', unit: '人', stat: '2', wu: 8, wl: 0, au: 9, al: 0 },
  // 扬尘噪声监测点（设备 4，类型 10）
  { code: 'E1-PM25', name: '扬尘噪声监测点-PM2.5', eq: 4, type: 10, sub: 1001, subName: 'PM2.5', param: 'pm25', unit: 'μg/m³', stat: '1', wu: 75, wl: 0, au: 115, al: 0, spray: true, startSpray: 75, closeSpray: 50 },
  { code: 'E1-PM10', name: '扬尘噪声监测点-PM10', eq: 4, type: 10, sub: 1002, subName: 'PM10', param: 'pm10', unit: 'μg/m³', stat: '1', wu: 150, wl: 0, au: 250, al: 0, spray: true, startSpray: 150, closeSpray: 95 },
  { code: 'E1-NOISE', name: '扬尘噪声监测点-噪声', eq: 4, type: 10, sub: 1003, subName: '噪音', param: 'noise', unit: 'dB', stat: '1', wu: 70, wl: 35, au: 75, al: 30 },
  { code: 'E1-TEMP', name: '扬尘噪声监测点-温度', eq: 4, type: 10, sub: 1004, subName: '温度', param: 'temp', unit: '℃', stat: '1', wu: 35, wl: -5, au: 38, al: -10 },
  { code: 'E1-HUMI', name: '扬尘噪声监测点-湿度', eq: 4, type: 10, sub: 1005, subName: '湿度', param: 'humi', unit: '%', stat: '1', wu: 90, wl: 20, au: 95, al: 10 },
  { code: 'E1-WIND-SPEED', name: '扬尘噪声监测点-风速', eq: 4, type: 10, sub: 1007, subName: '风速', param: 'windSpeed', unit: 'm/s', stat: '1', wu: 8, wl: 0, au: 10, al: 0 },
  { code: 'E1-WIND-DIR', name: '扬尘噪声监测点-风向', eq: 4, type: 10, sub: 1006, subName: '风向', param: 'windDir', unit: '°', stat: '3', wu: 360, wl: 0, au: 360, al: 0 },
  { code: 'E1-TSP', name: '扬尘噪声监测点-TSP', eq: 4, type: 10, sub: 1008, subName: 'TSP', param: 'tsp', unit: 'μg/m³', stat: '1', wu: 150, wl: 0, au: 200, al: 0, spray: true, startSpray: 150, closeSpray: 90 },
  { code: 'E1-AIR-PRES', name: '扬尘噪声监测点-气压', eq: 4, type: 10, sub: 1009, subName: '气压', param: 'airPres', unit: 'kPa', stat: '1', wu: 103, wl: 98, au: 105, al: 96 }
]

export const seedMonitorPoints = monitorPointDefs.map((d, index) => {
  const x = 80 + (index % 6) * 36
  const y = 50 + (index % 4) * 28
  const z = 300 + (index % 3) * 60
  return {
    id: index + 1,
    pointCode: d.code,
    pointName: d.name,
    monitorType: d.type,
    monitorSonType: d.sub,
    equipmentId: d.eq,
    deviceCode: d.param,
    statisticalType: d.stat,
    unit: d.unit,
    sort: index + 1,
    warnUpper: d.wu,
    warnLower: d.wl,
    alarmUpper: d.au,
    alarmLower: d.al,
    rangeTime: d.spray ? 5 : 0,
    isSpraySystem: d.spray ? '1' : '0',
    startSprayValue: d.spray ? d.startSpray : '',
    closeSprayValue: d.spray ? d.closeSpray : '',
    pointLocation: `${x},${y},${z}`,
    pointLocation_x: String(x),
    pointLocation_y: String(y),
    pointLocation_z: String(z),
    status: '1',
    value: null
  }
})

// ---------------- 4-2 环境监测点（报警阈值配置） ----------------
export const seedEnvPoints = [
  { id: 1, pointCode: 'ENV-PM25', pointName: 'PM2.5 监测点', deviceCode: 'pm25', unit: 'μg/m³', warnUpper: 75, warnLower: 0, alarmUpper: 115, alarmLower: 0 },
  { id: 2, pointCode: 'ENV-PM10', pointName: 'PM10 监测点', deviceCode: 'pm10', unit: 'μg/m³', warnUpper: 150, warnLower: 0, alarmUpper: 250, alarmLower: 0 },
  { id: 3, pointCode: 'ENV-NOISE', pointName: '噪声监测点', deviceCode: 'noise', unit: 'dB', warnUpper: 70, warnLower: 35, alarmUpper: 75, alarmLower: 30 },
  { id: 4, pointCode: 'ENV-TEMP', pointName: '温度监测点', deviceCode: 'temp', unit: '℃', warnUpper: 35, warnLower: -5, alarmUpper: 38, alarmLower: -10 },
  { id: 5, pointCode: 'ENV-HUMI', pointName: '湿度监测点', deviceCode: 'humi', unit: '%', warnUpper: 90, warnLower: 20, alarmUpper: 95, alarmLower: 10 },
  { id: 6, pointCode: 'ENV-WIND', pointName: '风速监测点', deviceCode: 'windSpeed', unit: 'm/s', warnUpper: 8, warnLower: 0, alarmUpper: 10, alarmLower: 0 },
  { id: 7, pointCode: 'ENV-WINDDIR', pointName: '风向监测点', deviceCode: 'windDir', unit: '°', warnUpper: 360, warnLower: 0, alarmUpper: 360, alarmLower: 0 },
  { id: 8, pointCode: 'ENV-PRES', pointName: '气压监测点', deviceCode: 'airPres', unit: 'kPa', warnUpper: 103, warnLower: 98, alarmUpper: 105, alarmLower: 96 },
  { id: 9, pointCode: 'ENV-TSP', pointName: 'TSP 监测点', deviceCode: 'tsp', unit: 'μg/m³', warnUpper: 150, warnLower: 0, alarmUpper: 200, alarmLower: 0 }
]

// ---------------- 5-2 环境监测历史数据 ----------------
const historyPointDefs = [
  { code: 'pm25', pointName: 'PM2.5 监测点', unit: 'μg/m³', upper: 75, lower: 0, base: 52, step: 11 },
  { code: 'pm10', pointName: 'PM10 监测点', unit: 'μg/m³', upper: 150, lower: 0, base: 92, step: 18 },
  { code: 'noise', pointName: '噪声监测点', unit: 'dB', upper: 70, lower: 35, base: 61, step: 6 },
  { code: 'temp', pointName: '温度监测点', unit: '℃', upper: 35, lower: -5, base: 24, step: 3.6 },
  { code: 'humi', pointName: '湿度监测点', unit: '%', upper: 90, lower: 20, base: 58, step: 9 },
  { code: 'windSpeed', pointName: '风速监测点', unit: 'm/s', upper: 8, lower: 0, base: 2.8, step: 1.4 }
]
const envHistorySeed = []
let envHistoryId = 1
for (let day = 0; day < 5; day++) {
  historyPointDefs.forEach((def, idx) => {
    let value = Number((def.base + Math.sin(day + idx) * def.step + (idx % 2 ? 1.5 : -1)).toFixed(1))
    if (day === 0 && def.code === 'pm25') value = 86.4
    if (day === 0 && def.code === 'noise') value = 73.8
    if (day === 1 && def.code === 'temp') value = 36.2
    if (day === 2 && def.code === 'humi') value = 12.5
    if (day === 3 && def.code === 'windSpeed') value = 9.2
    const hour = 8 + idx * 2
    const minute = (day * 7) % 60
    envHistorySeed.push({
      id: envHistoryId++,
      monitorPointCode: def.code,
      pointName: def.pointName,
      value,
      unit: def.unit,
      alarmUpper: def.upper,
      alarmLower: def.lower,
      upperLimit: def.upper,
      lowerLimit: def.lower,
      monitorTime: seedDateTimeOffset(-day, hour, minute, 0)
    })
  })
}
export const seedEnvHistory = envHistorySeed

// ---------------- 5-3 喷淋任务 ----------------
export const seedSprayTasks = [
  { id: 1, taskName: '1#楼东侧围挡早间喷淋', startTime: seedDateTimeOffset(0, 6, 30, 0), duration: 15, cycle: 1, cycleUnit: 'DAYS', isEnable: '0', nextTime: seedDateTimeOffset(1, 6, 30, 0) },
  { id: 2, taskName: '2#楼北侧道路午间降尘', startTime: seedDateTimeOffset(0, 12, 0, 0), duration: 10, cycle: 1, cycleUnit: 'DAYS', isEnable: '0', nextTime: seedDateTimeOffset(1, 12, 0, 0) },
  { id: 3, taskName: '塔吊作业区雾炮联动', startTime: seedDateTimeOffset(0, 9, 0, 0), duration: 20, cycle: 2, cycleUnit: 'HOURS', isEnable: '0', nextTime: seedDateTimeOffset(1, 9, 0, 0) },
  { id: 4, taskName: '材料堆场扬尘应急喷淋', startTime: seedDateTimeOffset(0, 14, 30, 0), duration: 8, cycle: 1, cycleUnit: 'DAYS', isEnable: '1', nextTime: seedDateTimeOffset(1, 14, 30, 0) },
  { id: 5, taskName: '南门出入口降尘', startTime: seedDateTimeOffset(0, 8, 15, 0), duration: 12, cycle: 1, cycleUnit: 'DAYS', isEnable: '0', nextTime: seedDateTimeOffset(1, 8, 15, 0) },
  { id: 6, taskName: '围挡喷淋夜间模式', startTime: seedDateTimeOffset(0, 22, 0, 0), duration: 10, cycle: 1, cycleUnit: 'DAYS', isEnable: '1', nextTime: seedDateTimeOffset(1, 22, 0, 0) },
  { id: 7, taskName: '高温时段加密喷淋', startTime: seedDateTimeOffset(0, 13, 0, 0), duration: 6, cycle: 30, cycleUnit: 'MINUTES', isEnable: '0', nextTime: seedDateTimeOffset(1, 13, 0, 0) },
  { id: 8, taskName: '主道路周末大冲洗', startTime: seedDateTimeOffset(0, 10, 0, 0), duration: 25, cycle: 1, cycleUnit: 'WEEKS', isEnable: '1', nextTime: seedDateTimeOffset(3, 10, 0, 0) },
  { id: 9, taskName: '月度围挡喷淋检修测试', startTime: seedDateTimeOffset(0, 15, 0, 0), duration: 5, cycle: 1, cycleUnit: 'MONTHS', isEnable: '1', nextTime: seedDateTimeOffset(10, 15, 0, 0) },
  { id: 10, taskName: '塔吊喷淋大风联动', startTime: seedDateTimeOffset(0, 7, 45, 0), duration: 15, cycle: 4, cycleUnit: 'HOURS', isEnable: '0', nextTime: seedDateTimeOffset(1, 7, 45, 0) },
  { id: 11, taskName: '2#楼东侧围挡定时喷淋', startTime: seedDateTimeOffset(0, 6, 0, 0), duration: 10, cycle: 2, cycleUnit: 'DAYS', isEnable: '0', nextTime: seedDateTimeOffset(2, 6, 0, 0) },
  { id: 12, taskName: '基坑作业面雾炮降尘', startTime: seedDateTimeOffset(0, 11, 30, 0), duration: 18, cycle: 1, cycleUnit: 'DAYS', isEnable: '1', nextTime: seedDateTimeOffset(1, 11, 30, 0) }
]

// ---------------- 5-4 自动喷淋记录 ----------------
const spraySpots = [
  { assetName: '1#围挡喷淋主机', assetLocation: '1#楼东侧围挡' },
  { assetName: '塔吊喷淋主机', assetLocation: '塔吊作业区' },
  { assetName: '雾炮机-01', assetLocation: '南门出入口' },
  { assetName: '2#楼喷淋主机', assetLocation: '2#楼北侧道路' },
  { assetName: '材料堆场喷淋主机', assetLocation: '材料堆场' },
  { assetName: '基坑雾炮机-02', assetLocation: '基坑作业区' }
]
const startReasons = ['PM10 超阈值自动启动', '定时任务触发启动', '平台远程手动启动', '扬尘浓度超限联动启动']
const stopReasons = ['喷淋时长到达自动关闭', '扬尘浓度回落自动停止', '平台远程手动停止', '设备低水位保护停止']
const sprayRecordSeed = []
const recordBase = new Date()
for (let i = 0; i < 26; i++) {
  const spot = spraySpots[i % spraySpots.length]
  const time = new Date(recordBase.getTime() - i * 155 * 60 * 1000)
  const operationType = i % 2 === 0 ? '0' : '1'
  sprayRecordSeed.push({
    id: i + 1,
    assetName: spot.assetName,
    assetLocation: spot.assetLocation,
    operationType,
    operationReason: operationType === '0' ? startReasons[i % startReasons.length] : stopReasons[i % stopReasons.length],
    operationTime: seedDateTime(time)
  })
}
export const seedSprayRecords = sprayRecordSeed

// ---------------- 5-5 环境监测报警记录 ----------------
const alarmTemplates = [
  { alarmType: '1', content: 'PM2.5 浓度超过报警上限', monitorData: '118.6', unit: 'μg/m³', alarmUpper: 115, alarmLower: 0 },
  { alarmType: '0', content: 'PM2.5 浓度超过预警上限', monitorData: '82.4', unit: 'μg/m³', alarmUpper: 75, alarmLower: 0 },
  { alarmType: '1', content: 'PM10 浓度超过报警上限', monitorData: '263.5', unit: 'μg/m³', alarmUpper: 250, alarmLower: 0 },
  { alarmType: '0', content: 'PM10 浓度超过预警上限', monitorData: '162.8', unit: 'μg/m³', alarmUpper: 150, alarmLower: 0 },
  { alarmType: '1', content: '噪声值超过报警上限', monitorData: '78.2', unit: 'dB', alarmUpper: 75, alarmLower: 30 },
  { alarmType: '0', content: '噪声值超过预警上限', monitorData: '72.6', unit: 'dB', alarmUpper: 70, alarmLower: 35 },
  { alarmType: '1', content: 'TSP 浓度超过报警上限', monitorData: '214.0', unit: 'μg/m³', alarmUpper: 200, alarmLower: 0 },
  { alarmType: '0', content: 'TSP 浓度超过预警上限', monitorData: '158.3', unit: 'μg/m³', alarmUpper: 150, alarmLower: 0 },
  { alarmType: '1', content: '温度超过报警上限', monitorData: '38.6', unit: '℃', alarmUpper: 38, alarmLower: -10 },
  { alarmType: '0', content: '温度超过预警上限', monitorData: '35.8', unit: '℃', alarmUpper: 35, alarmLower: -5 },
  { alarmType: '1', content: '湿度低于报警下限', monitorData: '8.2', unit: '%', alarmUpper: 95, alarmLower: 10 },
  { alarmType: '0', content: '风速超过预警上限', monitorData: '8.6', unit: 'm/s', alarmUpper: 8, alarmLower: 0 }
]
const alarmMeasurePool = [
  '已联动启动围挡喷淋降尘，并通知作业班组暂停扬尘作业。',
  '已安排安全员现场核查，加强洒水降尘并覆盖裸土。',
  '已要求相关作业面暂停施工，复测达标后恢复作业。'
]
const alarmConcluPool = [
  '现场扬尘浓度已回落至正常范围，持续跟踪监测。',
  '隐患已消除，实测数据恢复正常。',
  '已落实降尘措施，后续加强巡查频次。'
]
const envAlarmSeed = []
const alarmBase = new Date()
for (let i = 0; i < 18; i++) {
  const tpl = alarmTemplates[i % alarmTemplates.length]
  const handled = i % 2 === 1
  const time = new Date(alarmBase.getTime() - i * 132 * 60 * 1000 - 12 * 60 * 1000)
  envAlarmSeed.push({
    id: i + 1,
    monitorAlertType: 4,
    ...tpl,
    createTime: seedDateTime(time),
    handleState: handled ? '1' : '0',
    handleBy: handled ? ['安全员张工', '安全员李工', '项目值班员王工'][i % 3] : '',
    handleMeasures: handled ? alarmMeasurePool[i % alarmMeasurePool.length] : '',
    handleConclu: handled ? alarmConcluPool[i % alarmConcluPool.length] : ''
  })
}
export const seedEnvAlarms = envAlarmSeed

// ============================================================
// 任务 6-1 ~ 任务 6-3 机械设备总览补充设备（仅用于设备监控页面）
// 单独存放，不改变设备参数管理页原有的 6 台设备档案
// ============================================================
export const seedOverviewAssets = [
  {
    assetId: 701,
    assetName: '2#施工升降机',
    assetCode: 'H-002',
    locationId: 102,
    locationName: '2#楼施工区',
    typeId: 115,
    typeName: '升降机监测',
    sort: 7,
    status: '1',
    openStatus: 1,
    brand: '徐工机械',
    specification: 'SC200/200',
    model: 'XGT200',
    level: '高',
    factory: '徐工集团工程机械股份有限公司',
    remarks: '2#楼结构施工垂直运输设备',
    planeCoordinatePc: '22,14',
    planeCoordinatePc_x: '22',
    planeCoordinatePc_y: '14',
    platform: 'platform1',
    platformEqCode: 'TCP-HOIST-002',
    extraParams: {
      id: 701,
      ratedWeight: '2000',
      basicHeight: '6',
      ascendingSpeed: '1.0',
      ratedLoad: '20',
      cabinSize: '3.2m×1.5m×2.5m',
      maxAscendingHeight: '150'
    }
  },
  {
    assetId: 702,
    assetName: '1#深基坑监测',
    assetCode: 'P-001',
    locationId: 102,
    locationName: '2#楼施工区',
    typeId: 148,
    typeName: '深基坑监测',
    sort: 8,
    status: '1',
    openStatus: 1,
    brand: '中岩科技',
    specification: 'JK-800',
    model: 'JK-800',
    level: '高',
    remarks: '基坑支护结构变形与地下水位自动化监测',
    planeCoordinatePc: '-33,26',
    planeCoordinatePc_x: '-33',
    planeCoordinatePc_y: '26',
    platform: 'platform2',
    platformEqCode: 'MQTT-PIT-001',
    extraParams: {
      pitDepth: '12.5',
      supportType: '排桩 + 内支撑',
      monitorPoints: '8'
    }
  },
  {
    assetId: 703,
    assetName: '1#高支模监测',
    assetCode: 'G-001',
    locationId: 101,
    locationName: '1#楼施工区',
    typeId: 147,
    typeName: '高支模监测',
    sort: 9,
    status: '1',
    openStatus: 1,
    brand: '中建科技',
    specification: 'GZM-600',
    model: 'GZM-600',
    level: '高',
    remarks: '模板支撑体系立杆轴力、水平位移与沉降监测',
    planeCoordinatePc: '-35,-22',
    planeCoordinatePc_x: '-35',
    planeCoordinatePc_y: '-22',
    platform: 'platform2',
    platformEqCode: 'MQTT-GZM-001',
    extraParams: {
      area: '1#楼三层',
      supportHeight: '8.4',
      monitorPoints: '12'
    }
  },
  {
    assetId: 704,
    assetName: '2#高支模监测',
    assetCode: 'G-002',
    locationId: 102,
    locationName: '2#楼施工区',
    typeId: 147,
    typeName: '高支模监测',
    sort: 10,
    status: '0',
    openStatus: 0,
    brand: '中建科技',
    specification: 'GZM-600',
    model: 'GZM-600',
    level: '高',
    remarks: '2#楼四层高支模支撑体系监测，当前设备离线维护',
    planeCoordinatePc: '19,-22',
    planeCoordinatePc_x: '19',
    planeCoordinatePc_y: '-22',
    platform: 'platform2',
    platformEqCode: 'MQTT-GZM-002',
    extraParams: {
      area: '2#楼四层',
      supportHeight: '9.1',
      monitorPoints: '10'
    }
  },
  {
    assetId: 705,
    assetName: '2#深基坑监测',
    assetCode: 'P-002',
    locationId: 101,
    locationName: '1#楼施工区',
    typeId: 148,
    typeName: '深基坑监测',
    sort: 11,
    status: '1',
    openStatus: 1,
    brand: '中岩科技',
    specification: 'JK-800',
    model: 'JK-800',
    level: '高',
    remarks: '2#楼侧深基坑围护结构水平位移与支撑轴力自动化监测',
    planeCoordinatePc: '34,24',
    planeCoordinatePc_x: '34',
    planeCoordinatePc_y: '24',
    platform: 'platform2',
    platformEqCode: 'MQTT-PIT-002',
    extraParams: {
      pitDepth: '9.8',
      supportType: '地连墙 + 三道内支撑',
      monitorPoints: '8'
    }
  }
]

// ============================================================
// 任务 6-6 设备上下线记录种子数据（26 条，覆盖 3 个监测日）
// ============================================================
const offlineDevicePool = [
  ['1#塔吊', 'T-001', '塔机监测', '1'],
  ['2#塔吊', 'T-002', '塔机监测', '1'],
  ['1#施工升降机', 'H-001', '升降机监测', '1'],
  ['2#施工升降机', 'H-002', '升降机监测', '2'],
  ['1#高支模监测', 'G-001', '高支模监测', '1'],
  ['2#高支模监测', 'G-002', '高支模监测', '0'],
  ['1#深基坑监测', 'P-001', '深基坑监测', '1'],
  ['2#深基坑监测', 'P-002', '深基坑监测', '1'],
  ['扬尘噪声监测-01', 'ENV-001', '扬尘噪声监测', '1'],
  ['雾炮机-02', 'SPR-002', '喷淋降尘设备', '0']
]

function buildOfflineSeed() {
  const list = []
  const dayConfigs = [
    { year: 2026, month: 11, day: 28, count: 10, hour: 11, minute: 48, stepMin: 31, startIndex: 0 },
    { year: 2026, month: 11, day: 27, count: 8, hour: 19, minute: 26, stepMin: 43, startIndex: 10 },
    { year: 2026, month: 11, day: 26, count: 8, hour: 18, minute: 12, stepMin: 47, startIndex: 18 }
  ]
  dayConfigs.forEach((cfg) => {
    for (let k = 0; k < cfg.count; k++) {
      const index = cfg.startIndex + k
      const poolIndex = (k * 3 + cfg.day) % offlineDevicePool.length
      const [equipmentName, equipmentId, typeName, baseStatus] = offlineDevicePool[poolIndex]
      let status = baseStatus
      // 补充通信抖动导致的离线与维护记录，保证在线/离线/维护中三种状态均有数据
      if (status === '1' && (index === 3 || index === 13)) status = '0'
      if (status === '1' && (index === 20)) status = '2'
      const date = new Date(cfg.year, cfg.month, cfg.day, cfg.hour, cfg.minute, 0)
      date.setMinutes(date.getMinutes() - k * cfg.stepMin)
      list.push({
        id: index + 1,
        equipmentName,
        equipmentId,
        typeName,
        monitorTime: `${date.getFullYear()}-${seedPad(date.getMonth() + 1)}-${seedPad(date.getDate())} ${seedPad(date.getHours())}:${seedPad(date.getMinutes())}:${seedPad(date.getSeconds())}`,
        status
      })
    }
  })
  return list
}

export const seedOnOfflineRecords = buildOfflineSeed()

// ============================================================
// 任务 6-7 设备监测报警记录种子数据（18 条：监测点/塔吊/升降机各 6 条）
// ============================================================
const deviceAlarmTemplates = [
  ['1#高支模监测', '1', '立杆水平位移超过报警值', '5.62', 'mm', '5', '0'],
  ['1#塔吊', '2', '塔吊起重力矩达到报警上限', '96.8', '%', '95', '0'],
  ['1#施工升降机', '3', '升降机载重超过额定载重', '1860', 'kg', '1800', '0'],
  ['1#深基坑监测', '1', '基坑东侧围护墙水平位移超限', '5.36', 'mm', '5', '0'],
  ['2#塔吊', '2', '塔吊塔身垂直度偏差超限', '4.32', '‰', '4', '0'],
  ['2#施工升降机', '3', '升降机运行速度越过上限', '1.12', 'm/s', '1.0', '0'],
  ['2#高支模监测', '1', '模板支撑体系沉降量超过报警值', '3.42', 'mm', '3', '0'],
  ['1#塔吊', '2', '塔吊吊重接近额定载荷', '5.42', 't', '5', '0'],
  ['1#施工升降机', '3', '升降机轿厢倾斜度超过预警值', '3.12', '°', '3', '0'],
  ['2#深基坑监测', '1', '基坑支撑轴力超过预警值', '53.6', 'kN', '50', '0'],
  ['2#塔吊', '2', '塔吊回转限位触发', '358', '°', '355', '0'],
  ['2#施工升降机', '3', '升降机前门锁未闭合告警', '1', '状态', '0', '0'],
  ['1#高支模监测', '1', '立杆倾角超过预警值', '1.36', '°', '1', '0'],
  ['1#深基坑监测', '1', '基坑周边地表沉降超过预警值', '3.26', 'mm', '3', '0'],
  ['1#塔吊', '2', '塔吊作业风速超过预警值', '11.2', 'm/s', '10.8', '0'],
  ['1#施工升降机', '3', '升降机载重超过预警值', '1680', 'kg', '1600', '0'],
  ['2#高支模监测', '1', '立杆纵向倾角超过预警值', '1.62', '°', '1', '0'],
  ['2#深基坑监测', '1', '基坑地下水位下降速率偏大', '0.86', 'm/d', '0.8', '0']
]
const deviceAlarmTimes = [
  '2026-12-28 11:42:18', '2026-12-28 11:16:45', '2026-12-28 10:54:06', '2026-12-28 10:28:32',
  '2026-12-28 09:56:21', '2026-12-28 09:31:48', '2026-12-28 09:05:12', '2026-12-28 08:42:36',
  '2026-12-28 08:18:09', '2026-12-28 07:46:52',
  '2026-12-27 18:36:24', '2026-12-27 15:18:40', '2026-12-27 10:42:16', '2026-12-27 08:26:33',
  '2026-12-26 17:52:08', '2026-12-26 14:20:45', '2026-12-26 10:08:31', '2026-12-26 08:14:19'
]
const deviceAlarmHandleFlags = [false, true, false, true, false, false, true, false, true, false, true, false, true, true, false, true, true, true]
const deviceAlarmMeasures = [
  '已暂停该区域支撑体系作业，通知监测班组复测并复核立杆间距',
  '已通知塔吊司机停止起吊，落钩卸载后由机管员检查限位装置',
  '已安排升降机停梯卸载，要求持证司机核查载重显示与门锁回路',
  '已封闭基坑东侧作业面，加密围护墙位移复测频次并复核支撑轴力',
  '已停止塔吊顶升作业，组织机管员校准垂直度监测传感器',
  '已通知升降机停梯检修，复核调速器与超速保护装置'
]
const deviceAlarmConclusions = [
  '复测数据已回落至预警值以下，设备及作业面复查正常',
  '限位保护装置动作可靠，完成空载试运行后恢复作业',
  '载重传感器已重新标定，门锁联锁回路测试正常',
  '连续三次复测数据稳定，已解除局部停工并恢复巡检',
  '垂直度偏差已校正至规范允许范围，复测记录已归档',
  '超速保护测试合格，维保记录已签字确认'
]

function buildDeviceAlarmSeed() {
  return deviceAlarmTemplates.map((tpl, i) => {
    const [assetName, monitorAlertType, content, monitorData, unit, upperValue, lowerValue] = tpl
    const handled = deviceAlarmHandleFlags[i]
    return {
      id: 1001 + i,
      assetName,
      monitorAlertType,
      alarmType: monitorAlertType,
      content,
      monitorData,
      unit,
      upperValue,
      lowerValue,
      createTime: deviceAlarmTimes[i],
      handleState: handled ? '1' : '0',
      handleBy: handled ? ['安全员张工', '设备管理员李工', '项目值班员王工'][i % 3] : '',
      handleMeasures: handled ? deviceAlarmMeasures[i % deviceAlarmMeasures.length] : '',
      handleConclu: handled ? deviceAlarmConclusions[i % deviceAlarmConclusions.length] : ''
    }
  })
}

export const seedDeviceAlarms = buildDeviceAlarmSeed()

// ============================================================
// 任务 7-1 ~ 7-3 施工场地：视频监控设备与 AI 风险报警
// ============================================================
export const seedCameras = [
  { id: 1, assetId: 801, assetName: '南门出入口 AI 摄像头', assetCode: 'C-001', locationName: '滨江智慧工地', status: '1', wvpOpenUrl: 'gate-south', aiMonitorType: '1,2', isEnable: '1', brand: '海康威视', model: 'DS-2CD7A45', updatedTime: '2026-12-28 08:20:00' },
  { id: 2, assetId: 802, assetName: '1#塔吊作业面摄像头', assetCode: 'C-002', locationName: '塔吊作业区', status: '1', wvpOpenUrl: 'tower-01', aiMonitorType: '1,6', isEnable: '1', brand: '海康威视', model: 'DS-2DC4423', updatedTime: '2026-12-28 08:25:00' },
  { id: 3, assetId: 803, assetName: '2#楼材料区摄像头', assetCode: 'C-003', locationName: '材料堆场与加工区', status: '1', wvpOpenUrl: 'bld02-material', aiMonitorType: '1,2,3', isEnable: '1', brand: '大华股份', model: 'DH-SD6C82', updatedTime: '2026-12-28 08:30:00' },
  { id: 4, assetId: 804, assetName: '深基坑北侧摄像头', assetCode: 'C-004', locationName: '2#楼施工区', status: '1', wvpOpenUrl: 'pit-north', aiMonitorType: '1,5,6', isEnable: '1', brand: '大华股份', model: 'DH-IPC-HFW5', updatedTime: '2026-12-28 08:35:00' },
  { id: 5, assetId: 805, assetName: '1#楼三层施工面摄像头', assetCode: 'C-005', locationName: '1#楼施工区', status: '1', wvpOpenUrl: 'bld01-l3', aiMonitorType: '1,2,4', isEnable: '1', brand: '宇视科技', model: 'IPC-B4A', updatedTime: '2026-12-28 08:40:00' },
  { id: 6, assetId: 806, assetName: '2#楼四层高支模摄像头', assetCode: 'C-006', locationName: '2#楼施工区', status: '1', wvpOpenUrl: 'bld02-l4', aiMonitorType: '1,2,5', isEnable: '1', brand: '宇视科技', model: 'IPC-B4A', updatedTime: '2026-12-28 08:45:00' },
  { id: 7, assetId: 807, assetName: '钢筋加工棚摄像头', assetCode: 'C-007', locationName: '材料堆场与加工区', status: '1', wvpOpenUrl: 'rebar-shed', aiMonitorType: '1,3', isEnable: '1', brand: '海康威视', model: 'DS-2CD3T56', updatedTime: '2026-12-28 08:50:00' },
  { id: 8, assetId: 808, assetName: '塔吊回转区全景摄像头', assetCode: 'C-008', locationName: '塔吊作业区', status: '1', wvpOpenUrl: 'tower-pan', aiMonitorType: '1,6', isEnable: '1', brand: '海康威视', model: 'DS-2DP180', updatedTime: '2026-12-28 08:55:00' },
  { id: 9, assetId: 809, assetName: '主入口车辆冲洗摄像头', assetCode: 'C-009', locationName: '滨江智慧工地', status: '0', wvpOpenUrl: 'wash-gate', aiMonitorType: '2,3', isEnable: '0', brand: '大华股份', model: 'DH-IPC-HFW3', updatedTime: '2026-12-27 17:40:00' },
  { id: 10, assetId: 810, assetName: '生活区配电箱摄像头', assetCode: 'C-010', locationName: '滨江智慧工地', status: '1', wvpOpenUrl: 'living-power', aiMonitorType: '4,5', isEnable: '1', brand: '宇视科技', model: 'IPC-C2A', updatedTime: '2026-12-28 09:00:00' },
  { id: 11, assetId: 811, assetName: '2#楼西侧临边防护摄像头', assetCode: 'C-011', locationName: '2#楼施工区', status: '1', wvpOpenUrl: 'bld02-west', aiMonitorType: '1,2', isEnable: '1', brand: '海康威视', model: 'DS-2CD7A45', updatedTime: '2026-12-28 09:05:00' },
  { id: 12, assetId: 812, assetName: '材料堆场北门摄像头', assetCode: 'C-012', locationName: '材料堆场与加工区', status: '0', wvpOpenUrl: 'mat-north', aiMonitorType: '1,3,6', isEnable: '0', brand: '大华股份', model: 'DH-SD6C82', updatedTime: '2026-12-27 16:15:00' }
]

const aiAlertTypeMeta = {
  1: { label: '未戴安全帽', content: '作业人员进入施工区域未佩戴安全帽', box: [252, 92, 122, 252], accent: '#ef4444' },
  2: { label: '未穿安全衣', content: '作业人员未按规范穿戴反光安全衣', box: [186, 108, 124, 238], accent: '#f97316' },
  3: { label: '工作现场抽烟', content: '作业区域检测到人员吸烟行为', box: [318, 128, 108, 216], accent: '#eab308' },
  4: { label: '夜间施工', content: '非报备时段检测到夜间施工作业', box: [120, 174, 400, 120], accent: '#8b5cf6' },
  5: { label: '工作现场明烟', content: '材料堆场检测到明烟并伴随烟雾扩散', box: [104, 136, 182, 140], accent: '#f59e0b' },
  6: { label: '工作现场明火', content: '动火作业区检测到明火，存在火灾风险', box: [92, 186, 148, 112], accent: '#dc2626' }
}

function buildAiSnapshotSvg(type, cameraName) {
  const meta = aiAlertTypeMeta[type] || aiAlertTypeMeta[1]
  const [bx, by, bw, bh] = meta.box
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="640" height="360" viewBox="0 0 640 360">
    <defs>
      <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#0f172a"/><stop offset="0.62" stop-color="#1e293b"/><stop offset="1" stop-color="#334155"/>
      </linearGradient>
      <pattern id="grid" width="32" height="32" patternUnits="userSpaceOnUse">
        <path d="M32 0H0V32" fill="none" stroke="#64748b" stroke-opacity="0.18" stroke-width="1"/>
      </pattern>
    </defs>
    <rect width="640" height="360" fill="url(#sky)"/>
    <rect width="640" height="360" fill="url(#grid)"/>
    <rect x="0" y="268" width="640" height="92" fill="#0b1220" opacity="0.78"/>
    <path d="M62 268V108h176v160M88 268V132h124v136M88 176h124M88 220h124" fill="none" stroke="#94a3b8" stroke-width="4" opacity="0.7"/>
    <path d="M438 268V146h130v122M438 196h130M470 146v122M536 146v122" fill="none" stroke="#94a3b8" stroke-width="4" opacity="0.62"/>
    <path d="M296 268L330 38L364 268M310 118h42M300 190h62" fill="none" stroke="#fbbf24" stroke-width="5" opacity="0.7"/>
    <path d="M330 38L476 76" fill="none" stroke="#fbbf24" stroke-width="4" opacity="0.7"/>
    <circle cx="280" cy="172" r="15" fill="#cbd5e1" opacity="0.85"/>
    <rect x="264" y="190" width="32" height="62" rx="9" fill="#cbd5e1" opacity="0.78"/>
    <circle cx="360" cy="178" r="14" fill="#cbd5e1" opacity="0.8"/>
    <rect x="345" y="195" width="30" height="58" rx="9" fill="#cbd5e1" opacity="0.72"/>
    <rect x="${bx}" y="${by}" width="${bw}" height="${bh}" rx="8" fill="${meta.accent}" fill-opacity="0.12" stroke="${meta.accent}" stroke-width="4"/>
    <path d="M${bx} ${by + 22}V${by}h22M${bx + bw - 22} ${by}h22v22M${bx + bw} ${by + bh - 22}v22h-22M${bx + 22} ${by + bh}h-22v-22" fill="none" stroke="${meta.accent}" stroke-width="6"/>
    <rect x="${bx}" y="${Math.max(14, by - 30)}" width="${Math.min(220, bw + 76)}" height="26" rx="5" fill="${meta.accent}"/>
    <text x="${bx + 10}" y="${Math.max(32, by - 12)}" font-size="14" font-family="Microsoft YaHei, sans-serif" font-weight="700" fill="#ffffff">${meta.label}</text>
    <rect x="18" y="16" width="220" height="30" rx="6" fill="#020617" fill-opacity="0.62"/>
    <text x="30" y="36" font-size="14" font-family="Microsoft YaHei, sans-serif" fill="#e2e8f0">${cameraName}</text>
    <circle cx="612" cy="28" r="6" fill="#ef4444"/>
    <text x="552" y="33" font-size="12" font-family="Microsoft YaHei, sans-serif" fill="#fca5a5">AI 抓拍</text>
    <text x="20" y="344" font-size="12" font-family="Consolas, monospace" fill="#94a3b8">CAM-${String(type).padStart(2, '0')} · 2026-12-28 · AI ANALYSIS</text>
  </svg>`
  return `data:image/svg+xml;charset=UTF-8,${encodeURIComponent(svg)}`
}

const aiAlertHourMinutePool = [
  [9, 42, 18], [9, 15, 6], [8, 56, 44], [8, 31, 22], [8, 7, 51], [7, 44, 30],
  [11, 26, 12], [10, 58, 36], [10, 24, 8], [9, 50, 42], [15, 38, 26], [14, 52, 14],
  [14, 16, 50], [13, 40, 28], [16, 8, 16], [11, 2, 34], [17, 22, 46], [18, 6, 12],
  [19, 32, 24], [20, 18, 40], [21, 4, 18], [13, 12, 52], [15, 6, 30], [16, 48, 20]
]

function buildAiAlertSeed() {
  const list = []
  const handledFlags = [
    true, false, true, false, true, false, true, true, false, true,
    false, true, false, true, false, true, false, true, false, true,
    false, true, false, true
  ]
  const handlers = ['安全员张工', '安全员李工', '项目值班员王工', '安全主管陈工']
  const handleContents = [
    '已现场叫停作业，督促作业人员规范佩戴安全帽并完成班前教育。',
    '已要求作业人员更换反光安全衣，班组长签字确认整改完成。',
    '已制止吸烟行为并清理烟头，对当事人进行消防安全交底。',
    '已核实夜间施工未报备，责令立即停止作业并补办审批手续。',
    '已排查烟源并完成覆盖处理，现场恢复整洁后复查通过。',
    '已使用灭火器扑灭明火，切断动火点电源并排查周边可燃物。'
  ]
  const dayOffsets = [0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1, -1, -1, -1, -2, -2, -2, -2, -2, -2]
  const dayHours = [
    [11, 26, 12], [10, 58, 36], [10, 24, 8], [9, 50, 42], [9, 42, 18], [9, 15, 6],
    [8, 56, 44], [8, 31, 22], [8, 7, 51], [7, 44, 30],
    [15, 38, 26], [14, 52, 14], [14, 16, 50], [13, 40, 28], [16, 8, 16], [11, 2, 34], [17, 22, 46], [18, 6, 12],
    [19, 32, 24], [20, 18, 40], [21, 4, 18], [13, 12, 52], [15, 6, 30], [16, 48, 20]
  ]
  // 今日首屏 10 条按时间倒序覆盖 6 类报警，首条来自 C-001（南门出入口）
  const todayCameraCodes = ['C-001', 'C-002', 'C-003', 'C-004', 'C-005', 'C-006', 'C-011', 'C-008', 'C-009', 'C-010']
  for (let i = 0; i < 24; i++) {
    const camera = i < todayCameraCodes.length
      ? seedCameras.find((item) => item.assetCode === todayCameraCodes[i]) || seedCameras[0]
      : seedCameras[(i * 5 + 2) % seedCameras.length]
    const type = (i % 6) + 1
    const meta = aiAlertTypeMeta[type]
    const handled = handledFlags[i]
    const [hour, minute, second] = dayHours[i] || aiAlertHourMinutePool[i % aiAlertHourMinutePool.length]
    const dateTime = seedDateTimeOffset(dayOffsets[i], hour, minute, second)
    list.push({
      id: 5001 + i,
      code: camera.assetCode,
      assetCode: camera.assetCode,
      assetName: camera.assetName,
      locationName: camera.locationName,
      alertType: type,
      alertContent: meta.content,
      alertTime: dateTime,
      alertImg: buildAiSnapshotSvg(type, camera.assetName),
      handleState: handled ? '1' : '0',
      handleBy: handled ? handlers[i % handlers.length] : '',
      handleTime: handled ? seedDateTimeOffset(dayOffsets[i], Math.min(23, hour + 1), (minute + 18) % 60, 10) : '',
      handleContent: handled ? handleContents[type - 1] : ''
    })
  }
  return list.sort((a, b) => (a.alertTime < b.alertTime ? 1 : a.alertTime > b.alertTime ? -1 : 0))
}

export const seedAiAlerts = buildAiAlertSeed()
