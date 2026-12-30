// 引入 Express、HTTP、路径、文件、TCP 与 Socket.IO 模块
const express = require('express');
const http = require('http');
const path = require('path');
const fs = require('fs');
const net = require('net');
const socketIo = require('socket.io');
const dataGenerators = require('./data-generators');
const { createDefaultDeviceConfig } = require('./config-defaults');

// 创建 Express 应用与 HTTP 服务器
const app = express();
const server = http.createServer(app);
const io = socketIo(server, { cors: { origin: '*' } });

// TCP 目标服务器默认 localhost:8888；FRAMING=length 为任务书 4 字节大端长度头，newline 兼容换行分帧
const SERVER_HOST = process.env.TCP_SERVER_HOST || 'localhost';
const SERVER_PORT = Number(process.env.TCP_SERVER_PORT || 8888);
const TCP_FRAMING = (process.env.TCP_FRAMING || 'length').toLowerCase() === 'newline' ? 'newline' : 'length';
const PORT = Number(process.env.PORT || 3000);
const CONFIG_FILE = path.join(__dirname, 'device-config.json');

// 设备类型常量
const DEVICE_TYPES = {
    TOWER_CRANE_WORK: '塔机作业（单次发送）',
    TOWER_DATA: '塔机实时数据（周期发送）',
    ELEVATOR_WORK: '升降机作业（单次发送）',
    ELEVATOR_REAL_TIME: '升降机实时数据（周期发送）',
    HIGH_FORMWORK: '高支模（单次发送）',
    DEEP_FOUNDATION: '深基坑（单次发送）',
    ENVIRONMENT_MONITORING: '环境监测',
    SPRINKLER_DEVICE: '喷淋设备'
};

const CONFIG_KEY_BY_DEVICE = {
    1: 'towerCraneWork',
    2: 'towerCraneRealTime',
    3: 'elevatorWork',
    4: 'elevatorRealTime',
    5: 'highFormwork',
    6: 'deepFoundation',
    7: 'environment',
    8: 'sprinkler'
};

// 设备状态管理
const deviceStatus = new Map([
    [1, { type: DEVICE_TYPES.TOWER_CRANE_WORK, group: 'tower_crane', running: false }],
    [2, { type: DEVICE_TYPES.TOWER_DATA, group: 'tower_crane', running: false }],
    [3, { type: DEVICE_TYPES.ELEVATOR_WORK, group: 'elevator', running: false }],
    [4, { type: DEVICE_TYPES.ELEVATOR_REAL_TIME, group: 'elevator', running: false }],
    [5, { type: DEVICE_TYPES.HIGH_FORMWORK, group: 'high_formwork', running: false }],
    [6, { type: DEVICE_TYPES.DEEP_FOUNDATION, group: 'deep_foundation', running: false }],
    [7, { type: DEVICE_TYPES.ENVIRONMENT_MONITORING, group: 'environment', running: false }],
    [8, { type: DEVICE_TYPES.SPRINKLER_DEVICE, group: 'sprinkler', running: false }]
]);

// 配置静态文件目录与 JSON 解析
app.use(express.static(path.join(__dirname, 'public')));
app.use(express.json({ limit: '1mb' }));

// 深拷贝配置
function cloneConfig(config) {
    return JSON.parse(JSON.stringify(config));
}

// 校验单个配置对象：code/id 必填，数值区间 min<=max
function validateDeviceConfig(key, config) {
    if (!config || typeof config !== 'object' || Array.isArray(config)) {
        throw new Error(`配置项 ${key} 必须是对象`);
    }
    if (config.code === undefined || config.code === null || String(config.code).trim() === '') {
        throw new Error(`配置项 ${key} 缺少设备编码 code`);
    }
    if (config.id === undefined || config.id === null || String(config.id).trim() === '') {
        throw new Error(`配置项 ${key} 缺少设备ID id`);
    }
    for (const [param, value] of Object.entries(config)) {
        if (param === 'code' || param === 'id' || param === 'equipmentId') continue;
        if (!value || typeof value !== 'object' || Array.isArray(value)) {
            throw new Error(`配置项 ${key}.${param} 必须是 {min,max} 对象`);
        }
        const min = Number(value.min);
        const max = Number(value.max);
        if (!Number.isFinite(min) || !Number.isFinite(max)) {
            throw new Error(`配置项 ${key}.${param} 的 min/max 必须是数字`);
        }
        if (min > max) {
            throw new Error(`配置项 ${key}.${param} 的最小值不能大于最大值`);
        }
    }
}

