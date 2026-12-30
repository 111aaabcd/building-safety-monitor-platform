// 任务 2-1 ~ 2-4 自动化联调：HTTP 接口 + Mock TCP 服务 + Socket.IO 事件
const path = require('path');
const fs = require('fs');
const net = require('net');
const { spawn } = require('child_process');
const ioClient = require('socket.io-client');

const ROOT = path.join(__dirname, '..');
const APP_PORT = Number(process.env.VERIFY_APP_PORT || 13000);
const MOCK_TCP_PORT = Number(process.env.VERIFY_TCP_PORT || 18888);
const CONFIG_FILE = path.join(ROOT, 'device-config.json');
const BASE = `http://127.0.0.1:${APP_PORT}`;

const results = [];
function check(name, condition, detail) {
    results.push({ name, ok: !!condition });
    const info = detail === undefined ? '' : ` | ${typeof detail === 'string' ? detail : JSON.stringify(detail)}`;
    console.log(`${condition ? 'PASS' : 'FAIL'} ${name}${info}`);
}
function sleep(ms) { return new Promise(resolve => setTimeout(resolve, ms)); }
async function waitUntil(fn, timeout = 6000, label = '条件') {
    const start = Date.now();
    while (Date.now() - start < timeout) {
        if (fn()) return true;
        await sleep(50);
    }
    return false;
}

// 解析本地时间字符串 yyyy-MM-dd HH:mm:ss
function parseLocalTime(str) {
    if (typeof str !== 'string' || !/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(str)) return NaN;
    const [datePart, timePart] = str.split(' ');
    const [y, m, d] = datePart.split('-').map(Number);
    const [hh, mm, ss] = timePart.split(':').map(Number);
    return new Date(y, m - 1, d, hh, mm, ss).getTime();
}

function inRange(v, min, max, epsilon = 1e-6) {
    return typeof v === 'number' && v >= min - epsilon && v <= max + epsilon;
}

// ---------------- Mock TCP 服务（4 字节大端长度头 + JSON） ----------------
let mockServer;
const mockState = {
    connections: [],
    frames: [],
    closedCount: 0
};

function startMockTcpServer(port) {
    return new Promise((resolve, reject) => {
        mockServer = net.createServer((socket) => {
            const conn = { id: mockState.connections.length + 1, socket, closed: false, buffer: Buffer.alloc(0) };
            mockState.connections.push(conn);
            socket.on('data', (chunk) => {
                conn.buffer = Buffer.concat([conn.buffer, chunk]);
                while (conn.buffer.length >= 4) {
                    const len = conn.buffer.readInt32BE(0);
                    if (len < 0 || len > 1024 * 1024) {
                        conn.buffer = Buffer.alloc(0);
                        break;
                    }
                    if (conn.buffer.length < 4 + len) break;
                    const text = conn.buffer.subarray(4, 4 + len).toString('utf8');
                    conn.buffer = conn.buffer.subarray(4 + len);
                    let parsed = null;
                    try { parsed = JSON.parse(text); } catch (e) { parsed = { raw: text }; }
                    mockState.frames.push({ connId: conn.id, data: parsed, at: Date.now() });
                    // 回发 4 字节长度头 + JSON ACK，验证客户端入站帧解析
                    const ack = Buffer.from(JSON.stringify({ type: 'ack', message: '数据已接收' }), 'utf8');
                    const header = Buffer.alloc(4);
                    header.writeInt32BE(ack.length, 0);
                    if (!socket.destroyed) socket.write(Buffer.concat([header, ack]));
                }
            });
            socket.on('close', () => {
                if (!conn.closed) {
                    conn.closed = true;
                    mockState.closedCount += 1;
                }
            });
            socket.on('error', () => {});
        });
        mockServer.once('error', reject);
        mockServer.listen(port, '127.0.0.1', resolve);
    });
}

