// 监测点类型与监测参数联动数据（父级：监测点类型；children：监测点子类型 / 监测参数）
export const monitorTypeLinkageData = [
  {
    value: 1,
    label: '测试监测',
    children: [{ value: 2, label: '测试子类型', code: 'cszlx' }]
  },
  {
    value: 10,
    label: '环境监测',
    children: [
      { value: 1001, label: 'PM2.5', code: 'pm25' },
      { value: 1002, label: 'PM10', code: 'pm10' },
      { value: 1003, label: '噪音', code: 'noise' },
      { value: 1004, label: '温度', code: 'temp' },
      { value: 1005, label: '湿度', code: 'humi' },
      { value: 1006, label: '风向', code: 'windDir' },
      { value: 1007, label: '风速', code: 'windSpeed' },
      { value: 1008, label: 'TSP', code: 'tsp' },
      { value: 1009, label: '气压', code: 'airPres' }
    ]
  },
  {
    value: 11,
    label: '高支模监测',
    children: [
      { value: 1101, label: '压力', code: 'pressure' },
      { value: 1102, label: '设备电量', code: 'batteryLevel' },
      { value: 1103, label: '沉降', code: 'settlement' },
      { value: 1104, label: 'x 倾角', code: 'xAngle' },
      { value: 1105, label: 'y 倾角', code: 'yAngle' },
      { value: 1106, label: '传感器状态', code: 'sensorStatus' }
    ]
  },
  {
    value: 12,
    label: '深基坑监测',
    children: [
      { value: 1201, label: '土方压力', code: 'earthPressure' },
      { value: 1202, label: '土方应变力', code: 'strain' },
      { value: 1203, label: '沉降', code: 'settlement' },
      { value: 1204, label: 'x 倾角', code: 'xAngle' },
      { value: 1205, label: 'y 倾角', code: 'yAngle' },
      { value: 1206, label: '位移', code: 'horizontalDisplacement' },
      { value: 1207, label: '地下水位', code: 'waterLevel' },
      { value: 1208, label: '传感器状态', code: 'sensorStatus' }
    ]
  },
  {
    value: 13,
    label: '塔吊检测',
    children: [
      { value: 1301, label: '吊重', code: 'weight' },
      { value: 1302, label: '幅度', code: 'amplitude' },
      { value: 1303, label: '倾角', code: 'obliguity' },
      { value: 1304, label: '风速', code: 'windSpeed' },
      { value: 1305, label: '力矩', code: 'moment' },
      { value: 1306, label: '高度', code: 'height' },
      { value: 1307, label: '转角', code: 'rotation_angle' }
    ]
  },
  {
    value: 14,
    label: '升降机检测',
    children: [
      { value: 1401, label: '前门锁', code: 'beforeLock' },
      { value: 1402, label: '后门锁', code: 'afterLock' },
      { value: 1403, label: 'x 倾角', code: 'xAngle' },
      { value: 1404, label: 'y 倾角', code: 'yAngle' },
      { value: 1405, label: '高度', code: 'height' },
      { value: 1406, label: '速度', code: 'speed' },
      { value: 1407, label: '吊重', code: 'weight' },
      { value: 1408, label: '人数', code: 'numberOfPeople' },
      { value: 1409, label: '风速', code: 'wind' }
    ]
  }
]

export function getMonitorTypeLabel(value) {
  if (value === null || value === undefined || value === '') return ''
  const num = Number(value)
  const parent = monitorTypeLinkageData.find(
    (item) => item.value === num || (item.children || []).some((child) => child.value === num)
  )
  return parent ? parent.label : String(value)
}

export function getMonitorSubTypeLabel(value) {
  if (value === null || value === undefined || value === '') return ''
  const num = Number(value)
  for (const parent of monitorTypeLinkageData) {
    const found = (parent.children || []).find((child) => child.value === num)
    if (found) return found.label
  }
  return ''
}