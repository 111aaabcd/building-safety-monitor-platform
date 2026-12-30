function getSVG(deviceId) {
    if (deviceId == 1 || deviceId == 2) return 'td';
    if (deviceId == 3 || deviceId == 4) return 'sjj';
    if (deviceId == 5) return 'gzm';
    if (deviceId == 6) return 'sjk';
    if (deviceId == 7) return 'hj';
    return 'pl';
}

// 数据映射函数：将输入值从一个范围映射到另一个范围
function mapValue(value, inMin, inMax, outMin, outMax) {
    return ((value - inMin) * (outMax - outMin)) / (inMax - inMin) + outMin;
}

// 角度转弧度
function degreesToRadians(degrees) {
    return degrees * (Math.PI / 180);
}

// 前臂小车：0~50m → -3400~3400
function mapTrolleyPosition(value) {
    const clampedValue = Math.max(0, Math.min(50, value));
    return (clampedValue - 0) * (3400 - (-3400)) / (50 - 0) + (-3400);
}

// 吊钩高度：0~60m → -4600~1600
function mapHookHeight(value) {
    const clampedValue = Math.max(0, Math.min(60, value));
    return (clampedValue - 0) * (1600 - (-4600)) / (60 - 0) + (-4600);
}

// 递归查找模型部件
function findNestedPart(node, targetName, callback) {
    if (!node) return false;
    if (node.name === targetName) {
        callback(node);
        return true;
    }
    for (const child of node.children || []) {
        if (findNestedPart(child, targetName, callback)) return true;
    }
    return false;
}

const CRANE_ROTATION_CENTER = { x: 0, y: -14, z: 14 };
const CRANE_JIB_ANCHOR_Y = 2900;
const CRANE_ROPE_DEFAULT_HEIGHT = 4000;
const CRANE_TOTAL_FRAMES = 600;

class TCPSimulator {
    constructor() {
        this.socket = io();
        this.autoScroll = true;
        this.logFilter = 'all';
        this.deviceConfig = {};
        this.currentEditingDevice = null;
        this.pendingDisconnectGroup = null;

        // 3D 场景与模型
        this.scene = null;
        this.camera = null;
        this.renderer = null;
        this.controls = null;
        this.rotationCenter = window.THREE
            ? new THREE.Vector3(CRANE_ROTATION_CENTER.x, CRANE_ROTATION_CENTER.y, CRANE_ROTATION_CENTER.z)
            : null;
        this.plane002 = null;
        this.trolley = null;
        this.hook = null;
        this.rope = null;
        this.ropeOriginalHeight = CRANE_ROPE_DEFAULT_HEIGHT;
        this.craneReady = false;
        this.showTC = false;
        this.craneRafId = null;

        // 塔吊参数平均值
        this.liftingPointHeightAvg = 0;
        this.liftingPointHeightUnloadAvg = 0;
        this.liftingPointRadiusAvg = 0;
        this.liftingPointRadiusUnloadAvg = 0;
        this.startAngleAvg = 0;
        this.endAngleAvg = 0;
        // 当前动画帧
        this.animationFrame = 601;

        // 先绑定事件监听再加载配置，避免错过服务端延迟发送的 initial_status
        this.bindEvents();
        this.setupSocketListeners();
        window.__simulator = this; // 便于调试与自动化测试
        this.init();
    }

    async init() {
        await this.loadDeviceConfig();
        this.init3D();
    }

