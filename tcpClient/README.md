# 建筑安全智能设备通信模拟平台（tcpClient）

基于 Node.js + Express + Socket.IO + Three.js 的设备通信模拟与塔吊 3D 控制工程，对应任务 2-1 ~ 2-4 与任务 3-1 ~ 3-2：

- **2-1**：Express 工程基础结构、静态页面、启动脚本与 `.gitignore`。
- **2-2**：8 类设备模拟数据生成器、配置读取/选择性更新/持久化、`/api/data/:deviceId` 接口。
- **2-3**：6 组 TCP 连接池、8 类设备状态管理、周期发送、断开连接组、Socket.IO 实时通信。
- **2-4**：可视化操作界面（连接状态、设备控制、配置弹窗、通信日志）。
- **3-1**：Three.js 塔吊 3D 独立控制页 `public/TreeTest.html`，支持旋转角度、前臂小车、吊钩高度滑块控制与重置。
- **3-2**：配置弹窗内嵌塔吊 3D 展示区，塔吊作业配置播放 600 帧（约 10 秒）动画，塔吊实时数据配置按末帧实时同步，修改表单参数即时重绘。

## 一、目录结构

```text
tcpClient/
├── package.json              # 项目配置、启动脚本与依赖
├── package-lock.json
├── .gitignore                # 忽略 node_modules、日志、IDE 配置等
├── server.js                 # Express + Socket.IO + TCP 连接池主程序
├── data-generators.js        # 8 类设备数据生成器
├── config-defaults.js        # 设备配置默认值（8 类）
├── device-config.json        # 持久化配置文件（运行后自动生成/更新）
├── public/
│   ├── index.html            # 主页面（含配置弹窗 3D 展示区）
│   ├── TreeTest.html         # 任务 3-1 塔吊 3D 独立控制页
│   ├── tdcfv2.glb            # 已切分的塔吊 GLB 模型（程序化生成）
│   ├── css/style.css         # 页面样式
│   ├── img/                  # logo.png、connect/disconnect.svg 与 6 类设备图标
│   └── js/
│       ├── app.js            # 前端 Socket.IO、界面交互与 3D 数据联动逻辑
│       ├── three.min.js      # Three.js r128
│       ├── OrbitControls.js
│       └── GLTFLoader.js
└── tools/
    ├── verify.js             # HTTP + TCP + Socket.IO 自动化联调脚本（66 项）
    ├── generate-assets.js    # 生成平台 SVG 图标
    ├── generate_crane_glb.py # 生成切分后的塔吊 GLB 模型 tdcfv2.glb
    └── generate_logo.py      # 生成 logo.png
```

> 说明：任务书提到的“设备通信模拟素材.zip”在当前机器未找到，因此按任务书图标规范补齐了 `logo.png` 与 14 个 SVG 图标；可通过 `node tools/generate-assets.js` 与 `python tools/generate_logo.py` 重新生成，如有原始素材包可直接覆盖 `public/img` 下同名文件。

## 二、快速启动

环境要求：Node.js 18+（本机验证使用 Node.js 22.23.2 / npm 10.9.8）。

```powershell
cd tcpClient
npm install
npm start          # 启动 http://localhost:3000
# 开发模式（自动重启）：npm run dev
```

浏览器访问：`http://localhost:3000/`。

可选环境变量：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `PORT` | `3000` | Express / Socket.IO 服务端口 |
| `TCP_SERVER_HOST` | `localhost` | 模拟设备连接的 TCP 目标服务器 |
| `TCP_SERVER_PORT` | `8888` | 模拟设备连接的 TCP 目标端口（任务书默认 8888） |
| `TCP_FRAMING` | `length` | `length`：4 字节大端长度头 + JSON；`newline`：JSON + `\n`（可对接换行分帧的服务端） |

## 三、设备与配置映射

设备编号即 `/api/data/:deviceId` 的 `deviceId`，也是 `toggle_device` 的 `deviceId`：

| ID | 设备类型 | 配置键 | 分组 group | 发送方式 | 默认 code / id |
| --- | --- | --- | --- | --- | --- |
| 1 | 塔机作业 | `towerCraneWork` | `tower_crane` | 单次发送 | `TowerCrane` / `TC1001` |
| 2 | 塔机实时数据 | `towerCraneRealTime` | `tower_crane` | 周期发送（3000ms） | `TowerCrane` / `TC1001` |
| 3 | 升降机作业 | `elevatorWork` | `elevator` | 单次发送 | `ee1` / `2001` |
| 4 | 升降机实时数据 | `elevatorRealTime` | `elevator` | 周期发送（3000ms） | `ee1` / `2001` |
| 5 | 高支模 | `highFormwork` | `high_formwork` | 单次发送 | `hfm1` / `3001` |
| 6 | 深基坑 | `deepFoundation` | `deep_foundation` | 单次发送 | `dfp1` / `4001` |
| 7 | 环境监测 | `environment` | `environment` | 单次发送 | `env1` / `10` |
| 8 | 喷淋设备 | `sprinkler` | `sprinkler` | 连接时发送一次状态，再点断开 | `pl1001` / `pl1001` |