function validateConfig(config) {
    if (!config || typeof config !== 'object') throw new Error('配置必须是对象');
    for (const [key, value] of Object.entries(config)) {
        validateDeviceConfig(key, value);
    }
}

// 将已有配置与补丁配置合并（支持单设备、多设备及参数级选择性更新）
function applyConfigPatch(baseConfig, patch) {
    if (!patch || typeof patch !== 'object' || Array.isArray(patch)) {
        throw new Error('配置内容必须是对象');
    }
    const result = cloneConfig(baseConfig);
    const updatedKeys = Object.keys(patch);
    if (updatedKeys.length === 0) {
        throw new Error('没有可更新的配置项');
    }
    for (const key of updatedKeys) {
        if (!result[key]) {
            throw new Error(`未知配置项: ${key}`);
        }
        const patchItem = patch[key];
        if (!patchItem || typeof patchItem !== 'object' || Array.isArray(patchItem)) {
            throw new Error(`配置项 ${key} 必须是对象`);
        }
        const target = result[key];
        for (const [field, fieldValue] of Object.entries(patchItem)) {
            if (field === 'code' || field === 'id') {
                target[field] = fieldValue;
            } else if (target[field] && typeof target[field] === 'object' && !Array.isArray(target[field])
                && fieldValue && typeof fieldValue === 'object' && !Array.isArray(fieldValue)
                && (Object.prototype.hasOwnProperty.call(fieldValue, 'min') || Object.prototype.hasOwnProperty.call(fieldValue, 'max'))) {
                const nextRange = { min: target[field].min, max: target[field].max };
                if (Object.prototype.hasOwnProperty.call(fieldValue, 'min')) nextRange.min = fieldValue.min;
                if (Object.prototype.hasOwnProperty.call(fieldValue, 'max')) nextRange.max = fieldValue.max;
                target[field] = nextRange;
            } else {
                throw new Error(`配置项 ${key} 不存在参数 ${field}`);
            }
        }
    }
    validateConfig(result);
    return { config: result, updatedKeys };
}

// 读取设备配置：文件不存在或损坏时回退默认配置，并与默认值合并补齐缺失字段
function readDeviceConfig() {
    const defaults = createDefaultDeviceConfig();
    try {
        if (fs.existsSync(CONFIG_FILE)) {
            const data = fs.readFileSync(CONFIG_FILE, 'utf8');
            const parsed = JSON.parse(data);
            if (parsed && typeof parsed === 'object') {
                const merged = cloneConfig(defaults);
                for (const key of Object.keys(defaults)) {
                    if (parsed[key] && typeof parsed[key] === 'object') {
                        merged[key] = { ...merged[key], ...parsed[key] };
                    }
                }
                return merged;
            }
        }
    } catch (error) {
        console.error('读取设备配置失败:', error.message);
    }
    return defaults;
}

// 保存设备配置（先写临时文件再重命名，避免写入中断导致配置损坏）
function saveDeviceConfig(config) {
    try {
        validateConfig(config);
        const tempFile = `${CONFIG_FILE}.tmp`;
        fs.writeFileSync(tempFile, JSON.stringify(config, null, 2), 'utf8');
        fs.renameSync(tempFile, CONFIG_FILE);
        console.log('设备配置已保存');
        return true;
    } catch (error) {
        console.error('保存设备配置失败:', error.message);
        return false;
    }
}

function ensureConfigFile() {
    if (!fs.existsSync(CONFIG_FILE)) {
        saveDeviceConfig(createDefaultDeviceConfig());
    }
}

// 获取数据生成器：每次生成时读取最新配置，配置修改后即时生效
function getDataGenerator(deviceId) {
    const configKey = CONFIG_KEY_BY_DEVICE[deviceId];
    if (!configKey) {
        return () => ({ error: '未知设备' });
    }
    const generatorMap = {
        1: dataGenerators.generateTowerCraneWorkData,
        2: dataGenerators.generateTowerCraneRealTimeData,
        3: dataGenerators.generateElevatorWorkData,
        4: dataGenerators.generateElevatorData,
        5: dataGenerators.generateHighFormworkData,
        6: dataGenerators.generateDeepFoundationPitData,
        7: dataGenerators.generateEnvironmentMonitoringData,
        8: dataGenerators.generateSprinklerData
    };
    return () => {
        const config = readDeviceConfig();
        return generatorMap[deviceId](config[configKey]);
    };
}