    // 初始化 Three.js 场景并加载塔吊模型（页面加载时预加载）
    init3D() {
        if (!window.THREE || !THREE.GLTFLoader || !THREE.OrbitControls) {
            console.warn('Three.js 依赖未加载，3D 展示不可用');
            return;
        }
        this.scene = new THREE.Scene();
        this.scene.background = new THREE.Color(0xf0f0f0);

        this.camera = new THREE.PerspectiveCamera(75, 550 / 500, 0.1, 5000);
        // 初始数据角度约 330°，从 -35° 方位观察可避免吊臂正对镜头
        this.camera.position.set(-40, 30, 60);

        this.renderer = new THREE.WebGLRenderer({ antialias: true });
        this.renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
        this.renderer.setSize(550, 500);

        this.controls = new THREE.OrbitControls(this.camera, this.renderer.domElement);
        this.controls.enableDamping = true;
        this.controls.target.set(0, 2, 8);
        this.controls.update();

        // 两个光源避免出现暗面
        this.scene.add(new THREE.AmbientLight(0xffffff, 0.65));
        const directionalLight = new THREE.DirectionalLight(0xffffff, 0.9);
        directionalLight.position.set(20, 30, 25);
        this.scene.add(directionalLight);
        const fillLight = new THREE.DirectionalLight(0xffffff, 0.35);
        fillLight.position.set(-30, 10, -20);
        this.scene.add(fillLight);

        const loader = new THREE.GLTFLoader();
        loader.load(
            'tdcfv2.glb',
            (gltf) => {
                const model = gltf.scene;
                this.scene.add(model);
                console.log('模型加载成功');

                findNestedPart(model, 'Plane002', (part) => {
                    this.plane002 = part;
                    console.log('找到Plane002主部件');
                    part.traverse(child => {
                        switch (child.name) {
                            case 'Plane002_Material_#44_0001':
                                this.trolley = child;
                                break;
                            case 'Plane002_Material_#44_0002':
                                this.hook = child;
                                break;
                            case 'Plane002_Material_#44_0003':
                                this.rope = child; // 模型自带吊线
                                break;
                        }
                    });
                    if (!this.trolley) console.warn('未找到小车组件(Plane002_Material_#44_0001)');
                    if (!this.hook) console.warn('未找到吊钩组件(Plane002_Material_#44_0002)');
                    if (!this.rope) console.warn('未找到吊线组件(Plane002_Material_#44_0003)');

                    if (this.rope) {
                        this.rope.geometry.computeBoundingBox();
                        const box = this.rope.geometry.boundingBox;
                        const height = box.max.y - box.min.y;
                        if (height > 0) this.ropeOriginalHeight = height;
                    }
                    this.craneReady = true;
                    // 如果弹窗已经打开，模型加载完成后立即同步当前数据姿态
                    if (this.showTC && (this.currentEditingDevice === 1 || this.currentEditingDevice === 2)) {
                        this.applyCraneFrame();
                    }
                });
            },
            (xhr) => {
                if (xhr.total > 0) {
                    console.log((xhr.loaded / xhr.total * 100) + '% 已加载');
                }
            },
            (error) => {
                console.error('加载出错:', error);
                this.addLogEntry('error', '塔吊 3D 模型加载失败，请检查 public/tdcfv2.glb');
            }
        );
    }

    async loadDeviceConfig() {
        try {
            const response = await fetch('/api/config');
            if (!response.ok) throw new Error(`HTTP ${response.status}`);
            this.deviceConfig = await response.json();
        } catch (error) {
            console.error('加载设备配置失败:', error);
            this.addLogEntry('error', `加载设备配置失败: ${error.message}`);
        }
    }

    bindEvents() {
        document.getElementById('clearLog').addEventListener('click', () => {
            document.getElementById('logContent').innerHTML = '';
        });

        document.getElementById('toggleAutoScroll').addEventListener('click', (e) => {
            this.autoScroll = !this.autoScroll;
            e.target.textContent = `自动滚动: ${this.autoScroll ? '开启' : '关闭'}`;
        });

        document.getElementById('logFilter').addEventListener('change', (e) => {
            this.logFilter = e.target.value;
            this.filterLogs();
        });

        document.querySelectorAll('.close').forEach(closeBtn => {
            closeBtn.addEventListener('click', () => this.closeModals());
        });

        document.getElementById('saveConfig').addEventListener('click', () => {
            this.saveDeviceConfig();
        });

        document.getElementById('cancelConfig').addEventListener('click', () => {
            this.closeModals();
        });

        document.getElementById('confirmDisconnect').addEventListener('click', () => {
            this.confirmDisconnect();
        });

        document.getElementById('cancelDisconnect').addEventListener('click', () => {
            this.closeModals();
        });

        window.addEventListener('click', (e) => {
            const modals = document.querySelectorAll('.modal');
            modals.forEach(modal => {
                if (e.target === modal) this.closeModals();
            });
        });

        // 监听配置表单输入变化，联动塔吊 3D 动画
        document.addEventListener('input', (e) => this.handleConfigInput(e));
    }