每个配置项包含 `code`、`id` 以及各参数的 `{min,max}` 区间；设备数据在区间内随机生成。塔机/升降机作业数据的 `startTime` 为当前时间，`endTime` 在开始时间后 5~15 分钟内随机；实时数据包含当前 `monitorTime`，不含起止时间。

## 四、REST API

### 1. 配置接口

| 接口 | 方法 | 说明 |
| --- | --- | --- |
| `/api/config` | GET | 返回全部 8 类设备配置；支持 `?key=towerCraneWork` 或 `?keys=towerCraneWork,elevatorWork` 查询单个/多个 |
| `/api/config/:key` | GET | 查询单个配置；不存在返回 404 |
| `/api/config` | POST / PUT | 更新配置，支持整体更新或选择性更新；保存到 `device-config.json` |

选择性更新示例（只修改塔吊作业重量区间，其他配置与参数保持不变）：

```bash
curl -X POST http://localhost:3000/api/config \
  -H "Content-Type: application/json" \
  -d '{"towerCraneWork":{"weight":{"min":12,"max":13}}}'
```

多设备/部分参数更新：

```json
{
  "elevatorWork": { "id": 2002, "angleY": { "min": 0.2, "max": 0.3 } },
  "sprinkler": { "status": { "min": 1, "max": 1 } }
}
```

也兼容 `{ "key": "towerCraneWork", "config": { ... } }` 与 `{ "config": { ... } }` 写法。返回值：

```json
{ "success": true, "config": { "...": "..." }, "updated": ["towerCraneWork"] }
```

校验规则：`code`/`id` 不能为空；区间必须为数字且 `min <= max`；未知配置键或未知参数返回 400；JSON 格式错误返回 400。配置文件采用“写临时文件后重命名”方式保存，避免写入中断损坏配置。

### 2. 数据生成接口

```bash
curl http://localhost:3000/api/data/1
```

返回格式：

```json
{
  "code": "TowerCrane",
  "id": "TC1001",
  "properties": {
    "liftingPointHeight": 10.53,
    "liftingPointHeightUnload": 24.85,
    "liftingPointRadius": 16.42,
    "liftingPointRadiusUnload": 22.03,
    "startAngle": 327.41,
    "endAngle": 18.77,
    "maxPercent": 41.26,
    "maxWindSpeed": 3.28,
    "weight": 15.44,
    "minRadius": 16.92,
    "maxRadius": 23.14,
    "minHeight": 9.48,
    "maxHeight": 27.12,
    "startTime": "2026-12-28 17:43:26",
    "endTime": "2026-12-28 17:51:26"
  }
}
```

`deviceId` 仅支持 1~8，其他值返回 404 `{ "error": "未知设备", "message": "设备编号仅支持 1~8" }`。每次调用实时读取 `device-config.json`，因此配置修改后下一次生成即生效。

### 3. 健康检查

`GET /api/health` 返回 `{ "status": "ok", "port": 3000, "tcpTarget": "localhost:8888", "framing": "length" }`。

## 五、Socket.IO 通信协议

服务端地址同 HTTP 服务（`http://localhost:3000`），Apifox 新建 Socket.IO 接口即可测试；页面端通过 `/socket.io/socket.io.js` 引入客户端。

### 服务端 → 客户端

| 事件 | 触发时机 | 数据格式 |
| --- | --- | --- |
| `initial_status` | 客户端连接后延迟 1 秒发送初始状态 | `{ connectionStatus: { [group]: boolean }, deviceStatus: { [deviceId]: { type, group, running } } }` |
| `connection_status` | 连接组连接/断开 | `{ group, connected }` |
| `device_status_changed` | 设备运行状态变化 | `{ deviceId, running }` |
| `data_sent` | 单次或周期发送成功 | `{ deviceId, data, timestamp }` |
| `server_response` | 收到 TCP 服务端响应 | `{ group, message }` |
| `error` | 操作失败（设备/连接组不存在、连接失败等） | `{ message }` |

### 客户端 → 服务端

| 事件 | 数据格式 | 说明 |
| --- | --- | --- |
| `toggle_device` | `{ "deviceId": 1 }` | 周期设备（2、4）：启动/停止定时发送（停止时保留 TCP 连接）；单次设备（1、3、5、6、7）：每次点击发送一次数据；喷淋设备（8）：未连接则建立连接并发送一次状态数据，已连接则断开 |
| `disconnect_group` | `{ "group": "tower_crane" }` | 断开指定连接组，停止组内所有运行设备并同步状态 |