// 配置接口：GET /api/config（可 ?keys=a,b 或 ?key=a 查询单/多个），GET /api/config/:key
app.get('/api/config', (req, res) => {
    const config = readDeviceConfig();
    const keysParam = req.query.keys || req.query.key;
    if (keysParam) {
        const keys = String(keysParam).split(',').map(k => k.trim()).filter(Boolean);
        const result = {};
        for (const key of keys) {
            if (!Object.prototype.hasOwnProperty.call(config, key)) {
                return res.status(404).json({ success: false, message: `配置项不存在: ${key}` });
            }
            result[key] = config[key];
        }
        return res.json(result);
    }
    res.json(config);
});

app.get('/api/config/:key', (req, res) => {
    const config = readDeviceConfig();
    const key = req.params.key;
    if (!Object.prototype.hasOwnProperty.call(config, key)) {
        return res.status(404).json({ success: false, message: `配置项不存在: ${key}` });
    }
    res.json(config[key]);
});

function updateConfigHandler(req, res) {
    try {
        let patch = req.body;
        // 兼容 { key: 'towerCraneWork', config: {...} } 或 { config: { ... } } 写法
        if (patch && typeof patch === 'object' && patch.key && patch.config) {
            patch = { [patch.key]: patch.config };
        } else if (patch && typeof patch === 'object' && patch.config && Object.keys(patch).length === 1) {
            patch = patch.config;
        }
        const current = readDeviceConfig();
        const { config, updatedKeys } = applyConfigPatch(current, patch);
        if (!saveDeviceConfig(config)) {
            return res.status(500).json({ success: false, message: '保存配置失败' });
        }
        res.json({ success: true, config, updated: updatedKeys });
    } catch (error) {
        res.status(400).json({ success: false, message: error.message });
    }
}

// 更新设备配置：支持整体或选择性更新
app.post('/api/config', updateConfigHandler);
app.put('/api/config', updateConfigHandler);

function generateDataHandler(req, res) {
    const raw = req.params.deviceId;
    const deviceId = /^\d+$/.test(raw) ? Number(raw) : NaN;
    if (!CONFIG_KEY_BY_DEVICE[deviceId]) {
        return res.status(404).json({ error: '未知设备', message: '设备编号仅支持 1~8' });
    }
    const generator = getDataGenerator(deviceId);
    res.json(generator());
}

// 数据生成接口：/api/data/1 ~ /api/data/8
app.get('/api/data/:deviceId', generateDataHandler);

// 健康检查
app.get('/api/health', (req, res) => {
    res.json({
        status: 'ok',
        port: PORT,
        tcpTarget: `${SERVER_HOST}:${SERVER_PORT}`,
        framing: TCP_FRAMING
    });
});

// 连接分组管理：每个分组对应一条 TCP 连接及组内设备的周期定时器
class ConnectionGroup {
    constructor(groupName) {
        this.groupName = groupName;
        this.socket = null;
        this.isConnected = false;
        this.intervalIds = new Map();
        this.receiveBuffer = Buffer.alloc(0);
        this.connectingPromise = null;
    }