    setupSocketListeners() {
        this.socket.on('connect', () => {
            this.addLogEntry('info', '已连接到模拟器服务');
        });

        this.socket.on('initial_status', (data) => {
            console.log('初始状态:', data);
            this.updateConnectionStatus(data.connectionStatus);
            this.createDeviceButtons(data.deviceStatus);
        });

        this.socket.on('connection_status', (data) => {
            this.updateConnectionStatus({ [data.group]: data.connected });
        });

        this.socket.on('device_status_changed', (data) => {
            this.updateDeviceButton(data.deviceId, data.running);
        });

        this.socket.on('data_sent', (data) => {
            this.addLogEntry('sent', `设备 ${data.deviceId} 发送数据: ${JSON.stringify(data.data)}`, data.timestamp);
        });

        this.socket.on('server_response', (data) => {
            this.addLogEntry('received', `服务器响应 (${this.getGroupDisplayName(data.group)}): ${data.message}`);
        });

        this.socket.on('error', (data) => {
            const message = data && typeof data === 'object' ? data.message : String(data);
            this.addLogEntry('error', message || '操作失败');
        });

        this.socket.on('connect_error', (error) => {
            this.addLogEntry('error', `Socket 连接失败: ${error.message}`);
        });
    }

    updateConnectionStatus(status) {
        if (!status) return;
        const container = document.getElementById('connectionStatus');
        Object.entries(status).forEach(([group, connected]) => {
            const groupName = this.getGroupDisplayName(group);
            const elementId = `connection-${group}`;
            let element = document.getElementById(elementId);
            if (!element) {
                element = document.createElement('div');
                element.id = elementId;
                element.className = 'connection-item';
                container.appendChild(element);
            }
            element.className = `connection-item ${connected ? 'connected' : 'disconnected'}`;
            element.innerHTML = `
                <div>${groupName}</div>
                <img src="img/${connected ? 'connect.svg' : 'disconnect.svg'}" alt="${connected ? '已连接' : '未连接'}" class="disconnect-icon">
                ${connected ? `<button class="disconnect-btn" data-group="${group}">断开连接</button>` : ''}
            `;
            if (connected) {
                const btn = element.querySelector('.disconnect-btn');
                if (btn) {
                    btn.addEventListener('click', (e) => {
                        e.stopPropagation();
                        this.showDisconnectConfirm(group, groupName);
                    });
                }
            }
        });
    }

    createDeviceButtons(deviceStatus) {
        const container = document.getElementById('devicesGrid');
        container.innerHTML = '';
        Object.entries(deviceStatus).forEach(([deviceId, status]) => {
            const deviceItem = document.createElement('div');
            deviceItem.className = 'device-item';
            const button = document.createElement('button');
            button.className = `device-button ${status.running ? 'running' : 'stopped'}`;
            button.dataset.deviceId = deviceId;
            button.innerHTML = `
                <img src="img/${getSVG(deviceId)}${status.running ? '_connect' : '_disconnect'}.svg" alt="设备图标"/>
                <div class="device-button-inner">
                    <div>${deviceId}. ${status.type}</div>
                    <div class="device-status">${this.getDeviceStatusText(parseInt(deviceId), status.running)}</div>
                </div>
            `;
            button.addEventListener('click', () => {
                this.toggleDevice(parseInt(deviceId));
            });

            const editButton = document.createElement('button');
            editButton.className = 'edit-btn';
            editButton.innerHTML = '编辑';
            editButton.addEventListener('click', () => {
                this.showConfigModal(parseInt(deviceId), status.type);
            });

            deviceItem.appendChild(button);
            deviceItem.appendChild(editButton);
            container.appendChild(deviceItem);
        });
    }