### TCP 连接管理

- 6 个连接组：`tower_crane`、`elevator`、`high_formwork`、`deep_foundation`、`environment`、`sprinkler`，同一组共用一条 TCP 连接（塔吊 1/2 共用 `tower_crane`，升降机 3/4 共用 `elevator`）。
- 默认分帧格式：4 字节大端有符号长度（`writeInt32BE`）+ UTF-8 JSON 字节流；入站响应同样支持长度分帧解析，若服务端返回普通文本则按原始文本展示。
- 连接异常处理：连接失败通过 `error` 事件反馈；远端关闭或调用 `disconnect_group` 后，连接状态与组内设备运行状态自动复位并广播前端。
- 周期发送默认 3000ms，启动时先立即发送一次，便于界面即时看到数据。

## 六、操作界面说明

- 左侧“连接状态”：6 个设备组卡片，未连接为灰色、已连接为绿色并出现“断开连接”按钮；点击后弹出确认框，确认即发送 `disconnect_group`。
- 右侧“设备控制”：8 个设备按钮显示设备名称与当前状态；周期设备显示“运行中，点击停止/已停止，点击启动”，喷淋设备显示“已连接，点击断开/未连接，点击连接”；点击“编辑”打开参数配置弹窗。
- 配置弹窗：可编辑 `code`、`id` 及每个参数的最小值/最大值，保存前前端校验数字与 `min<=max`，通过 `POST /api/config` 只提交当前设备配置（服务端选择性合并保存）。
- 底部“通信日志”：实时显示发送数据、服务器响应及系统操作；支持筛选（全部/仅发送/仅接收）、清空日志、自动滚动开关。

## 七、任务 3 Web3D 实现说明

### 1. 依赖与模型

- 前端依赖已放入 `public/js/`：`three.min.js`（Three.js r128）、`OrbitControls.js`、`GLTFLoader.js`，页面通过 `<script src="js/three.min.js">` 等直接引入。
- 已切分模型为 `public/tdcfv2.glb`，组件树按任务书约定：
  - 主部件：`Plane002`（塔身主体，绕 Y 轴旋转）
  - 前臂小车：`Plane002_Material_#44_0001`
  - 吊钩：`Plane002_Material_#44_0002`
  - 吊线：`Plane002_Material_#44_0003`
- 课程原始“3d塔吊模型.zip”“Three.js依赖库.zip”在当前机器未找到：Three.js 依赖从 npm `three@0.128.0` 提取，塔吊模型由 `tools/generate_crane_glb.py` 按相同组件树、尺寸和坐标体系程序化生成（`python tools/generate_crane_glb.py` 可重新生成）。如后续获取到课程原始 `tdcfv2.glb`，直接覆盖 `public/tdcfv2.glb` 即可，3D 常量若不一致需按实际模型微调。

### 2. 独立控制页 `public/TreeTest.html`

启动 `npm start` 后访问 `http://localhost:3000/TreeTest.html`。

- 场景：浅灰背景、`PerspectiveCamera(75, width/height, 0.1, 5000)`、环境光 + 方向光双光源、`OrbitControls` 阻尼。
- 底部控制面板：
  - 旋转角度：`-180 ~ 180`（默认 `-90`），绕修正点 `(0, -14, 14)` 旋转塔身 `Plane002`；通过 offset 向量绕 Y 轴旋转后再叠加修正点，解决模型中心点不在旋转轴上的错位问题。
  - 小车位置：`-3800 ~ 3000`（默认 `0`），修改 `trolley.position.x`。
  - 吊钩高度：`-4500 ~ 1600`（默认 `0`），吊钩 `y = hookHeight + 100`（避免穿模），吊线缩放按吊臂下沿锚点 `JIB_ANCHOR_Y = 2900` 计算：`ropeLength = max(20, 2900 - hookY)`，`rope.scale.y = ropeLength / originalHeight`，并同步 `rope.position.y` 保持顶端固定。
  - “重置所有”按钮恢复三个默认值。

### 3. 配置弹窗 3D 联动（`public/index.html` + `public/js/app.js`）