    // 发起 TCP 连接；已连接时直接返回 true
    connect(host, port, callback) {
        if (this.isConnected && this.socket) {
            if (callback) callback(true);
            return Promise.resolve(true);
        }
        if (this.connectingPromise) {
            return this.connectingPromise;
        }
        const safeCallback = (ok) => {
            if (typeof callback === 'function') {
                try { callback(ok); } catch (error) { console.error('连接回调异常:', error.message); }
            }
        };
        this.connectingPromise = new Promise((resolve, reject) => {
            let settled = false;
            const finish = (ok, err) => {
                if (settled) return;
                settled = true;
                this.connectingPromise = null;
                safeCallback(ok);
                if (ok) resolve(true); else reject(err || new Error('连接服务器失败'));
            };
            let client;
            try {
                client = new net.Socket();
                client.setNoDelay(true);
                client.connect(port, host, () => {
                    if (this.socket && this.socket !== client) {
                        client.destroy();
                        finish(false, new Error('连接已被新连接替换'));
                        return;
                    }
                    this.socket = client;
                    this.isConnected = true;
                    this.receiveBuffer = Buffer.alloc(0);
                    console.log(`连接成功 (组: ${this.groupName}) -> ${host}:${port}`);
                    finish(true);
                });
                client.on('data', (data) => {
                    this.handleIncomingData(data);
                });
                client.on('error', (err) => {
                    console.error(`连接错误 (组: ${this.groupName}):`, err.message);
                    if (!settled) {
                        finish(false, err);
                    }
                });
                client.on('close', () => {
                    const wasCurrent = this.socket === client;
                    if (wasCurrent) {
                        this.socket = null;
                        this.isConnected = false;
                    }
                    if (wasCurrent) {
                        console.log(`连接关闭 (组: ${this.groupName})`);
                        this.receiveBuffer = Buffer.alloc(0);
                        this.clearIntervals();
                        this.syncGroupStopped();
                        io.emit('connection_status', { group: this.groupName, connected: false });
                    }
                    if (!settled) {
                        finish(false, new Error('连接已关闭'));
                    }
                });
            } catch (error) {
                console.error(`连接异常 (组: ${this.groupName}):`, error.message);
                finish(false, error);
            }
        });
        return this.connectingPromise;
    }

    // 兼容旧调用：连接组内所有设备状态置为停止并通知前端
    syncGroupStopped() {
        const stoppedDevices = [];
        deviceStatus.forEach((status, deviceId) => {
            if (status.group === this.groupName && status.running) {
                status.running = false;
                stoppedDevices.push(deviceId);
            }
        });
        stoppedDevices.forEach(deviceId => {
            io.emit('device_status_changed', { deviceId, running: false });
        });
    }

    handleIncomingData(data) {
        if (TCP_FRAMING === 'newline') {
            const text = data.toString('utf8');
            text.split(/\r?\n/).map(line => line.trim()).filter(Boolean)
                .forEach(line => this.emitServerResponse(line));
            return;
        }
        // 长度分帧优先：4 字节大端长度 + JSON；若不是合法长度头则按原始文本展示
        let buffer = Buffer.concat([this.receiveBuffer, data]);
        while (buffer.length > 0) {
            if (buffer.length >= 4) {
                const frameLength = buffer.readInt32BE(0);
                if (frameLength >= 0 && frameLength <= 1024 * 1024) {
                    if (buffer.length < 4 + frameLength) {
                        this.receiveBuffer = buffer;
                        return;
                    }
                    const payload = buffer.subarray(4, 4 + frameLength).toString('utf8');
                    buffer = buffer.subarray(4 + frameLength);
                    if (payload) this.emitServerResponse(payload);
                    continue;
                }
            }
            const text = buffer.toString('utf8').trim();
            if (text) this.emitServerResponse(text);
            buffer = Buffer.alloc(0);
        }
        this.receiveBuffer = buffer;
    }

    emitServerResponse(message) {
        console.log(`收到服务器响应 (组: ${this.groupName}): ${message}`);
        io.emit('server_response', { group: this.groupName, message });
    }

    // 发送数据：默认 4 字节长度头 + UTF-8 JSON；newline 模式追加换行
    sendData(data) {
        if (!this.isConnected || !this.socket) {
            console.error(`连接未建立，无法发送数据 (组: ${this.groupName})`);
            return false;
        }
        try {
            const jsonString = typeof data === 'string' ? data : JSON.stringify(data);
            const dataBytes = Buffer.from(jsonString, 'utf8');
            let buffer;
            if (TCP_FRAMING === 'newline') {
                buffer = Buffer.from(`${jsonString}\n`, 'utf8');
            } else {
                const lengthBuffer = Buffer.alloc(4);
                lengthBuffer.writeInt32BE(dataBytes.length, 0);
                buffer = Buffer.concat([lengthBuffer, dataBytes]);
            }
            this.socket.write(buffer, (err) => {
                if (err) console.error(`发送数据失败 (组: ${this.groupName}):`, err.message);
            });
            console.log(`发送数据 (组: ${this.groupName}): ${jsonString}`);
            return true;
        } catch (error) {
            console.error(`发送数据失败 (组: ${this.groupName}):`, error.message);
            return false;
        }
    }