    updateDeviceButton(deviceId, running) {
        const button = document.querySelector(`.device-button[data-device-id="${deviceId}"]`);
        if (!button) return;
        button.className = `device-button ${running ? 'running' : 'stopped'}`;
        const img = button.querySelector('img');
        if (img) img.src = `img/${getSVG(deviceId)}${running ? '_connect' : '_disconnect'}.svg`;
        const statusElement = button.querySelector('.device-status');
        if (statusElement) {
            statusElement.textContent = this.getDeviceStatusText(deviceId, running);
        }
    }

    getDeviceStatusText(deviceId, running) {
        if (deviceId === 2 || deviceId === 4) {
            return running ? '运行中，点击停止' : '已停止，点击启动';
        } else if (deviceId === 8) {
            return running ? '已连接，点击断开' : '未连接，点击连接';
        } else {
            return running ? '数据已发送' : '点击发送数据';
        }
    }

    getGroupDisplayName(groupKey) {
        const groupNames = {
            tower_crane: '塔吊设备',
            elevator: '升降机设备',
            high_formwork: '高支模设备',
            deep_foundation: '深基坑设备',
            environment: '环境监测设备',
            sprinkler: '喷淋设备'
        };
        return groupNames[groupKey] || groupKey;
    }

    toggleDevice(deviceId) {
        this.socket.emit('toggle_device', { deviceId });
        this.addLogEntry('info', `操作设备 ${deviceId}`);
    }

    showDisconnectConfirm(group, groupName) {
        this.pendingDisconnectGroup = group;
        document.getElementById('confirmMessage').textContent = `确定要断开 ${groupName} 的连接吗？`;
        document.getElementById('confirmModal').style.display = 'block';
    }

    confirmDisconnect() {
        if (this.pendingDisconnectGroup) {
            this.socket.emit('disconnect_group', { group: this.pendingDisconnectGroup });
            this.addLogEntry('info', `断开连接: ${this.getGroupDisplayName(this.pendingDisconnectGroup)}`);
            this.pendingDisconnectGroup = null;
        }
        this.closeModals();
    }