// ---------------- 启动被测应用 ----------------
let appProcess;
let appLog = '';
async function startApp() {
    appProcess = spawn(process.execPath, ['server.js'], {
        cwd: ROOT,
        env: {
            ...process.env,
            PORT: String(APP_PORT),
            TCP_SERVER_HOST: '127.0.0.1',
            TCP_SERVER_PORT: String(MOCK_TCP_PORT),
            TCP_FRAMING: 'length'
        },
        stdio: ['ignore', 'pipe', 'pipe']
    });
    appProcess.stdout.on('data', d => { appLog += d.toString(); });
    appProcess.stderr.on('data', d => { appLog += d.toString(); });
    const deadline = Date.now() + 10000;
    while (Date.now() < deadline) {
        try {
            const r = await fetch(`${BASE}/api/health`);
            if (r.ok) return;
        } catch (e) { /* 等待启动 */ }
        await sleep(150);
    }
    throw new Error(`应用启动超时：\n${appLog}`);
}

async function getJson(url, options) {
    const res = await fetch(url, options);
    let body = null;
    try { body = await res.json(); } catch (e) { body = null; }
    return { status: res.status, body, headers: res.headers };
}
async function postJson(url, payload) {
    return getJson(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
}

async function main() {
    // 保证测试前没有残留配置（应用启动会自动创建默认配置）
    if (fs.existsSync(CONFIG_FILE)) fs.unlinkSync(CONFIG_FILE);
    await startMockTcpServer(MOCK_TCP_PORT);
    await startApp();

    let originalConfig = null;
    let socket = null;
    try {
        // 1. 静态页面与资源
        const home = await fetch(`${BASE}/`);
        const homeHtml = await home.text();
        check('home_page_200', home.status === 200 && homeHtml.includes('建筑安全智能设备模拟平台'));
        const css = await fetch(`${BASE}/css/style.css`);
        check('css_loaded', css.status === 200 && (await css.text()).includes('.connection-item.connected'));
        const js = await fetch(`${BASE}/js/app.js`);
        check('js_loaded', js.status === 200 && (await js.text()).includes('class TCPSimulator'));
        const socketIoJs = await fetch(`${BASE}/socket.io/socket.io.js`);
        check('socket_io_client_served', socketIoJs.status === 200 && (await socketIoJs.text()).length > 1000);
        const logoRes = await fetch(`${BASE}/img/logo.png`);
        const logoBuf = Buffer.from(await logoRes.arrayBuffer());
        check('logo_png_served', logoRes.status === 200 && logoBuf.length > 100 && logoBuf[0] === 0x89 && logoBuf[1] === 0x50);
        const iconRes = await fetch(`${BASE}/img/td_connect.svg`);
        check('device_svg_served', iconRes.status === 200 && (await iconRes.text()).includes('<svg'));

        // 2. 配置读取接口
        const configAll = await getJson(`${BASE}/api/config`);
        originalConfig = configAll.body;
        const keys = ['towerCraneWork', 'towerCraneRealTime', 'elevatorWork', 'elevatorRealTime',
            'highFormwork', 'deepFoundation', 'environment', 'sprinkler'];
        check('config_get_all_8_keys', configAll.status === 200 && keys.every(k => configAll.body[k]),
            Object.keys(configAll.body || {}).join(','));
        check('config_file_persisted', fs.existsSync(CONFIG_FILE));
        const configSingle = await getJson(`${BASE}/api/config/towerCraneWork`);
        check('config_get_single', configSingle.status === 200 && configSingle.body.code === 'TowerCrane'
            && configSingle.body.weight.min === 10 && configSingle.body.weight.max === 20);
        const configMulti = await getJson(`${BASE}/api/config?keys=towerCraneWork,elevatorWork`);
        check('config_get_multi_selected', configMulti.status === 200
            && Object.keys(configMulti.body).length === 2 && configMulti.body.elevatorWork.id === 2001);
        const configUnknown = await getJson(`${BASE}/api/config/notExist`);
        check('config_get_unknown_404', configUnknown.status === 404);
        const configUnknownMulti = await getJson(`${BASE}/api/config?keys=notExist`);
        check('config_get_multi_unknown_404', configUnknownMulti.status === 404);

        // 3. 配置选择性更新、持久化与校验
        const patchSingle = await postJson(`${BASE}/api/config`, {
            towerCraneWork: { weight: { min: 12, max: 13 } }
        });
        check('config_patch_single', patchSingle.status === 200 && patchSingle.body.success === true
            && patchSingle.body.updated.length === 1 && patchSingle.body.updated[0] === 'towerCraneWork'
            && patchSingle.body.config.towerCraneWork.weight.min === 12
            && patchSingle.body.config.towerCraneWork.startAngle.min === 300);
        const data1Patched = await getJson(`${BASE}/api/data/1`);
        check('data_uses_patched_single_config',
            data1Patched.status === 200 && inRange(data1Patched.body.properties.weight, 12, 13),
            data1Patched.body.properties.weight);

        const patchMulti = await postJson(`${BASE}/api/config`, {
            elevatorWork: { id: 2002, angleY: { min: 0.2, max: 0.3 } },
            sprinkler: { status: { min: 1, max: 1 } }
        });
        check('config_patch_multiple', patchMulti.status === 200 && patchMulti.body.success === true
            && patchMulti.body.updated.length === 2 && patchMulti.body.config.elevatorWork.id === 2002);
        const diskConfig = JSON.parse(fs.readFileSync(CONFIG_FILE, 'utf8'));
        check('config_patch_persisted_to_file', diskConfig.elevatorWork.id === 2002
            && diskConfig.towerCraneWork.weight.min === 12 && diskConfig.environment.temp.max === 15);
        const data3Patched = await getJson(`${BASE}/api/data/3`);
        check('data_uses_patched_multi_config', data3Patched.status === 200 && data3Patched.body.id === 2002
            && inRange(data3Patched.body.properties.angleY, 0.2, 0.3), data3Patched.body.properties.angleY);
        const data8Patched = await getJson(`${BASE}/api/data/8`);
        check('data_sprinkler_patched_status', data8Patched.status === 200 && data8Patched.body.properties.status === '1');

        const badRange = await postJson(`${BASE}/api/config`, { towerCraneWork: { weight: { min: 50, max: 10 } } });
        check('config_reject_min_gt_max', badRange.status === 400 && badRange.body.success === false);
        const badKey = await postJson(`${BASE}/api/config`, { unknownKey: { a: { min: 1, max: 2 } } });
        check('config_reject_unknown_key', badKey.status === 400 && badKey.body.success === false);
        const badParam = await postJson(`${BASE}/api/config`, { towerCraneWork: { notAParam: { min: 1, max: 2 } } });
        check('config_reject_unknown_param', badParam.status === 400 && badParam.body.success === false);
        const badEmpty = await postJson(`${BASE}/api/config`, {});
        check('config_reject_empty_patch', badEmpty.status === 400 && badEmpty.body.success === false);
        const badJsonRes = await fetch(`${BASE}/api/config`, {
            method: 'POST', headers: { 'Content-Type': 'application/json' }, body: '{bad json'
        });
        check('config_reject_malformed_json', badJsonRes.status === 400);

        const restore = await postJson(`${BASE}/api/config`, originalConfig);
        check('config_restore_full', restore.status === 200 && restore.body.success === true);
        const configRestored = await getJson(`${BASE}/api/config`);
        check('config_restore_verified', configRestored.body.elevatorWork.id === 2001
            && configRestored.body.towerCraneWork.weight.min === 10
            && configRestored.body.sprinkler.status.max === 1);

        // 4. 8 类设备数据生成接口
        const samples = [];
        for (let i = 1; i <= 8; i++) {
            const r = await getJson(`${BASE}/api/data/${i}`);
            samples[i] = r;
            check(`data_${i}_status_200`, r.status === 200 && r.body && r.body.properties, r.body && r.body.code);
        }
        const d1 = samples[1].body;
        const d1Start = parseLocalTime(d1.properties.startTime);
        const d1End = parseLocalTime(d1.properties.endTime);
        const d1DiffMin = (d1End - d1Start) / 60000;
        check('data_1_tower_work_shape', d1.code === 'TowerCrane' && d1.id === 'TC1001'
            && d1.properties.liftingPointHeightUnload >= 20 && d1.properties.liftingPointHeightUnload <= 30
            && d1.properties.liftingPointRadiusUnload >= 20 && d1.properties.liftingPointRadiusUnload <= 25
            && inRange(d1.properties.startAngle, 300, 360) && inRange(d1.properties.weight, 10, 20));
        check('data_1_work_time_5_to_15_min', Number.isFinite(d1DiffMin) && d1DiffMin >= 5 - 1e-6 && d1DiffMin <= 15 + 1e-6,
            `${d1.properties.startTime} -> ${d1.properties.endTime} (${d1DiffMin.toFixed(2)}min)`);

        const d2 = samples[2].body;
        check('data_2_tower_realtime_shape', d2.code === 'TowerCrane' && d2.id === 'TC1001'
            && /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(d2.properties.monitorTime)
            && inRange(d2.properties.rotation, 0, 360) && inRange(d2.properties.moment, 300, 400)
            && inRange(d2.properties.obliquity, 0, 1) && ['0', '2'].includes(d2.properties.weightAlarm)
            && d2.properties.startTime === undefined);

        const d3 = samples[3].body;
        const d3DiffMin = (parseLocalTime(d3.properties.endTime) - parseLocalTime(d3.properties.startTime)) / 60000;
        check('data_3_elevator_work_shape', d3.code === 'ee1' && d3.id === 2001
            && Number.isInteger(d3.properties.endFloor) && inRange(d3.properties.endFloor, 20, 30)
            && Number.isInteger(d3.properties.numberOfPeople) && inRange(d3.properties.numberOfPeople, 5, 15)
            && ['up', 'down'].includes(d3.properties.direction)
            && /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(d3.properties.createTime));
        check('data_3_work_time_5_to_15_min', d3DiffMin >= 5 - 1e-6 && d3DiffMin <= 15 + 1e-6, d3DiffMin.toFixed(2));

        const d4 = samples[4].body;
        check('data_4_elevator_realtime_shape', d4.code === 'ee1' && d4.id === 2001
            && Number.isInteger(d4.properties.height) && inRange(d4.properties.height, 50, 65)
            && inRange(d4.properties.weightPercent, 20, 40) && inRange(d4.properties.xAngle, -0.5, 0.5)
            && inRange(d4.properties.yAngle, -0.2, 0.2));

        const d5 = samples[5].body;
        check('data_5_high_formwork_shape', d5.code === 'hfm1' && d5.id === 3001
            && Number.isInteger(d5.properties.batteryLevel) && inRange(d5.properties.batteryLevel, 70, 90)
            && inRange(d5.properties.xAngle, -0.1, 0.1) && inRange(d5.properties.pressure, 4, 7));

        const d6 = samples[6].body;
        check('data_6_deep_foundation_shape', d6.code === 'dfp1' && d6.id === 4001
            && inRange(d6.properties.waterLevel, -3, 0) && inRange(d6.properties.strain, 150, 200)
            && inRange(d6.properties.earthPressure, 45, 55) && d6.properties.sensorStatus === 1);

        const d7 = samples[7].body;
        check('data_7_environment_shape', d7.code === 'env1' && d7.id === 10
            && Number.isInteger(d7.properties.windDir) && inRange(d7.properties.windDir, 0, 359)
            && ['北风', '东北风', '东风', '东南风', '南风', '西南风', '西风', '西北风'].includes(d7.properties.windDirDesc)
            && inRange(d7.properties.temp, 5, 15) && inRange(d7.properties.humi, 20, 35)
            && inRange(d7.properties.airPres, 990, 1010));

        const d8 = samples[8].body;
        check('data_8_sprinkler_shape', d8.code === 'pl1001' && d8.id === 'pl1001'
            && ['0', '1'].includes(d8.properties.status));
        const badData = await getJson(`${BASE}/api/data/9`);
        check('data_unknown_device_404', badData.status === 404 && badData.body.error === '未知设备');
        const nonNumeric = await getJson(`${BASE}/api/data/abc`);
        check('data_non_numeric_device_404', nonNumeric.status === 404);

        // 多次生成验证区间约束
        let rangeOk = true;
        for (let i = 0; i < 8; i++) {
            const r3 = await getJson(`${BASE}/api/data/3`);
            if (!inRange(r3.body.properties.endFloor, 20, 30) || !inRange(r3.body.properties.weight, 80, 100)) rangeOk = false;
            const r7 = await getJson(`${BASE}/api/data/7`);
            if (!inRange(r7.body.properties.pm25, 10, 25) || !inRange(r7.body.properties.noise, 60, 75)) rangeOk = false;
        }
        check('data_repeated_generation_in_range', rangeOk);

        // 5. Socket.IO 通信与 TCP 连接池联调
        const received = {
            initial_status: [], connection_status: [], device_status_changed: [], data_sent: [], server_response: [], error: []
        };
        socket = ioClient(BASE, { transports: ['websocket'], forceNew: true, reconnection: false });
        ['initial_status', 'connection_status', 'device_status_changed', 'data_sent', 'server_response', 'error']
            .forEach(evt => socket.on(evt, data => received[evt].push(data)));

        const gotInitial = await waitUntil(() => received.initial_status.length > 0, 5000);
        const init = received.initial_status[0] || {};
        check('socket_initial_status', gotInitial && Object.keys(init.deviceStatus || {}).length === 8
            && Object.keys(init.connectionStatus || {}).length === 6
            && Object.values(init.connectionStatus || {}).every(v => v === false)
            && init.deviceStatus['1'].group === 'tower_crane' && init.deviceStatus['8'].group === 'sprinkler');

        // 5.1 设备 1：建立塔吊连接并单次发送作业数据
        let idx = {
            conn: received.connection_status.length, ds: received.device_status_changed.length,
            sent: received.data_sent.length, resp: received.server_response.length
        };
        socket.emit('toggle_device', { deviceId: 1 });
        const d1Events = await waitUntil(() =>
            received.connection_status.slice(idx.conn).some(e => e.group === 'tower_crane' && e.connected === true)
            && received.device_status_changed.slice(idx.ds).some(e => e.deviceId === 1 && e.running === true)
            && received.data_sent.slice(idx.sent).some(e => e.deviceId === 1), 5000);
        check('socket_toggle_device1_events', d1Events);

        const frame1 = mockState.frames.find(f => f.data && f.data.code === 'TowerCrane' && f.data.properties && f.data.properties.startTime);
        const f1Diff = frame1 ? (parseLocalTime(frame1.data.properties.endTime) - parseLocalTime(frame1.data.properties.startTime)) / 60000 : NaN;
        check('tcp_received_tower_work_frame', !!frame1 && f1Diff >= 5 - 1e-6 && f1Diff <= 15 + 1e-6,
            frame1 && `${frame1.data.code}/${frame1.data.id}`);
        const gotAck = await waitUntil(() =>
            received.server_response.slice(idx.resp).some(e => e.group === 'tower_crane' && String(e.message).includes('数据已接收')), 3000);
        check('socket_server_response_from_tcp', gotAck);

        // 单次设备再次点击继续发送且不重复 connection_status
        idx.conn = received.connection_status.length;
        idx.sent = received.data_sent.length;
        socket.emit('toggle_device', { deviceId: 1 });
        const d1Again = await waitUntil(() => received.data_sent.slice(idx.sent).some(e => e.deviceId === 1), 3000);
        await sleep(200);
        check('socket_single_device_second_click_sends', d1Again
            && received.connection_status.slice(idx.conn).filter(e => e.group === 'tower_crane').length === 0);

        // 5.2 设备 2：塔吊实时数据周期发送（默认 3000ms）
        idx.ds = received.device_status_changed.length;
        idx.sent = received.data_sent.length;
        socket.emit('toggle_device', { deviceId: 2 });
        const d2First = await waitUntil(() =>
            received.device_status_changed.slice(idx.ds).some(e => e.deviceId === 2 && e.running === true)
            && received.data_sent.slice(idx.sent).some(e => e.deviceId === 2), 3000);
        check('socket_periodic_device2_start', d2First);
        const d2Two = await waitUntil(() => received.data_sent.slice(idx.sent).filter(e => e.deviceId === 2).length >= 2, 5000);
        check('socket_periodic_device2_repeats', d2Two);
        idx.ds = received.device_status_changed.length;
        socket.emit('toggle_device', { deviceId: 2 });
        const d2Stopped = await waitUntil(() => received.device_status_changed.slice(idx.ds).some(e => e.deviceId === 2 && e.running === false), 3000);
        await sleep(150);
        const countAfterStop = received.data_sent.filter(e => e.deviceId === 2).length;
        await sleep(3400);
        const countLater = received.data_sent.filter(e => e.deviceId === 2).length;
        check('socket_periodic_device2_stop', d2Stopped && countLater === countAfterStop,
            `stoppedAt=${countAfterStop}, after3.4s=${countLater}`);
        const d2Frames = mockState.frames.filter(f => f.data && f.data.properties && f.data.properties.monitorTime && f.data.code === 'TowerCrane');
        check('tcp_received_tower_realtime_frames', d2Frames.length >= 2
            && d2Frames.every(f => inRange(f.data.properties.rotation, 0, 360)));

        // 5.3 设备 8：喷淋设备连接即发送状态数据，再次点击断开
        idx.conn = received.connection_status.length;
        idx.ds = received.device_status_changed.length;
        idx.sent = received.data_sent.length;
        const beforeSprinklerConns = mockState.connections.length;
        socket.emit('toggle_device', { deviceId: 8 });
        const d8Connected = await waitUntil(() =>
            received.connection_status.slice(idx.conn).some(e => e.group === 'sprinkler' && e.connected === true)
            && received.device_status_changed.slice(idx.ds).some(e => e.deviceId === 8 && e.running === true)
            && received.data_sent.slice(idx.sent).some(e => e.deviceId === 8 && e.data && e.data.code === 'pl1001'), 5000);
        check('socket_sprinkler_connect_and_send', d8Connected);
        const sprinklerConn = mockState.connections[beforeSprinklerConns];
        idx.conn = received.connection_status.length;
        idx.ds = received.device_status_changed.length;
        socket.emit('toggle_device', { deviceId: 8 });
        const d8Disconnected = await waitUntil(() =>
            received.connection_status.slice(idx.conn).some(e => e.group === 'sprinkler' && e.connected === false)
            && received.device_status_changed.slice(idx.ds).some(e => e.deviceId === 8 && e.running === false), 3000);
        await waitUntil(() => sprinklerConn && sprinklerConn.closed, 2000);
        check('socket_sprinkler_disconnect', d8Disconnected && !!sprinklerConn && sprinklerConn.closed);

        // 5.4 单次设备 7 与环境组断开
        idx.conn = received.connection_status.length;
        idx.sent = received.data_sent.length;
        socket.emit('toggle_device', { deviceId: 7 });
        const d7First = await waitUntil(() => received.connection_status.slice(idx.conn).some(e => e.group === 'environment' && e.connected === true)
            && received.data_sent.slice(idx.sent).some(e => e.deviceId === 7), 4000);
        check('socket_device7_connect_and_send', d7First
            && mockState.frames.some(f => f.data && f.data.code === 'env1' && f.data.properties && f.data.properties.windDirDesc));
        idx.conn = received.connection_status.length;
        idx.sent = received.data_sent.length;
        socket.emit('toggle_device', { deviceId: 7 });
        const d7Second = await waitUntil(() => received.data_sent.slice(idx.sent).some(e => e.deviceId === 7), 3000);
        check('socket_single_device7_second_click_sends', d7Second
            && received.connection_status.slice(idx.conn).filter(e => e.group === 'environment').length === 0);
        idx.conn = received.connection_status.length;
        idx.ds = received.device_status_changed.length;
        socket.emit('disconnect_group', { group: 'environment' });
        const envDisconnected = await waitUntil(() =>
            received.connection_status.slice(idx.conn).some(e => e.group === 'environment' && e.connected === false)
            && received.device_status_changed.slice(idx.ds).some(e => e.deviceId === 7 && e.running === false), 3000);
        check('socket_disconnect_group_environment', envDisconnected);

        // 5.5 升降机组连接 + 断开连接组
        idx.conn = received.connection_status.length;
        idx.sent = received.data_sent.length;
        socket.emit('toggle_device', { deviceId: 3 });
        const d3Conn = await waitUntil(() => received.connection_status.slice(idx.conn).some(e => e.group === 'elevator' && e.connected === true)
            && received.data_sent.slice(idx.sent).some(e => e.deviceId === 3
                && e.data && e.data.properties && ['up', 'down'].includes(e.data.properties.direction)), 4000);
        check('socket_device3_elevator_work', d3Conn);
        idx.conn = received.connection_status.length;
        idx.ds = received.device_status_changed.length;
        socket.emit('disconnect_group', { group: 'elevator' });
        const elevatorDisconnected = await waitUntil(() =>
            received.connection_status.slice(idx.conn).some(e => e.group === 'elevator' && e.connected === false)
            && received.device_status_changed.slice(idx.ds).some(e => e.deviceId === 3 && e.running === false), 3000);
        check('socket_disconnect_group_elevator', elevatorDisconnected);

        // 5.6 非法设备与非法连接组
        idx.conn = received.error.length;
        socket.emit('toggle_device', { deviceId: 99 });
        const badDeviceErr = await waitUntil(() => received.error.slice(idx.conn).some(e => String(e.message).includes('不存在')), 2500);
        check('socket_invalid_device_error', badDeviceErr);
        idx.conn = received.error.length;
        socket.emit('disconnect_group', { group: 'not_exist' });
        const badGroupErr = await waitUntil(() => received.error.slice(idx.conn).some(e => String(e.message).includes('不存在')), 2500);
        check('socket_invalid_group_error', badGroupErr);

        // 5.7 远端服务端主动断开连接：客户端状态同步为断开
        idx.conn = received.connection_status.length;
        idx.ds = received.device_status_changed.length;
        idx.sent = received.data_sent.length;
        socket.emit('toggle_device', { deviceId: 5 });
        const d5Started = await waitUntil(() => received.connection_status.slice(idx.conn).some(e => e.group === 'high_formwork' && e.connected === true)
            && received.data_sent.slice(idx.sent).some(e => e.deviceId === 5), 4000);
        const lastConn = mockState.connections[mockState.connections.length - 1];
        idx.conn = received.connection_status.length;
        idx.ds = received.device_status_changed.length;
        if (lastConn && !lastConn.socket.destroyed) lastConn.socket.destroy();
        const remoteClosed = await waitUntil(() =>
            received.connection_status.slice(idx.conn).some(e => e.group === 'high_formwork' && e.connected === false)
            && received.device_status_changed.slice(idx.ds).some(e => e.deviceId === 5 && e.running === false), 4000);
        check('socket_remote_tcp_close_synced', d5Started && remoteClosed);

        // 断开 tower_crane 连接组，验证设备 1/2 状态复位
        idx.conn = received.connection_status.length;
        idx.ds = received.device_status_changed.length;
        socket.emit('disconnect_group', { group: 'tower_crane' });
        const towerClosed = await waitUntil(() =>
            received.connection_status.slice(idx.conn).some(e => e.group === 'tower_crane' && e.connected === false), 3000);
        check('socket_disconnect_group_tower', towerClosed);
    } finally {
        if (socket) socket.close();
        if (appProcess && !appProcess.killed) appProcess.kill();
        if (mockServer) await new Promise(resolve => mockServer.close(() => resolve()));
        if (originalConfig) {
            try {
                fs.writeFileSync(CONFIG_FILE, JSON.stringify(originalConfig, null, 2), 'utf8');
            } catch (e) { /* ignore */ }
        }
        fs.writeFileSync(path.join(__dirname, '..', 'verify-app.log'), appLog, 'utf8');
    }

    const failed = results.filter(r => !r.ok);
    console.log(`\n===== TASK2 RESULT: ${results.length - failed.length}/${results.length} passed =====`);
    if (failed.length > 0) {
        console.log('FAILED:', failed.map(f => f.name).join(', '));
        process.exitCode = 1;
    }
}

main().catch((err) => {
    console.error('VERIFY SCRIPT ERROR:', err);
    if (appLog) console.error(appLog);
    process.exitCode = 1;
});