    // 塔吊/升降机实时数据周期发送
    startPeriodicSending(deviceId, dataGenerator, interval = 3000) {
        if (this.intervalIds.has(deviceId)) {
            console.warn(`设备 ${deviceId} 已在周期发送中`);
            return true;
        }
        const tick = () => {
            try {
                const data = dataGenerator();
                if (!this.sendData(data)) {
                    this.stopPeriodicSending(deviceId);
                    const status = deviceStatus.get(deviceId);
                    if (status && status.running) {
                        status.running = false;
                        io.emit('device_status_changed', { deviceId, running: false });
                    }
                    return;
                }
                io.emit('data_sent', {
                    deviceId,
                    data,
                    timestamp: new Date().toISOString()
                });
            } catch (error) {
                console.error(`周期发送数据失败 (设备: ${deviceId}):`, error.message);
                this.stopPeriodicSending(deviceId);
                const status = deviceStatus.get(deviceId);
                if (status && status.running) {
                    status.running = false;
                    io.emit('device_status_changed', { deviceId, running: false });
                }
            }
        };
        // 启动时立即发送一次，便于操作界面立刻看到数据
        tick();
        if (!this.isConnected || !this.socket) {
            return false;
        }
        const intervalId = setInterval(tick, interval);
        this.intervalIds.set(deviceId, intervalId);
        console.log(`开始周期发送数据 (设备: ${deviceId}, 组: ${this.groupName}, 间隔: ${interval}ms)`);
        return true;
    }

    stopPeriodicSending(deviceId) {
        if (this.intervalIds.has(deviceId)) {
            clearInterval(this.intervalIds.get(deviceId));
            this.intervalIds.delete(deviceId);
            console.log(`停止周期发送数据 (设备: ${deviceId}, 组: ${this.groupName})`);
        }
    }

    clearIntervals() {
        this.intervalIds.forEach(intervalId => clearInterval(intervalId));
        this.intervalIds.clear();
    }

    disconnect() {
        this.clearIntervals();
        const socket = this.socket;
        this.socket = null;
        this.isConnected = false;
        this.receiveBuffer = Buffer.alloc(0);
        if (socket) {
            socket.destroy();
        }
    }
}

// 全局连接组管理
const connectionGroups = new Map();
function initializeConnectionGroups() {
    const groups = ['tower_crane', 'elevator', 'high_formwork', 'deep_foundation', 'environment', 'sprinkler'];
    groups.forEach(group => {
        connectionGroups.set(group, new ConnectionGroup(group));
    });
}
initializeConnectionGroups();

function currentConnectionStatus() {
    const status = {};
    connectionGroups.forEach((group, groupName) => {
        status[groupName] = group.isConnected;
    });
    return status;
}