    escapeAttr(value) {
        return String(value === undefined || value === null ? '' : value)
            .replace(/&/g, '&amp;')
            .replace(/"/g, '&quot;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;');
    }

    // 读取某个参数 min/max 输入框的平均值
    readParameterAverage(prefix) {
        const minEl = document.getElementById(`min_${prefix}`);
        const maxEl = document.getElementById(`max_${prefix}`);
        if (!minEl || !maxEl || minEl.value === '' || maxEl.value === '') return null;
        const min = parseFloat(minEl.value);
        const max = parseFloat(maxEl.value);
        if (!Number.isFinite(min) || !Number.isFinite(max)) return null;
        return (min + max) / 2;
    }

    // 按当前 animationFrame 计算并应用塔吊姿态
    applyCraneFrame() {
        if (!this.craneReady || !this.plane002 || !this.trolley) return;
        const frame = Math.max(0, Math.min(CRANE_TOTAL_FRAMES, this.animationFrame));
        const targetAngle = this.startAngleAvg + frame * ((this.endAngleAvg - this.startAngleAvg) / CRANE_TOTAL_FRAMES);
        const targetPointRadius = this.liftingPointRadiusAvg + frame * ((this.liftingPointRadiusUnloadAvg - this.liftingPointRadiusAvg) / CRANE_TOTAL_FRAMES);
        const targetPointHeight = this.liftingPointHeightAvg + frame * ((this.liftingPointHeightUnloadAvg - this.liftingPointHeightAvg) / CRANE_TOTAL_FRAMES);

        this.updateRotationAngle(degreesToRadians(targetAngle));
        this.updateTrolleyPosition(mapTrolleyPosition(targetPointRadius), mapHookHeight(targetPointHeight));
    }

    // 动画循环：600 帧约等于 10 秒（60Hz）
    animate = () => {
        if (!this.showTC) {
            this.craneRafId = null;
            return;
        }
        if (this.animationFrame <= CRANE_TOTAL_FRAMES && this.craneReady) {
            this.applyCraneFrame();
            if (this.animationFrame <= CRANE_TOTAL_FRAMES) this.animationFrame++;
        }
        if (this.controls) this.controls.update();
        if (this.renderer && this.scene && this.camera) {
            this.renderer.render(this.scene, this.camera);
        }
        this.craneRafId = requestAnimationFrame(this.animate);
    }

    startCraneLoop() {
        if (!this.showTC) return;
        if (this.craneRafId) cancelAnimationFrame(this.craneRafId);
        this.craneRafId = requestAnimationFrame(this.animate);
    }

    stopCraneLoop() {
        this.showTC = false;
        if (this.craneRafId) {
            cancelAnimationFrame(this.craneRafId);
            this.craneRafId = null;
        }
    }

    // 绕修正点旋转塔吊主部件
    updateRotationAngle(targetRadians) {
        if (!this.plane002 || !Number.isFinite(targetRadians)) return;
        const delta = targetRadians - this.plane002.rotation.y;
        const offset = new THREE.Vector3().subVectors(this.plane002.position, this.rotationCenter);
        offset.applyAxisAngle(new THREE.Vector3(0, 1, 0), delta);
        this.plane002.rotation.y = targetRadians;
        this.plane002.position.copy(this.rotationCenter).add(offset);
    }

    // 更新小车位置，并同步吊钩与吊绳
    updateTrolleyPosition(trolleyPosition, hookHeight) {
        if (!this.trolley) return;
        this.trolley.position.set(trolleyPosition, 0, 0);
        this.updateHookAndRope(hookHeight);
    }

    // 更新吊钩与吊绳：吊绳顶端固定在吊臂下沿，长度随吊钩高度变化
    updateHookAndRope(hookHeight) {
        if (!this.hook || !this.trolley || !this.rope) return;
        if (!Number.isFinite(hookHeight)) return;

        const hookY = hookHeight + 100; // +100 防止吊钩与小车穿模
        this.hook.position.x = this.trolley.position.x;
        this.hook.position.y = hookY;

        const ropeLength = Math.max(20, CRANE_JIB_ANCHOR_Y - hookY);
        this.rope.scale.y = ropeLength / this.ropeOriginalHeight;
        this.rope.position.x = this.trolley.position.x;
        this.rope.position.y = CRANE_JIB_ANCHOR_Y - (this.ropeOriginalHeight * this.rope.scale.y) / 2;
    }

    // 配置表单输入变化时联动 3D：作业数据重播动画，实时数据只渲染末帧
    handleConfigInput(e) {
        const target = e.target;
        if (!target || !target.id) return;
        if (this.currentEditingDevice !== 1 && this.currentEditingDevice !== 2) return;
        if (!target.closest || !target.closest('#configForm')) return;

        const id = target.id;
        if (this.currentEditingDevice === 1 &&
            /(liftingPointHeight|liftingPointRadius|startAngle|endAngle)/.test(id)) {
            const values = {
                liftingPointHeightAvg: this.readParameterAverage('liftingPointHeight'),
                liftingPointHeightUnloadAvg: this.readParameterAverage('liftingPointHeightUnload'),
                liftingPointRadiusAvg: this.readParameterAverage('liftingPointRadius'),
                liftingPointRadiusUnloadAvg: this.readParameterAverage('liftingPointRadiusUnload'),
                startAngleAvg: this.readParameterAverage('startAngle'),
                endAngleAvg: this.readParameterAverage('endAngle')
            };
            Object.entries(values).forEach(([key, value]) => {
                if (value !== null) this[key] = value;
            });
            this.animationFrame = 0;
            this.applyCraneFrame();
        } else if (this.currentEditingDevice === 2 &&
            /(rotation|height|amplitude)/.test(id)) {
            const rotationAvg = this.readParameterAverage('rotation');
            const heightAvg = this.readParameterAverage('height');
            const amplitudeAvg = this.readParameterAverage('amplitude');
            if (rotationAvg !== null) this.endAngleAvg = rotationAvg;
            if (heightAvg !== null) this.liftingPointHeightUnloadAvg = heightAvg;
            if (amplitudeAvg !== null) this.liftingPointRadiusUnloadAvg = amplitudeAvg;
            this.animationFrame = CRANE_TOTAL_FRAMES;
            this.applyCraneFrame();
        }
    }

    showConfigModal(deviceId, deviceType) {
        // 关闭上一次弹窗可能仍在运行的 3D 动画
        this.stopCraneLoop();

        this.currentEditingDevice = deviceId;
        document.getElementById('modalTitle').textContent = `${deviceId}. ${deviceType} - 数据配置`;
        document.getElementById('configForm').innerHTML = this.generateConfigForm(deviceId);

        const modalSidebar = document.getElementById('modalSidebar');
        if (modalSidebar) modalSidebar.innerHTML = '';

        // 只有塔吊设备（作业/实时）才显示 3D 模型
        if (deviceId === 1 || deviceId === 2) {
            if (!this.renderer || !this.scene || !this.camera) {
                if (modalSidebar) {
                    const tip = document.createElement('p');
                    tip.textContent = '3D 模块不可用，请确认 Three.js 依赖已加载';
                    modalSidebar.appendChild(tip);
                }
            } else {
                const h3Element = document.createElement('h3');
                h3Element.textContent = '塔吊3D模型展示';
                h3Element.classList.add('config-section-title');
                h3Element.style.textAlign = 'center';
                if (modalSidebar) modalSidebar.appendChild(h3Element);

                // 调整渲染器尺寸以适应模态框
                this.renderer.setSize(550, 500);
                this.camera.aspect = 550 / 500;
                this.camera.updateProjectionMatrix();
                if (modalSidebar) modalSidebar.appendChild(this.renderer.domElement);

                this.showTC = true;

                if (deviceId === 1) {
                    // 塔吊作业：取各参数范围中点，从第 0 帧播放完整动画
                    const config = this.deviceConfig.towerCraneWork;
                    if (config) {
                        const avg = (p) => (p && Number.isFinite(p.min) && Number.isFinite(p.max)) ? (p.min + p.max) / 2 : null;
                        const h = avg(config.liftingPointHeight);
                        const hu = avg(config.liftingPointHeightUnload);
                        const r = avg(config.liftingPointRadius);
                        const ru = avg(config.liftingPointRadiusUnload);
                        const sa = avg(config.startAngle);
                        const ea = avg(config.endAngle);
                        if (h !== null) this.liftingPointHeightAvg = h;
                        if (hu !== null) this.liftingPointHeightUnloadAvg = hu;
                        if (r !== null) this.liftingPointRadiusAvg = r;
                        if (ru !== null) this.liftingPointRadiusUnloadAvg = ru;
                        if (sa !== null) this.startAngleAvg = sa;
                        if (ea !== null) this.endAngleAvg = ea;
                    }
                    this.animationFrame = 0;
                } else {
                    // 塔吊实时数据：直接取 height/amplitude/rotation 平均值并固定在末帧
                    const config = this.deviceConfig.towerCraneRealTime;
                    if (config) {
                        const avg = (p) => (p && Number.isFinite(p.min) && Number.isFinite(p.max)) ? (p.min + p.max) / 2 : null;
                        const h = avg(config.height);
                        const a = avg(config.amplitude);
                        const rot = avg(config.rotation);
                        if (h !== null) {
                            this.liftingPointHeightAvg = h;
                            this.liftingPointHeightUnloadAvg = h;
                        }
                        if (a !== null) {
                            this.liftingPointRadiusAvg = a;
                            this.liftingPointRadiusUnloadAvg = a;
                        }
                        if (rot !== null) {
                            this.startAngleAvg = rot;
                            this.endAngleAvg = rot;
                        }
                    }
                    this.animationFrame = CRANE_TOTAL_FRAMES;
                }

                // 立即渲染一帧，避免等待下一帧时出现空白
                if (this.controls) {
                    this.controls.target.set(0, 2, 8);
                    this.controls.update();
                }
                this.applyCraneFrame();
                this.renderer.render(this.scene, this.camera);
                this.startCraneLoop();
            }
        }

        document.getElementById('configModal').style.display = 'block';
    }

    generateConfigForm(deviceId) {
        const configKey = this.getConfigKey(deviceId);
        if (!configKey || !this.deviceConfig[configKey]) {
            return '<p>该设备暂无配置选项</p>';
        }
        const config = this.deviceConfig[configKey];
        let html = '<div class="config-form">';
        html += `
            <div class="config-section">
                <div class="config-section-title">基本信息</div>
                <div class="config-group double-width">
                    <label>设备编码 (code)</label>
                    <div class="config-inputs full-width">
                        <input type="text" id="config_code" placeholder="设备编码" value="${this.escapeAttr(config.code)}">
                    </div>
                </div>
                <div class="config-group">
                    <label>设备ID (id)</label>
                    <div class="config-inputs full-width">
                        <input type="text" id="config_id" placeholder="设备ID" value="${this.escapeAttr(config.id)}">
                    </div>
                </div>
            </div>
        `;

        const hasParameters = Object.keys(config).some(key =>
            key !== 'code' && key !== 'id' && typeof config[key] === 'object' && config[key].min !== undefined
        );
        if (hasParameters) {
            html += `
                <div class="config-section">
                    <div class="config-section-title">参数范围配置</div>
            `;
            Object.entries(config).forEach(([key, value]) => {
                if (key !== 'code' && key !== 'id' && typeof value === 'object' && value.min !== undefined) {
                    html += `
                        <div class="config-group">
                            <label>${this.getParameterDisplayName(key)}</label>
                            <div class="config-inputs">
                                <div class="input-group">
                                    <label>最小值</label>
                                    <input type="number" id="min_${key}" placeholder="最小值" value="${value.min}" step="any">
                                </div>
                                <div class="input-group">
                                    <label>最大值</label>
                                    <input type="number" id="max_${key}" placeholder="最大值" value="${value.max}" step="any">
                                </div>
                            </div>
                        </div>
                    `;
                }
            });
            html += '</div>';
        }
        html += '</div>';
        return html;
    }

    getConfigKey(deviceId) {
        const configMap = {
            1: 'towerCraneWork',
            2: 'towerCraneRealTime',
            3: 'elevatorWork',
            4: 'elevatorRealTime',
            5: 'highFormwork',
            6: 'deepFoundation',
            7: 'environment',
            8: 'sprinkler'
        };
        return configMap[deviceId];
    }

    getParameterDisplayName(key) {
        const names = {
            liftingPointHeight: '起吊高度',
            liftingPointHeightUnload: '卸吊高度',
            liftingPointRadius: '起吊半径',
            liftingPointRadiusUnload: '卸吊半径',
            minHeight: '最小高度',
            maxPercent: '最大力矩百分比',
            maxRadius: '最大半径',
            startAngle: '起始角度',
            maxHeight: '最大高度',
            maxWindSpeed: '最大风速',
            endAngle: '结束角度',
            weight: '重量',
            minRadius: '最小半径',
            rotation: '旋转角度',
            moment: '力矩',
            amplitude: '幅度',
            windSpeed: '风速',
            obliquity: '倾斜度',
            height: '高度',
            angleY: 'Y轴角度',
            endFloor: '结束楼层',
            speed: '速度',
            startHeight: '起始高度',
            endHeight: '结束高度',
            angle: '角度',
            startFloor: '起始楼层',
            numberOfPeople: '人数',
            wind: '风力',
            weightPercent: '重量百分比',
            avgSpeed: '平均速度',
            xAngle: 'X轴角度',
            pressure: '压力',
            batteryLevel: '电池电量',
            settlement: '沉降',
            strain: '应变',
            settlementRate: '沉降率',
            horizontalDisplacement: '水平位移',
            earthPressure: '土压力',
            waterLevel: '水位',
            temp: '温度',
            pm10: 'PM10',
            pm25: 'PM2.5',
            airPres: '气压',
            tsp: '总悬浮颗粒物',
            noise: '噪音',
            humi: '湿度',
            status: '状态'
        };
        return names[key] || key;
    }

    async saveDeviceConfig() {
        if (!this.currentEditingDevice) return;
        const configKey = this.getConfigKey(this.currentEditingDevice);
        if (!configKey) return;
        const originalConfig = this.deviceConfig[configKey];
        if (!originalConfig) {
            this.addLogEntry('error', '读取设备配置失败');
            this.closeModals();
            return;
        }
        const updatedConfig = { ...originalConfig };

        const codeInput = document.getElementById('config_code');
        const idInput = document.getElementById('config_id');
        if (codeInput) {
            const code = codeInput.value.trim();
            if (!code) {
                this.addLogEntry('error', '设备编码不能为空');
                return;
            }
            updatedConfig.code = code;
        }
        if (idInput) {
            const rawId = idInput.value.trim();
            if (!rawId) {
                this.addLogEntry('error', '设备ID不能为空');
                return;
            }
            updatedConfig.id = typeof originalConfig.id === 'number' && !Number.isNaN(Number(rawId))
                ? Number(rawId) : rawId;
        }

        for (const key of Object.keys(originalConfig)) {
            if (key === 'code' || key === 'id' || typeof originalConfig[key] !== 'object') continue;
            const minInput = document.getElementById(`min_${key}`);
            const maxInput = document.getElementById(`max_${key}`);
            if (!minInput || !maxInput) continue;
            const newMin = parseFloat(minInput.value);
            const newMax = parseFloat(maxInput.value);
            if (Number.isNaN(newMin) || Number.isNaN(newMax)) {
                this.addLogEntry('error', `参数 ${this.getParameterDisplayName(key)} 的最小值/最大值必须是数字`);
                return;
            }
            if (newMin > newMax) {
                this.addLogEntry('error', `参数 ${this.getParameterDisplayName(key)} 的最小值不能大于最大值`);
                return;
            }
            updatedConfig[key] = { min: newMin, max: newMax };
        }

        try {
            // 只提交当前设备配置，服务端执行选择性合并更新
            const response = await fetch('/api/config', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ [configKey]: updatedConfig })
            });
            const result = await response.json();
            if (response.ok && result.success) {
                this.deviceConfig = result.config || { ...this.deviceConfig, [configKey]: updatedConfig };
                this.addLogEntry('success', `设备 ${this.currentEditingDevice} 配置已保存`);
                this.closeModals();
            } else {
                this.addLogEntry('error', `保存配置失败: ${result.message || response.status}`);
            }
        } catch (error) {
            this.addLogEntry('error', `保存配置时发生错误: ${error.message}`);
        }
    }

    closeModals() {
        this.stopCraneLoop();
        document.querySelectorAll('.modal').forEach(modal => {
            modal.style.display = 'none';
        });
        this.currentEditingDevice = null;
        this.pendingDisconnectGroup = null;
    }

    addLogEntry(type, message, timestamp = new Date().toISOString()) {
        const logContainer = document.getElementById('logContent');
        const logEntry = document.createElement('div');
        logEntry.className = `log-entry ${type}`;
        const time = new Date(timestamp).toLocaleTimeString();
        logEntry.innerHTML = `
            <span class="timestamp">[${this.escapeAttr(time)}]</span>
            <span class="message">${this.escapeAttr(message)}</span>
        `;
        logContainer.appendChild(logEntry);
        if (this.autoScroll) {
            logContainer.scrollTop = logContainer.scrollHeight;
        }
        this.filterLogs();
    }

    filterLogs() {
        const logEntries = document.querySelectorAll('.log-entry');
        logEntries.forEach(entry => {
            const isSent = entry.classList.contains('sent');
            const isReceived = entry.classList.contains('received');
            const isError = entry.classList.contains('error');
            const isInfo = entry.classList.contains('info');
            const isSuccess = entry.classList.contains('success');

            let shouldShow = false;
            switch (this.logFilter) {
                case 'all':
                    shouldShow = true;
                    break;
                case 'sent':
                    shouldShow = isSent || isInfo;
                    break;
                case 'received':
                    shouldShow = isReceived || isError || isSuccess;
                    break;
                default:
                    shouldShow = true;
            }
            entry.classList.toggle('show', shouldShow);
        });
    }
}

document.addEventListener('DOMContentLoaded', () => {
    new TCPSimulator();
});