- 页面加载时 `init3D()` 预加载场景、相机（`PerspectiveCamera(75, 550/500, 0.1, 5000)`，位置 `(-40, 30, 60)`，目标 `(0, 2, 8)`）、渲染器（550×500、像素比上限 2）、光源与模型。
- 打开配置弹窗 `showConfigModal(deviceId, deviceType)` 时：
  - 仅设备 `1`（塔吊作业）、`2`（塔吊实时数据）在右侧 `#modalSidebar` 插入标题与 `renderer.domElement`，其他设备不展示 3D。
  - 每次打开先 `stopCraneLoop()`，避免重复打开导致多个 `requestAnimationFrame` 循环叠加。
  - 设备 1：取各参数 `(min + max) / 2`，`animationFrame = 0`，播放 600 帧动画（约 10 秒，按 60Hz 估算），角度/半径/高度在起吊值与卸载值之间线性插值。
  - 设备 2：取 `height`、`amplitude`、`rotation` 的 `(min + max) / 2`，`animationFrame = 600`，直接渲染末帧姿态。
- 数据映射：
  - 角度 → 弧度：`degreesToRadians`
  - 小车：`mapTrolleyPosition`，`0 ~ 50m → -3400 ~ 3400`
  - 吊钩：`mapHookHeight`，`0 ~ 60m → -4600 ~ 1600`
- 表单联动：`document` 上监听 `input` 事件，若当前编辑设备为 1 且修改的是起吊/卸载高度、起吊/卸载半径、起始/结束角度，则重算平均值并把 `animationFrame` 归零重播；若为设备 2 且修改 `rotation`/`height`/`amplitude`，则重算对应平均值并跳到第 600 帧实时更新。
- 关闭弹窗：`closeModals()` 调用 `stopCraneLoop()` 置 `showTC = false` 并取消动画帧，避免隐藏后继续消耗资源；再次打开时重新 `startCraneLoop()`。

## 八、测试与验证

```powershell
cd tcpClient
npm test
```

`tools/verify.js` 会启动临时的 4 字节长度分帧 Mock TCP 服务（默认 `18888`）与应用实例（默认 `13000`），覆盖：

- 首页、CSS/JS、Socket.IO 客户端脚本、Logo PNG、设备 SVG 静态资源；
- 配置整体/单个/多个查询、单设备/多设备/参数级选择性更新、持久化到文件、非法区间/未知键/未知参数/空补丁/非法 JSON 校验、恢复配置；
- `/api/data/1` ~ `/api/data/8` 字段完整性、区间约束、整数/两位小数约束、作业时间 5~15 分钟、非法设备 404；
- Socket.IO `initial_status`、设备 1 单次发送及二次发送、设备 2 周期发送/停止、设备 8 连接发送/断开、设备 7 环境组断开、设备 3 升降机组断开、非法设备/非法连接组错误、远端 TCP 主动断开后的状态同步、塔吊组断开；
- 验证 TCP 实际收到正确的 JSON 帧，以及客户端能解析服务端回发的长度分帧 ACK。

本次验证结果：**66/66 通过**（日志见测试输出）。另使用 Puppeteer + Edge 无头浏览器完成 3D 页面验收 **22/22 通过**：覆盖 `TreeTest.html` 模型加载、三个滑块驱动与重置、配置弹窗 3D 挂载/关闭清理、设备 1 动画播放、设备 2 末帧数据同步、表单修改重绘，并确认控制台无运行时错误；首页 6 个连接卡片、8 个设备控制按钮和 Socket.IO 连接日志显示正常。验收截图未随源码包提供。

## 九、Git 代码托管

项目已提供 `.gitignore`（忽略 `node_modules/`、日志、`.env`、IDE 配置、缓存与临时文件等）。如需托管到 CodeArts：

```bash
cd tcpClient
git init
git add .
git commit -m "feat: 完成任务2、任务3 设备通信模拟与塔吊3D控制"
git remote add origin <CodeArts 仓库地址>
git push -u origin master
```

## 十、说明与后续衔接

- 本工程默认按任务书要求连接 `localhost:8888` 并以 4 字节长度头发送；若要与本任务书其他任务的 Spring Boot Netty 服务（端口 9099、换行分帧）联调，可设置环境变量：`TCP_SERVER_PORT=9099`、`TCP_FRAMING=newline` 后启动。
- 配置文件 `device-config.json` 保存在项目根目录，修改后即时生效；删除该文件后重启会恢复默认配置。
- 未提供原始“设备通信模拟素材.zip”，图标为按规范生成；如后续获取到素材，仅替换 `public/img` 下同名文件即可，无需改代码。
- 未提供课程原始塔吊 GLB，当前 `public/tdcfv2.glb` 为程序化生成；如替换为课程原始 `tdcfv2.glb`，需实际打开 `TreeTest.html` 与两个塔吊配置弹窗确认模型朝向、旋转修正点 `(0, -14, 14)`、吊绳锚点 `JIB_ANCHOR_Y = 2900` 与原始高度是否匹配，必要时微调 `public/js/app.js` 顶部常量与 `public/TreeTest.html` 中的同名字段。