// Socket.IO 连接处理
io.on('connection', (socket) => {
    console.log('客户端连接');

    // 延迟发送初始状态，避免客户端尚未完成事件监听导致丢失
    const initialTimer = setTimeout(() => {
        if (!socket.connected) return;
        socket.emit('initial_status', {
            connectionStatus: currentConnectionStatus(),
            deviceStatus: Object.fromEntries(deviceStatus)
        });
    }, 1000);

    // 切换设备状态
    socket.on('toggle_device', async (data) => {
        const deviceId = Number(data && data.deviceId);
        const status = Number.isInteger(deviceId) ? deviceStatus.get(deviceId) : undefined;
        if (!status) {
            socket.emit('error', { message: `设备 ${data && data.deviceId} 不存在` });
            return;
        }
        const group = connectionGroups.get(status.group);
        if (!group) {
            socket.emit('error', { message: `设备 ${deviceId} 所属连接组不存在` });
            return;
        }
        try {
            if (deviceId === 8) {
                // 喷淋设备：连接组连接成功即发送一次状态数据，再次点击断开
                if (!group.isConnected) {
                    await group.connect(SERVER_HOST, SERVER_PORT);
                    const generator = getDataGenerator(deviceId);
                    const payload = generator();
                    const sent = group.sendData(payload);
                    if (!sent) {
                        group.disconnect();
                        socket.emit('error', { message: '喷淋设备数据发送失败' });
                        return;
                    }
                    status.running = true;
                    io.emit('connection_status', { group: status.group, connected: true });
                    io.emit('device_status_changed', { deviceId, running: true });
                    io.emit('data_sent', { deviceId, data: payload, timestamp: new Date().toISOString() });
                } else {
                    group.disconnect();
                    status.running = false;
                    io.emit('device_status_changed', { deviceId, running: false });
                    io.emit('connection_status', { group: status.group, connected: false });
                }
                return;
            }

            if (!status.running) {
                // 启动设备
                if (!group.isConnected) {
                    try {
                        await group.connect(SERVER_HOST, SERVER_PORT);
                    } catch (err) {
                        socket.emit('error', { message: `连接服务器失败: ${err.message}` });
                        return;
                    }
                    io.emit('connection_status', { group: status.group, connected: true });
                }
                if (deviceId === 2 || deviceId === 4) {
                    status.running = true;
                    const generator = getDataGenerator(deviceId);
                    const started = group.startPeriodicSending(deviceId, generator);
                    if (!started) {
                        status.running = false;
                        io.emit('error', { message: `设备 ${deviceId} 周期发送启动失败` });
                        return;
                    }
                    io.emit('device_status_changed', { deviceId, running: true });
                } else {
                    const generator = getDataGenerator(deviceId);
                    const payload = generator();
                    if (!group.sendData(payload)) {
                        socket.emit('error', { message: `设备 ${deviceId} 数据发送失败` });
                        return;
                    }
                    status.running = true;
                    io.emit('device_status_changed', { deviceId, running: true });
                    io.emit('data_sent', { deviceId, data: payload, timestamp: new Date().toISOString() });
                }
            } else {
                // 停止设备（周期发送设备停止定时器但保留 TCP 连接；单次发送设备再次发送）
                if (deviceId === 2 || deviceId === 4) {
                    group.stopPeriodicSending(deviceId);
                    status.running = false;
                    io.emit('device_status_changed', { deviceId, running: false });
                } else {
                    const generator = getDataGenerator(deviceId);
                    const payload = generator();
                    if (!group.sendData(payload)) {
                        socket.emit('error', { message: `设备 ${deviceId} 数据发送失败` });
                        return;
                    }
                    io.emit('data_sent', { deviceId, data: payload, timestamp: new Date().toISOString() });
                }
            }
        } catch (error) {
            socket.emit('error', { message: error.message });
        }
    });

    // 断开连接组
    socket.on('disconnect_group', (data) => {
        const groupName = data && data.group;
        const group = connectionGroups.get(groupName);
        if (!group) {
            socket.emit('error', { message: `连接组 ${groupName} 不存在` });
            return;
        }
        group.disconnect();
        const changedDevices = [];
        deviceStatus.forEach((status, deviceId) => {
            if (status.group === groupName && status.running) {
                status.running = false;
                changedDevices.push(deviceId);
            }
        });
        changedDevices.forEach(deviceId => {
            io.emit('device_status_changed', { deviceId, running: false });
        });
        io.emit('connection_status', { group: groupName, connected: false });
    });

    socket.on('disconnect', () => {
        clearTimeout(initialTimer);
        console.log('客户端断开连接');
    });
});

// 创建主页
app.get('/', (req, res) => {
    res.sendFile(path.join(__dirname, 'public', 'index.html'));
});

// JSON 解析错误等统一处理
app.use((err, req, res, next) => {
    if (err && err.type === 'entity.parse.failed') {
        return res.status(400).json({ success: false, message: '请求体 JSON 格式错误' });
    }
    console.error('请求处理异常:', err && err.message);
    res.status(500).json({ success: false, message: '服务器内部错误' });
});

// 启动服务器
function start() {
    ensureConfigFile();
    return server.listen(PORT, () => {
        console.log(`TCP模拟器服务器运行在 http://localhost:${PORT}`);
        console.log(`TCP目标服务器: ${SERVER_HOST}:${SERVER_PORT}，分帧方式: ${TCP_FRAMING}`);
    });
}

if (require.main === module) {
    start();
}

module.exports = {
    app,
    server,
    io,
    start,
    readDeviceConfig,
    saveDeviceConfig,
    applyConfigPatch,
    getDataGenerator,
    connectionGroups,
    deviceStatus,
    ConnectionGroup,
    CONFIG_FILE
};