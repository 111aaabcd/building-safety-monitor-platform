// 数据生成器 - 根据配置在 [min, max] 区间内生成模拟数据

// 通用随机数生成器，保留 fixed 位小数
function getRandomInRange(min, max, fixed = 2) {
    const lower = Number(min);
    const upper = Number(max);
    const lo = Number.isFinite(lower) ? lower : 0;
    const hi = Number.isFinite(upper) ? upper : lo;
    const [a, b] = lo <= hi ? [lo, hi] : [hi, lo];
    return Number((Math.random() * (b - a) + a).toFixed(fixed));
}

function pad2(n) {
    return String(n).padStart(2, '0');
}

// 格式化为 yyyy-MM-dd HH:mm:ss（本地时间）
function formatDateTime(date = new Date()) {
    return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())} `
        + `${pad2(date.getHours())}:${pad2(date.getMinutes())}:${pad2(date.getSeconds())}`;
}

function getCurrentTime() {
    return formatDateTime(new Date());
}

// 作业结束时间：开始时间后 5~15 分钟
function getWorkTimeRange() {
    const start = new Date();
    const offsetMinutes = 5 + Math.floor(Math.random() * 11);
    const end = new Date(start.getTime() + offsetMinutes * 60 * 1000);
    return { startTime: formatDateTime(start), endTime: formatDateTime(end) };
}

function range(config, key, fallbackKey) {
    if (config && config[key] && typeof config[key] === 'object') return config[key];
    if (fallbackKey && config && config[fallbackKey] && typeof config[fallbackKey] === 'object') return config[fallbackKey];
    return { min: 0, max: 0 };
}

function value(config, key, fixed = 2) {
    const r = range(config, key);
    return getRandomInRange(r.min, r.max, fixed);
}

// 1. 塔吊作业数据
function generateTowerCraneWorkData(config = {}) {
    const { startTime, endTime } = getWorkTimeRange();
    return {
        code: config.code,
        id: config.id,
        properties: {
            liftingPointHeight: value(config, 'liftingPointHeight'),
            liftingPointHeightUnload: getRandomInRange(
                range(config, 'liftingPointHeightUnload', 'maxHeight').min,
                range(config, 'liftingPointHeightUnload', 'maxHeight').max),
            liftingPointRadius: value(config, 'liftingPointRadius'),
            liftingPointRadiusUnload: getRandomInRange(
                range(config, 'liftingPointRadiusUnload', 'maxRadius').min,
                range(config, 'liftingPointRadiusUnload', 'maxRadius').max),
            startAngle: value(config, 'startAngle'),
            endAngle: value(config, 'endAngle'),
            maxPercent: value(config, 'maxPercent'),
            maxWindSpeed: value(config, 'maxWindSpeed'),
            weight: value(config, 'weight'),
            minRadius: value(config, 'minRadius'),
            maxRadius: value(config, 'maxRadius'),
            minHeight: value(config, 'minHeight'),
            maxHeight: value(config, 'maxHeight'),
            startTime,
            endTime
        }
    };
}

// 2. 塔吊实时数据
function generateTowerCraneRealTimeData(config = {}) {
    return {
        code: config.code,
        id: config.id,
        properties: {
            monitorTime: getCurrentTime(),
            rotation: value(config, 'rotation'),
            heightAlarm: '0',
            weight: value(config, 'weight'),
            momentAlarm: '0',
            windSpeedAlarm: '0',
            equipmentId: config.equipmentId !== undefined ? config.equipmentId : 1001,
            noAlarm: '0',
            weightAlarm: Math.random() > 0.8 ? '2' : '0',
            moment: value(config, 'moment', 3),
            amplitude: value(config, 'amplitude'),
            windSpeed: value(config, 'windSpeed'),
            obliquity: value(config, 'obliquity'),
            height: value(config, 'height')
        }
    };
}

// 3. 升降机作业数据
function generateElevatorWorkData(config = {}) {
    const { startTime, endTime } = getWorkTimeRange();
    return {
        code: config.code,
        id: config.id,
        properties: {
            angleY: value(config, 'angleY'),
            endFloor: Math.floor(value(config, 'endFloor', 0)),
            weight: value(config, 'weight'),
            speed: value(config, 'speed'),
            startHeight: value(config, 'startHeight'),
            endHeight: value(config, 'endHeight'),
            createTime: getCurrentTime(),
            angle: value(config, 'angle'),
            startTime,
            endTime,
            startFloor: Math.floor(value(config, 'startFloor', 0)),
            numberOfPeople: Math.floor(value(config, 'numberOfPeople', 0)),
            remarks: 'Normal operation',
            wind: value(config, 'wind'),
            height: value(config, 'height'),
            direction: Math.random() > 0.5 ? 'up' : 'down'
        }
    };
}

// 4. 升降机实时数据
function generateElevatorData(config = {}) {
    return {
        code: config.code,
        id: config.id,
        properties: {
            monitorTime: getCurrentTime(),
            weightPercent: value(config, 'weightPercent'),
            weight: value(config, 'weight'),
            liftingDirection: '2',
            beforeLock: '0',
            speed: value(config, 'speed'),
            startHeight: value(config, 'startHeight'),
            endHeight: value(config, 'endHeight'),
            avgSpeed: value(config, 'avgSpeed'),
            xAngle: value(config, 'xAngle'),
            afterLock: '0',
            yAngle: value(config, 'yAngle'),
            warningState: '0',
            numberOfPeople: Math.floor(value(config, 'numberOfPeople', 0)),
            height: Math.floor(value(config, 'height', 0)),
            wind: value(config, 'wind')
        }
    };
}

// 5. 高支模实时数据
function generateHighFormworkData(config = {}) {
    return {
        code: config.code,
        id: config.id,
        properties: {
            monitorTime: getCurrentTime(),
            tiltStatus: 1,
            sensorStatus: 1,
            batteryStatus: 1,
            xAngle: value(config, 'xAngle'),
            pressure: value(config, 'pressure'),
            yAngle: value(config, 'yAngle'),
            batteryLevel: Math.floor(value(config, 'batteryLevel', 0)),
            settlement: value(config, 'settlement')
        }
    };
}

// 6. 深基坑实时数据
function generateDeepFoundationPitData(config = {}) {
    return {
        code: config.code,
        id: config.id,
        properties: {
            strain: value(config, 'strain'),
            monitorTime: getCurrentTime(),
            sensorStatus: 1,
            strainStatus: 1,
            settlementRate: value(config, 'settlementRate'),
            earthPressureStatus: 1,
            waterLevelStatus: 1,
            settlement: value(config, 'settlement'),
            horizontalDisplacement: value(config, 'horizontalDisplacement'),
            displacementStatus: 1,
            xAngle: value(config, 'xAngle'),
            earthPressure: value(config, 'earthPressure'),
            yAngle: value(config, 'yAngle'),
            waterLevel: value(config, 'waterLevel')
        }
    };
}

// 7. 环境监测数据
function generateEnvironmentMonitoringData(config = {}) {
    const directions = ['北风', '东北风', '东风', '东南风', '南风', '西南风', '西风', '西北风'];
    const windDir = Math.floor(Math.random() * 360);
    // 以 0° 为北，顺时针每 45° 一个方位
    const windDirDesc = directions[Math.round(windDir / 45) % 8];
    return {
        code: config.code,
        id: config.id,
        properties: {
            monitorTime: getCurrentTime(),
            temp: value(config, 'temp'),
            sensorStatus: 1,
            humiStatus: 0,
            pm10: value(config, 'pm10'),
            windDir,
            pm25Status: 1,
            airPres: value(config, 'airPres', 3),
            tsp: value(config, 'tsp'),
            airPresStatus: 1,
            noiseStatus: 1,
            windDirDesc,
            pm10Status: 1,
            pm25: value(config, 'pm25'),
            tempStatus: 2,
            tspStatus: 0,
            windSpeedStatus: 1,
            noise: value(config, 'noise'),
            humi: value(config, 'humi'),
            windSpeed: value(config, 'windSpeed')
        }
    };
}

// 8. 喷淋设备状态数据
function generateSprinklerData(config = {}) {
    return {
        code: config.code,
        id: config.id,
        properties: {
            status: Math.floor(getRandomInRange(
                range(config, 'status').min,
                range(config, 'status').max,
                0
            )).toString()
        }
    };
}

module.exports = {
    getRandomInRange,
    getCurrentTime,
    formatDateTime,
    generateTowerCraneWorkData,
    generateTowerCraneRealTimeData,
    generateElevatorWorkData,
    generateElevatorData,
    generateHighFormworkData,
    generateDeepFoundationPitData,
    generateEnvironmentMonitoringData,
    generateSprinklerData
};