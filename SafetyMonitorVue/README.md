# SafetyMonitorVue —— 建筑安全智能监控平台前端

基于 Vue 3 + Vite + Element Plus + Vuex + Vue Router + ECharts + Tailwind CSS 的独立前端工程，覆盖任务书全部前端任务，并内置可离线演示的 Mock 数据层。

## 已实现页面

| 任务 | 页面 | 路由 | 主要内容 |
| --- | --- | --- | --- |
| 任务 1 | 登录页 | `/login` | 左右分栏品牌视觉、账号/密码校验、记住账号、密码显隐、演示账号填入、登录跳转与路由守卫 |
| 任务 2 | 首页数据看板 | `/home` | 顶部导航下拉（施工场地 / 施工设备 / 施工环境 / 设备管理 / 监测配置）、KPI 条、现场总览地图、环境实时 6 项、隐患类型柱状图、设备在线统计、喷淋记录、实时报警列表 |
| 任务 3-1 | 设备类型管理 | `/equipmentType` | 递归设备类型树（搜索 / 展开收起 / 选中回填）+ 右侧表单、必填校验、子节点与根节点删除保护 |
| 任务 3-2 | 设备位置管理 | `/equipmentLocation` | 递归位置树 + 右侧表单，删除保护拦截“存在子位置”与“位置下已绑定设备” |
| 任务 3-3 | 设备管理 | `/equipmentAssets` | 类型树筛选、关键词搜索、设备表格、启用开关、新增/编辑弹窗（塔吊/升降机动态扩展参数）、安装位置树选择、对接配置弹窗、删除 |
| 任务 4-1 | 设备监测点管理 | `/deviceMonitoringPoint` | 按监测点类型、所属设备、监测点名称组合筛选；监测点列表分页；新增/编辑弹窗（基本信息、位置信息、预警信息、喷淋信息）；监测类型-子类型-设备数据参数三级联动；删除 |
| 任务 4-2 | 环境监测管理 | `/environmentMonitoring` | 左侧环境监测点列表，右侧报警阈值配置表单（预警上下限、报警上下限、设备数据编码、单位），选中联动、必填校验、还原与保存 |
| 任务 5-1 | 环境实时监测 | `/environmentalMonitoring` | 3 列网格 8 个面板：24 小时空气质量双折线、实时数据 6 卡、历史空气质量环形图、噪声面积图、TSP/PM10/PM2.5 三仪表盘、喷淋启停记录、近一周温度双折线、近 7 日 AQI 分级柱状图；10 秒自动刷新 |
| 任务 5-2 | 环境监测历史数据 | `/environmentalHistoryData` | 监测点名称 + 时间范围组合查询、分页浏览、超限值红色加粗并带“超限”标识、日期倒挂校验、空状态 |
| 任务 5-3 | 喷淋任务 | `/environmentalSprayingTask` | 按计划名称、启停状态筛选；任务分页列表；新增/编辑弹窗 7 项必填校验、datetime-local 与后端时间格式互转；删除 |
| 任务 5-4 | 自动喷淋记录 | `/environmentalSprayingRecord` | 按操作类型、设备名称、时间范围筛选；启动绿色 / 停止红色状态标识；分页浏览 |
| 任务 5-5 | 环境监测报警记录 | `/environmentalAlarmRecord` | 按监测类型、报警时间、处理状态筛选（固定 `monitorAlertType=4`）；未处理黄色 / 已处理绿色标签；处理弹窗（处理人、处理内容、处理总结）必填校验、回填与提交；待处理数量统计 |
| 任务 6-1 | 机械设备总览 | `/equipmentOverview` | 左侧 5 项设备类型导航（总览 / 塔吊 / 升降机 / 深基坑 / 高支模）+ 右侧动态组件切换；自绘项目平面图与设备图标定位、悬浮提示；今日在线 / 报警 / 预警统计与 8 台设备实时运行列表；30 秒自动刷新 |
| 任务 6-2 | 塔机监测分析 | `/equipmentTowerCraneMnt` | 左中右三栏：设备预警 / 报警统计与 7 日 / 30 日报警趋势；多台塔吊切换、塔机示意、设备信息、今日运行状态、回转角度仪表盘、6 项实时工作数据；实时力矩与实时吊重折线图；10 秒自动刷新 |
| 任务 6-3 | 升降机监测分析 | `/equipmentLiftMnt` | 左中右三栏：报警统计与趋势、8 项设备参数；多台升降机切换、升降机示意与 5 张实时数据浮卡、方向 / 门锁 / 运行状态判定；实时速度、载重、高度面积图；10 秒自动刷新 |
| 任务 6-4 | 高支模监测分析 | `/equipmentHighFormworkMnt` | 三栏监控：左侧今日 / 累计预警报警统计、实时监测数据与沉降数据表；中间高支模 3D 场景（Three.js 立柱 / 横梁 / 顶部模板、预警报警着色、CSS2D 监测标签、重置视角）、多设备切换与图例；右侧一周预警报警趋势、累计报警类型占比；10 秒自动刷新 |
| 任务 6-5 | 深基坑监测分析 | `/equipmentDeepExcavationMnt` | 三栏监控：实时监测数据与沉降数据表；深基坑 3D 场景（四周网格围护墙、格栅支撑、基坑底板、周边地面、监测标签）、多设备切换；一周预警报警趋势与累计报警类型占比；10 秒自动刷新 |
| 任务 6-6 | 设备上下线记录 | `/equipmentOnOfflineRecord` | 设备名称、设备 ID、监测时间范围组合筛选；设备上下线分页表格（序号、设备名称、设备编号、设备类型、监测时间、在线 / 离线 / 维护中状态胶囊）；搜索、重置、上下页与页码跳转 |
| 任务 6-7 | 设备报警记录 | `/equipmentAlarmRecord` | 报警类型（监测点 / 塔吊 / 升降机）、报警时间、设备名称、处理状态组合筛选；11 列报警分页表格；未处理 / 已处理状态与操作按钮；处理报警弹窗（处理人、处理内容、处理总结）必填校验、错误清除与提交后刷新 |
| 任务 7-1 | 现场监控 | `/videoSurveillance` | 左侧 12 路摄像头列表（搜索、在线 / 离线标识、位置与推流码），右侧 `FlvLivePlayer` 动态网格（1 路单屏 / 2 路双栏 / 3~4 路 2×2）、每页最多 4 路分组轮播、hls.js 播放 `${VITE_HLS_BASE_URL}/hls/{推流码}/index.m3u8`、M3U8 解析自动播放、网络 / 媒体错误自动恢复、无流降级提示与重新连接、单路全屏及左侧点击定位全屏 |
| 任务 7-2 | 风险识别设置 | `/videoManagement` | 设备名称 / 设备编号筛选、7 列监控设备分页表格（10 条 / 页）、推流码展示；编辑弹窗只读设备名称与编码，可修改推流码、AI 识别类别多选标签（追加 / 移除，至少 1 项）、设备状态与启用 AI 识别单选；内联校验、保存后按原筛选和页码刷新 |
| 任务 7-3 | AI风险识别与处理 | `/videoAIHazardIdentification` | 设备编号、报警类型（6 类）、起止日期筛选（开始不晚于结束）；10 列报警分页表格，报警类型红底标签、待处理显示“处理”；详情弹窗展示设备 / 报警信息与 AI 抓拍图像（SVG 快照，加载失败有占位）；处置弹窗处理人 / 处理内容必填校验，提交后写处理时间与处理状态并保持筛选刷新 |

## 技术栈

- Vue 3.5（业务页面统一使用 `<script setup>` 组合式 API）
- Vite 5 + `@vitejs/plugin-vue`
- Vue Router 4、Vuex 4
- Element Plus 2.9（弹窗、表单、消息提示、加载指令）
- ECharts 5.5
- hls.js 1.5.17（7-1 多路 HLS 视频流播放与错误恢复）
- Three.js 0.169（6-4 高支模 / 6-5 深基坑 3D 场景、OrbitControls、CSS2DRenderer）
- Axios 1.7
- Tailwind CSS 3.4 + PostCSS + Autoprefixer

## 目录结构

```text
SafetyMonitorVue/
├── index.html
├── package.json
├── vite.config.js
├── tailwind.config.js
├── postcss.config.js
├── public/
│   └── favicon.svg
├── src/
│   ├── main.js
│   ├── App.vue
│   ├── styles.css                 全局基础样式与 Element Plus 覆盖
│   ├── styles/
│   │   └── pages.css              业务页通用样式（筛选卡、表格、分页、弹窗、标签等）
│   ├── api/
│   │   ├── login.js               登录接口
│   │   ├── dashboard.js           首页看板接口
│   │   ├── category.js            设备类型树查询/保存/删除
│   │   ├── location.js            设备位置树查询/保存/删除
│   │   ├── param.js               设备列表/保存/删除
│   │   ├── deviceMntPoint.js      设备监测点列表/设备列表/保存/删除
│   │   ├── environmentMntPoint.js 环境监测点列表/阈值更新
│   │   ├── environmentMnt.js      环境实时、历史数据、喷淋任务/记录、报警记录接口及图表数据格式化函数
│   │   ├── equipment.js           机械设备总览、设备上下线记录、监测报警记录接口
│   │   ├── highFAndDeepE.js       高支模 / 深基坑列表、监测数据、报警数据接口
│   │   ├── towerCrane.js          塔机列表、报警、设备信息、今日工作状态、实时数据接口
│   │   ├── lift.js                升降机列表、报警、设备信息、实时数据接口
│   │   └── video.js               摄像头列表 / 修改、AI 报警分页 / 处置接口
│   ├── assets/img/                logo、头像、首页图、设备图标 SVG
│   ├── components/
│   │   ├── equipment/             6-1 五个设备类型子组件、共享总览面板 EquipmentOverviewPanel.vue、平面图 SitePlan.vue；6-4 / 6-5 共享 3D 舞台 MonitorModelStage.vue、数据表 MonitorDataTables.vue、报警图表 MonitorAlarmCharts.vue
│   │   ├── MainPage.vue           业务页共用外壳（侧边栏 21 项导航，含“施工场地”分组，顶部栏、用户退出）
│   │   ├── DataPager.vue          通用分页组件（总条数、页码算法、上下页）
│   │   ├── FlvLivePlayer.vue      7-1 多路 HLS 播放器（动态网格、分组轮播、全屏、错误降级）
│   │   └── TreeItem.vue           递归树节点组件
│   ├── constants/
│   │   └── monitorTypes.js        监测点类型/子类型联动字典及中文转换
│   ├── mock/
│   │   ├── data.js                Mock 种子数据（含 6-1 补充监测设备、6-4~6-7 高支模/深基坑/上下线/设备报警、12 台摄像头与 24 条 AI 报警）
│   │   └── index.js               本地 Mock 路由与数据持久化（含 /camera/*、/aiAlert/* 处理与校验）
│   ├── router/index.js            路由与登录守卫
│   ├── store/index.js             Vuex：token、user
│   ├── utils/
│   │   ├── request.js             Axios 实例、Admin-Token 注入、Mock 适配器、错误处理
│   │   ├── monitorData.js         监测项中文名、预警/报警阈值与状态判定
│   │   └── monitorModels.js       高支模 / 深基坑结构规格与监测点布局
│   └── views/
│       ├── Login.vue
│       ├── Home.vue
│       ├── DeviceCategoryMng.vue
│       ├── DeviceLocationMng.vue
│       ├── DeviceParamMng.vue
│       ├── DeviceMonitoringPointMng.vue
│       ├── EnvironmentMonitoringMng.vue
│       ├── EnvironmentalMonitoring.vue
│       ├── EnvironmentalHistoryData.vue
│       ├── EnvironmentalSprayingTask.vue
│       ├── EnvironmentalSprayingRecord.vue
│       ├── EnvironmentalAlarmRecord.vue
│       ├── EquipmentOverview.vue
│       ├── EquipmentTowerCraneMnt.vue
│       ├── EquipmentLiftMnt.vue
│       ├── EquipmentHighFormworkMnt.vue
│       ├── EquipmentDeepExcavationMnt.vue
│       ├── EquipmentOnOfflineRecord.vue
│       ├── EquipmentAlarmRecord.vue
│       ├── VideoSurveillance.vue          7-1 现场监控
│       ├── VideoManagement.vue            7-2 风险识别设置
│       └── VideoAIHazardIdentification.vue 7-3 AI风险识别与处理
└── tests/
    ├── verify-ui.cjs              登录/首页/设备三页端到端验收脚本
    ├── verify-env-module.cjs      监测配置与施工环境 7 页端到端验收脚本
    ├── verify-equip-module.cjs    施工设备 6-1 ~ 6-3 端到端验收脚本
    ├── verify-equip-extra.cjs     施工设备 6-4 ~ 6-7 端到端验收脚本
    └── verify-video-module.cjs    施工场地 7-1 ~ 7-3 端到端验收脚本
```

## 快速开始

```powershell
cd SafetyMonitorVue
npm install
npm run dev
```

默认访问 `http://127.0.0.1:5180`。

```powershell
npm run build     # 生产构建，产物输出到 dist/
npm run preview   # 本地预览 dist/
```

### 演示账号（Mock 模式）

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| `admin` | `qst123456` | 项目管理员 |
| `safety` | `123456` | 安全员 |

登录成功后 `localStorage.token` 保存 `adminToken`，所有请求经拦截器在请求头携带 `Admin-Token`。未登录访问任意业务路由会被全局守卫重定向到 `/login?redirect=...`；已登录访问 `/login` 会跳回 `/home`。

## Mock 模式与真实后端切换

默认 `VITE_USE_MOCK !== 'false'`，Axios 使用自定义 `adapter` 调用 `src/mock/index.js`，不依赖后端即可完整演示。Mock 数据持久化在 `localStorage` 的 `safety_monitor_mock_db_v1` 键中，退出登录时会调用 `resetMockDb()` 恢复初始数据，便于反复验收。

Mock 种子数据包含：设备类型 7 类、设备位置若干、设备 6 台、设备监测点 24 条、环境监测点 9 个、环境历史数据 30 条（5 天 × 6 个点位，含超限样例）、喷淋任务 12 条、喷淋记录 26 条、环境报警记录 18 条（9 条未处理 / 9 条已处理）、设备上下线记录 26 条（12-26 至 12-28，10 / 8 / 8 条，含在线 / 离线 / 维护中）、设备报警记录 18 条（监测点报警 8 / 塔吊报警 5 / 升降机报警 5，其中未处理 8 条）。为 6-1 另外补充 4 台监测设备，单独存放在 `seedOverviewAssets` 中，不改动原设备管理列表的 6 台数据；机械设备总览合并去重后共展示 8 台监测设备（在线 7 台、离线 1 台），其中高支模 2 台（1# 在线、2# 离线）、深基坑 2 台（1# / 2# 在线）。高支模 / 深基坑监测值由 Mock 按当前时间动态生成并在最新值上叠加轻微周期波动，沉降历史取最近 10 条；塔机 / 升降机报警趋势、今日工作状态与实时数据由 Mock 按当前时间动态生成。环境实时数据、24 小时曲线、近 7 日温度与 AQI 由 Mock 按当前日期动态生成。施工场地模块包含 12 台监控摄像头（C-001 ~ C-012，10 台在线 / 2 台离线，字段含设备名称、位置、推流码 `wvpOpenUrl`、AI 识别类别 `aiMonitorType`、设备状态 `status`、启用标识 `isEnable`）和 24 条 AI 报警（类型 1 ~ 6，今日 10 条按时间倒序覆盖 6 类，前 10 条中 4 条未处理 / 6 条已处理，抓拍图为内联 SVG 快照，无需外部图片服务）。

如需对接真实后端，在项目根目录新建 `.env.local`：

```dotenv
VITE_USE_MOCK=false
VITE_API_BASE_URL=
VITE_API_TARGET=http://127.0.0.1:8080
VITE_HLS_BASE_URL=http://192.168.69.94:8068/hls
```

`VITE_HLS_BASE_URL` 为 HLS 拉流基址，默认 `http://192.168.69.94:8068/hls`（对应 nginx 代理的视频流服务器）；实际播放地址为 `${VITE_HLS_BASE_URL}/${wvpOpenUrl || 'test1'}/index.m3u8`，摄像头 `wvpOpenUrl` 若为完整 `http(s)` 地址则直接使用。

接口契约（Mock 与真实后端保持一致，统一返回 `{ code, msg, data }`，分页列表 `data` 为 `{ records, total, page, limit }`）：

| 接口 | 方法 | 说明 |
| --- | --- | --- |
| `/login` | POST | 登录，返回 `{ adminToken, user }` |
| `/dashboard/selectDashboardData` | POST | 首页看板数据 |
| `/equipmentType/queryTreeList`、`/save`、`/delete` | POST | 设备类型树查询、保存、删除 |
| `/equipmentLocation/queryTreeList`、`/save`、`/delete` | POST | 设备位置树查询、保存、删除 |
| `/equipmentAssets/list`、`/save`、`/delete` | POST | 设备列表、保存（含启用开关与对接配置）、删除 |
| `/equipmentMonitorPoint/list` | POST | 设备监测点分页列表，支持 `page`、`limit`、`monitorType`、`pointName` |
| `/equipmentMonitorPoint/saveOrUpdate` | POST | 设备监测点新增/修改 |
| `/equipmentMonitorPoint/delete` | POST | 删除设备监测点，参数 `{ id }` |
| `/environmentMonitorPoint/list` | POST | 环境监测点列表（9 个点位） |
| `/environmentMonitorPoint/update` | POST | 更新环境监测点阈值与数据标识 |
| `/environmentValue/getEnvironmentInfo` | POST | 环境实时监测聚合数据：实时值、24h 曲线、历史分布、喷淋记录等 |
| `/environmentValue/list` | POST | 环境历史数据分页查询，支持 `monitorPointName`、`startTime`、`endTime` |
| `/spraySystem/taskList`、`/update`、`/delete` | POST | 喷淋任务分页查询、保存、删除 |
| `/spraySystem/list` | POST | 喷淋记录分页查询，支持 `operationType`、`assetName`、`startTime`、`endTime` |
| `/monitorPointAlert/selectPage` | POST | 报警记录分页查询，支持 `monitorAlertType`、`alertType`、`handleState`、`startTime`、`endTime`、`assetName`；环境监测报警固定传 `monitorAlertType=4`，设备报警记录复用同一接口查询设备类报警 |
| `/monitorPointAlert/update` | POST | 提交报警处理信息：`id`、`handleBy`、`handleMeasures`、`handleConclu`、`handleState` |
| `/equipmentOffline/selectPage` | POST | 设备上下线记录分页查询，支持 `page`、`limit`、`equipmentName`、`equipmentId`、`startTime`、`endTime` |
| `/equipmentOverview/selectAllEquipData` | POST | 机械设备总览聚合：在线 / 总数、报警 / 预警统计、全部监测设备列表 |
| `/equipmentOverview/selectEquipDataByType` | POST | 按设备类型 `id`（145 塔吊 / 115 升降机 / 148 深基坑 / 147 高支模）查询总览数据 |
| `/equipmentAssets/get/:id` | POST | 查询单台设备档案与 `extraParams` 扩展参数 |
| `/tower/selectAllTower` | POST | 查询全部塔吊列表（含状态标识） |
| `/tower/getTowerAlarmInfo/:assetId` | POST | 塔吊当日 / 累计预警报警统计及近 30 日趋势 |
| `/tower/getTowerWorkInfo/:assetId` | POST | 塔吊今日工作状态：工作时长、吊次、吊重、报警、功效 |
| `/tower/getData/:assetId` | POST | 塔吊近 7 条实时工作数据（吊重、幅度、倾度、风速、高度、力矩、回转） |
| `/elevator/selectAllElevator` | POST | 查询全部升降机列表（含状态标识） |
| `/elevator/getElevatorAlarmInfo/:assetId` | POST | 升降机当日 / 累计预警报警统计及近 30 日趋势 |
| `/elevator/getData/:assetId` | POST | 升降机近 7 条实时数据（重量、高度、速度、倾斜度、人数、方向、门锁） |
| `/hfAndDfp/hfList` | POST | 高支模设备列表（`assetId`、`assetName` 等） |
| `/hfAndDfp/dfpList` | POST | 深基坑设备列表（`assetId`、`assetName` 等） |
| `/hfAndDfp/monitor/:assetId` | POST | 高支模 / 深基坑监测数据：按监测项中文名分组，每组数组第 0 条为最新值，含 `monitorData`、`unit`、`monitorTime`、`location`、`monitorPointName` |
| `/hfAndDfp/alarm/:assetId` | POST | 高支模 / 深基坑报警统计：`alarmCountList`、`warnCountList`（近 7 日按日期）、`alarmTypeList`（类型占比） |
| `/camera/list` | POST | 摄像头列表：不传 `page` / `limit` 返回全部（7-1 现场监控）；传分页参数时返回 `{ records, total, page, limit }`，支持 `assetName`、`assetCode` 模糊筛选（7-2 风险识别设置） |
| `/camera/update` | POST | 更新监控设备：`id`、`wvpOpenUrl`（非空、不含斜杠、不可与其他设备重复）、`aiMonitorType`（逗号分隔类别编号，非空）、`status`、`isEnable` |
| `/aiAlert/selectPage` | POST | AI 报警分页查询，支持 `assetCode`、`alertType`、`startTime`、`endTime`，按报警时间倒序 |
| `/aiAlert/update` | POST | 处置 AI 报警：`id`、`handleBy`、`handleContent` 必填，服务端写入 `handleTime` 与 `handleState='1'` |

> Vite 代理对与页面路由同名的路径（如 `/login`、`/equipmentType`、`/equipmentAssets` 等）做了处理：浏览器直接打开/刷新页面（GET 且 `Accept: text/html`）回退到 `/index.html`，只有 XHR/fetch 接口请求才转发到真实后端。
>
> 页面路由 `/environmentMonitoring` 对应 4-2 环境监测管理，`/environmentalMonitoring` 对应 5-1 环境实时监测，两者拼写接近，联调时注意区分。

## 关键实现说明

- **上下分栏与左右分栏**：4-1 采用“筛选区 + 表格 + 分页”结构；4-2 左侧固定宽度环境监测点列表、右侧自适应配置表单，点击左侧条目通过 `Object.assign` 实时同步表单，保存后保持选中并回显新阈值。
- **监测参数动态配置**：4-1 内置 6 类监测点类型与 38 个子类型字典；选择子类型后自动带出 `deviceCode`（如 PM2.5 → `pm25`），选择“是否关联喷淋系统=是”后才启用启动/关闭喷淋阈值输入。
- **通用分页组件 `DataPager.vue`**：总页数不大于 7 时全部展示，否则展示首尾页、当前页附近页码与省略号；4-1、5-2、5-3、5-4、5-5 共用，切换筛选条件自动回到第 1 页，删除当前页最后一条自动回退上一页。
- **ECharts 多图表管理**：5-1 统一维护图表实例表，8 个图表（折线、面积、环形、仪表盘、柱状）按容器 key 初始化；监听窗口 `resize`，`onBeforeUnmount` 时清理 10 秒定时器、解绑监听并 `dispose`，避免路由切换后重复初始化或内存泄漏。
- **时间序列格式化**：`environmentMnt.js` 中 `formatFixedAirQualityData`、`formatNoiseData` 按固定时间点 12/15/18/21/00/03/06/09 时提取 `avgValue`，缺数据补 0；`formatTemperatureData`、`formatWeeklyAirQualityData` 按本地日期去重并补足 7 天，保证图表横轴顺序稳定。
- **时间格式与校验**：5-3 弹窗内 `datetime-local` 回填时由 `YYYY-MM-DD HH:mm:ss` 转为 `YYYY-MM-DDTHH:mm`，保存时转回并补秒；5-3、5-5 均实现手动必填校验，用户开始修改字段后即时清除上一轮内联错误提示。
- **报警与喷淋状态约定**：`alarmType` 为 `'1'` 表示报警、`'0'` 表示预警；`handleState` 为 `'0'` 未处理、`'1'` 已处理；`operationType` 与 `isEnable` 为 `'0'` 启动 / 其余为停止；喷淋周期单位为 `MINUTES/HOURS/DAYS/WEEKS/MONTHS`，页面展示时转为中文。
- **视觉统一**：7 个新页面复用 `src/styles/pages.css` 的深蓝浅色业务样式，不额外引入 Tailwind 类堆砌；任务书中缺失的位图图标统一替换为内联 SVG。
- **设备动态扩展参数**：选择塔吊类型（`typeId=145`）显示 6 项塔吊参数；选择升降机类型（`typeId=115`）显示 6 项升降机参数；编辑时自动回填。
- **越权/误删保护**：删除类型、位置、监测点前均有确认；删除类型时若存在子类型、删除位置时若存在子位置或已绑定设备由接口拦截并提示。
- **退出登录**：调用 `logout()`、清空 Vuex 与 `localStorage.token`、重置 Mock 数据并跳转 `/login`。
- **动态组件切换（6-1）**：父页面 `EquipmentOverview.vue` 维护 `type`（5 总览 / 1 塔吊 / 2 升降机 / 3 深基坑 / 4 高支模），通过 `componentMap` 计算 `currentComponent` 并 `<component :is="currentComponent" :key="type">` 切换；五个子组件仅传入 `apiTypeId` 与 `categoryLabel`，共用 `EquipmentOverviewPanel.vue` 与 `SitePlan.vue`，避免重复实现。
- **平面图标定位（6-1）**：`SitePlan.vue` 兼容两类 `planeCoordinatePc` 坐标：`-50 ~ 50` 相对坐标映射到画布 `10% ~ 90%`，`900×620` 像素坐标按比例换算并钳制在安全范围；塔机 / 升降机 / 高支模 / 深基坑分别以不同颜色图标区分，带悬浮提示与点击跳转，点击塔机或升降机图标进入 6-2 / 6-3 并携带 `assetId`。
- **塔机监测分析（6-2）**：`EquipmentTowerCraneMnt.vue` 左列展示报警统计、7 日 / 30 日双折线报警趋势与 8 项设备参数；中列塔吊切换、塔机示意、5 项今日运行状态、0~360° 回转仪表盘和 6 项实时数据（力矩 = 幅度 × 吊重）；右列实时力矩、实时吊重折线图。首屏并发加载 4 个接口，10 秒定时刷新时静默更新，卸载前清除定时器并 `dispose` 4 个图表。
- **升降机监测分析（6-3）**：`EquipmentLiftMnt.vue` 左列展示报警统计、趋势与 8 项参数；中列升降机切换、升降机示意 + 5 张实时数据浮卡 + 方向 / 门锁 / 运行状态卡，运行状态按载重、速度、倾斜度、人数阈值依次判定“正常 / 超重预警 / 超重报警 / 超速预警 / 超速报警 / 角度偏差报警 / 载重人数报警”；右列速度、载重、高度三张面积图。兼容档案中 `ratedWeight='2t'` 与 `'2000'` 两种写法（`t` 自动换算为 kg），速度等字符串参数统一数值化。
- **高支模监测分析（6-4）**：`EquipmentHighFormworkMnt.vue` 三栏高度固定为视口剩余空间，左列仅中间表格区内部滚动，顶部报警统计卡固定；实时表展示 8 项监测值并按阈值动态着黄 / 红，沉降表取 `沉降量（mm）` 最近 10 条（≤2mm 正常、2~3mm 预警、>3mm 报警）。中列复用 `MonitorModelStage.vue`，按 `formworkConfigs` 的立柱数量、高度、间距构建圆柱立柱、三层双向横梁、顶部半透明模板与 2D 监测标签，预警 / 报警立柱分别着金黄 / 橙红；结构规格变化时自动适配相机，10 秒轮询重建不打断用户当前视角。右列复用 `MonitorAlarmCharts.vue` 渲染 7 日预警报警面积折线图与报警类型环形饼图（图例在右侧，悬停查看次数与占比）。
- **深基坑监测分析（6-5）**：`EquipmentDeepExcavationMnt.vue` 与 6-4 同构，配置来自 `FOUNDATION_SPECS`（基坑长宽深、支撑层数 / 间距、网格尺寸与线宽）。`MonitorModelStage.vue` 绘制四周 `LineSegments` 网格围护墙、多层纵横格栅支撑、灰色基坑底板与半透明周边地面，墙体 / 支撑可按状态着黄 / 红；沉降数据取 `沉降值` 最近 10 条，阈值与状态判定规则同 6-4。
- **阈值规则**：预警阈值 `x倾角 / y倾角 = 1`、`沉降 / 水平位移 / 竖向位移 = 3`、`支撑轴力 / 锚杆拉力 = 50`，`设备电量` 低值预警 20；报警阈值依次为 2、5、60，电量低值报警 10；沉降表状态单独按 2mm / 3mm 分界。
- **6-4 / 6-5 3D 实现**：`MonitorModelStage.vue` 使用 Three.js 场景 + 透视相机 + WebGLRenderer + CSS2DRenderer + OrbitControls（阻尼系数 0.1），环境光 + 两盏方向光；检测 WebGL 不可用时显示 `model-fallback` 兜底提示；提供“重置视角”，`onBeforeUnmount` 取消动画帧、解绑监听并释放几何体 / 材质 / 渲染器。
- **设备上下线记录（6-6）**：`EquipmentOnOfflineRecord.vue` 顶部 5 列筛选区（设备名称、设备 ID、起止日期、搜索 / 重置），日期倒挂时拦截并提示“开始日期不能晚于结束日期”；请求参数 `startTime = startDate + ' 00:00:00'`、`endTime = endDate + ' 23:59:59'`；表格斑马纹，状态胶囊区分在线（绿）/ 离线（红）/ 维护中（黄）；分页支持页码、上下页与禁用态，搜索或重置回到第 1 页。
- **设备报警记录（6-7）**：`EquipmentAlarmRecord.vue` 复用 `/monitorPointAlert/selectPage` 与 `/monitorPointAlert/update`；筛选映射 `alarmType → monitorAlertType`、`deviceName → assetName`、`status → handleState`；未处理显示“处理”按钮，弹窗对处理人、处理内容、处理总结做内联必填校验，用户修改字段后即时清除错误；提交成功后更新本地状态并重新加载当前页数据，保持筛选条件不变。表格 11 列在 1440 视口内完整展示无需横向滚动。
- **定时器与图表生命周期**：6-4、6-5 为 10 秒轮询，6-2、6-3 均为 10 秒轮询，6-1 为 30 秒轮询；请求序号 `requestSeq` 防止切换设备时旧请求回写覆盖新数据；`onBeforeUnmount` 清理定时器、解绑 `resize` 监听并销毁全部 ECharts 实例。
- **环境模块体验修复**：5-1 AQI 图例改为横向可换行布局避免底部裁切；4-2 表单关闭 Element Plus 自动必填星号，仅保留自定义单星号；5-3、5-5 通过 `watch` 在用户修改字段后即时清除上一轮内联校验错误。
- **现场监控（7-1）**：`VideoSurveillance.vue` 左侧 304px 摄像头面板（搜索、12 路列表、在线 / 离线胶囊、位置、编号、推流码、全屏查看），右侧 `FlvLivePlayer.vue` 负责播放。`FlvLivePlayer` 按摄像头数量切换 `grid-1 / grid-2 / grid-3 / grid-4`（4 路及以上固定 2×2），每页最多 4 路，分组轮播“第 X-Y 路 / 共 N 路”，顶部实时时钟与在线统计。通过函数 ref `:ref="el => setVideoRef(el, index)"` 管理动态 `video` 元素，`hlsInstances[index]` 保存实例并在 `onUnmounted` 统一 `destroy()`、暂停并清空 `src`；`Hls.Events.MANIFEST_PARSED` 自动播放，`ERROR` 中网络错误 3 秒后 `startLoad()`、媒体错误 `recoverMediaError()`，二次失败转为错误遮罩并提供“重新连接”；离线摄像头直接显示离线占位不拉流，兼容 Safari 原生 `application/vnd.apple.mpegurl`。`toggleFullscreen(playerId)` 接收全局 1-based 序号，不在当前分组时先切页再进入全屏，处理标准 / webkit / ms 前缀并监听全屏变化同步状态，通过 `defineExpose` 供父组件调用；左侧点击摄像头会计算原数组索引并定位全屏。
- **风险识别设置（7-2）**：`VideoManagement.vue` 筛选 `assetName / assetCode` 走服务端分页（`page / limit` 透传），表格 7 列、斑马纹、每页 10 条；AI 识别类别是逗号串 `aiMonitorType` 与多选标签数组 `aiCategories` 的双向转换，下拉选择后 `addAiCategory()` 追加标签并清空选择，`removeAiCategory()` 删除，保存前校验推流码非空且仅允许 `[A-Za-z0-9_-]`、至少保留 1 个类别；保存成功后关闭弹窗并按原筛选和页码重新加载，Mock 同时校验推流码唯一性。
- **AI 风险识别与处理（7-3）**：`VideoAIHazardIdentification.vue` 筛选设备编号映射 `assetCode`，日期映射 `startTime 00:00:00` / `endTime 23:59:59` 并校验开始不晚于结束；表格 10 列，报警类型 1 ~ 6 映射“未戴安全帽 / 未穿安全衣 / 工作现场抽烟 / 夜间施工 / 工作现场明烟 / 工作现场明火”；详情弹窗显示报警信息与抓拍图（`data:` / `http` / `blob` 直接使用，其余拼接 `http://${imgShowRoad || VITE_AI_IMAGE_BASE_URL || '192.168.69.94:8068'}/ai_image/${alertImg}`，加载失败有占位）；仅无处理内容时显示“处理”，处置弹窗处理人 / 处理内容必填并做内联校验，提交 `{ id, handleBy, handleContent }` 成功后保持筛选刷新，`requestSeq` 防止分页 / 筛选并发响应串序。

## 测试与验收

五个端到端验收脚本均使用 Puppeteer + 本机 Edge 无头浏览器，在 `1440×920` 视口下执行并输出截图到 `tests/screenshots/` 目录（可用环境变量 `SHOT_DIR` 覆盖）。

```powershell
$env:BASE_URL = "http://127.0.0.1:5180"
$env:EDGE_PATH = "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe"
node tests/verify-ui.cjs            # 登录 / 首页 / 设备三页，46 项
node tests/verify-env-module.cjs    # 4-1 ~ 5-5 七页，79 项
node tests/verify-equip-module.cjs  # 6-1 ~ 6-3 三页，26 项
node tests/verify-equip-extra.cjs   # 6-4 ~ 6-7 四页，51 项
node tests/verify-video-module.cjs  # 施工场地 7-1 ~ 7-3 三页，32 项
```

运行前需保证开发服务已启动在 `http://127.0.0.1:5180`。最新验证结果：

- `tests/verify-ui.cjs`：**46/46 通过**，覆盖登录校验与鉴权、首页看板与五组下拉、设备类型/位置/设备管理全流程。
- `tests/verify-env-module.cjs`：**79/79 通过**，覆盖：
  - 首页“监测配置”2 项、“施工环境”5 项下拉全部接入路由；侧边栏 21 项导航与高亮、7 个新页面逐项切换与面包屑同步；
  - 4-1 表格 10 列 / 24 条 3 页、类型与名称筛选、分页、8 项必填校验、监测类型→子类型→`deviceCode` 联动、喷淋阈值启用、新增/编辑回填/删除/重置；
  - 4-2 9 个环境监测点、默认选中、切换联动、必填校验、还原当前值、修改阈值保存并保持选中；
  - 5-1 实时 6 项指标数值、8 个面板不重叠、8 个 ECharts 画布、历史饼图与仪表盘、近 7 日图例完整无裁切、喷淋记录 8 条置顶、10 秒自动刷新；
  - 5-2 30 条 3 页、超限红色加粗与“超限”标签、分页、名称/时间组合查询、日期倒挂拦截、重置、空状态；
  - 5-3 12 条 2 页、周期单位中文映射、状态筛选、名称搜索、7 项必填校验、填写后清除错误、新增/编辑/删除全链路；
  - 5-4 26 条 3 页、启动/停止颜色、操作类型/设备名称/当日筛选；
  - 5-5 18 条 2 页、待处理统计、状态标签颜色、1440 宽度下操作列完整可见无需横向滚动、多条件筛选、3 项必填校验、填写后清除错误、提交处理、已处理回填、未处理数量递减；
  - 全流程无 `pageerror`、无控制台 error、无失败网络请求。
- `tests/verify-equip-module.cjs`：**26/26 通过**，覆盖：
  - 首页“施工设备”下拉共 7 项且全部接入路由；侧边栏 21 项菜单与施工设备各项高亮；
  - 6-1 默认总览 8 台设备（在线 7 / 总数 8）、5 个类型导航、图标全部位于平面图内、列表 8 行；切换塔吊 2 台、升降机 2 台、深基坑 2 台、高支模 2 台；点击塔吊图标携带 `assetId` 跳转 6-2；
  - 6-2 从图标带入的设备 tab 正确、2 台塔吊切换、8 项设备信息、5 项今日状态、6 项实时数据、4 个 ECharts 画布、7 日 / 30 日切换、第二台塔吊数据与图表刷新、无横向溢出与控制台错误；
  - 6-3 2 台升降机、8 项设备参数（`2t` 正确换算 2000KG）、5 张浮卡全部位于舞台内、方向 / 门锁 / 运行状态显示正确；切换 2# 后触发“超重预警”；4 个 ECharts 画布、30 日切换、无横向溢出与控制台错误。
- `tests/verify-equip-extra.cjs`：**51/51 通过**，覆盖：
  - 首页下拉用真实鼠标坐标点击“高支模监测分析”可跳转 `/equipmentHighFormworkMnt`；侧边栏高亮与面包屑同步；
  - 6-4：三栏在 1440×920 下无整页纵向滚动、无横向溢出；1# 高支模实时表 8 项与阈值着色、沉降表 10 条与状态判定；3D 画布与 8 个 CSS2D 标签渲染、703 预警立柱 1 / 报警 0；切换 2# 后预警 2 / 报警 2、标签 8、实时表与图表联动；2 个 ECharts 画布；10 秒轮询后更新时间变化且标签与设备 tab 不丢失；
  - 6-5：三栏高度与溢出校验；1# 深基坑实时表与沉降表数值范围、告警墙体 1 / 告警支撑 1、其它计数 0；切换 2# 后全 0、设备 tab 2 个、标签 8 个；3D 场景与 2 个图表画布正常、轮询后更新时间变化；
  - 6-6：默认 10 条 / 共 26 条 / 3 页、序号与设备名称 / 编号筛选、第 2 页序号从 11 起、单日 2026-12-28 查询 10 条、起止日期倒挂提示“开始日期不能晚于结束日期”、重置恢复、在线 / 离线 / 维护中状态均展示；
  - 6-7：18 条 2 页、11 列完整可见、未处理 8 条黄色标识 / 已处理绿色标识、第 2 页 8 条中 2 未处理、报警类型 / 设备名称 / 状态 / 组合筛选、弹窗打开回填上下文、空提交 3 条内联错误、填写后错误即时清除、提交 1001 后本页待处理 6→5、未处理筛选总数 8→7；
  - 全流程无控制台 error、无运行时异常、无失败网络请求。
- `tests/verify-video-module.cjs`：**32/32 通过**，覆盖：
  - 首页“施工场地”下拉 3 项（现场监控 / 风险识别设置 / AI风险识别与处理）全部接入路由；侧边栏 21 项菜单与当前页高亮、面包屑同步；
  - 7-1：12 路摄像头（10 在线 / 2 离线）、首屏 2×2 网格 4 格、分组切换第 5-8 路与第 9-12 路、第 9-12 路 2 路离线占位、hls.js 初始化后的加载态与无视频流服务时的错误降级（4 格错误提示 + 重新连接按钮）、全屏进入与退出状态同步、点击左侧摄像头自动定位所在分组并全屏、无横向溢出；
  - 7-2：7 列表格 12 条 2 页、首屏 10 行、按设备编号 C-012 与名称“塔吊”筛选、分页第 2 页第 11-12 条、编辑弹窗只读名称/编码与推流码/类别/单选回显、推流码与类别必填内联校验、AI 类别下拉追加标签并即时清除错误、保存 `tower-01-demo` 与“工作现场抽烟”后表格回显且总数不变；
  - 7-3：10 列表格 24 条 3 页、前 6 类报警标签全部映射正确、首屏未处理 4 / 已处理 6、详情弹窗设备/报警信息与内联 SVG 抓拍图加载成功、C-001 筛选 2 条、报警类型 6 筛选 4 条、今日起止日期筛选 10 条、处置弹窗空提交 2 条内联错误、提交后行状态更新为已处理且筛选与总数保持（未处理 4→3）、分页第 2 页 10 条 / 第 3 页 4 条且序号从 21 起；
  - 全流程无未捕获 JS 异常、无控制台 error，除本地无流媒体服务导致的 HLS 拉流失败外无失败请求。

生产构建 `npm run build` 已通过（Vite 5，最新一次 Vite 构建 35.5 秒，退出码 0），产物输出到 `dist/`，仅存在单 chunk 大于 500 kB 的体积提示（Three.js / ECharts / Element Plus / hls.js 体积较大，相关页面已按路由懒加载）；其中 `VideoSurveillance` 懒加载产物约 413 kB（gzip 130 kB，含 hls.js）。

## 已知说明

- 当前交付默认使用 Mock 模式，无需部署后端即可演示全部页面；对接真实后端仅需按上节切换环境变量。
- 6-4 / 6-5 的 3D 场景依赖浏览器 WebGL，在无 GPU 的自动化环境使用 Edge SwiftShader 可正常渲染（验收脚本已携带 `--enable-unsafe-swiftshader`）；WebGL 不可用时页面显示降级提示，不影响表格与图表。
- 深基坑 3D 场景中心区域的多个监测标签在默认视角下可能轻度重叠，可拖拽旋转 / 缩放模型查看；点击“重置视角”可恢复自动适配的初始机位。
- 页面视觉素材（logo、首页现场图、设备图标、面板图标）为项目内自绘 SVG，未使用课程资料中的位图文件，避免外部图片依赖。
- 7-1 现场监控的 HLS 视频流依赖 nginx 代理的视频流服务器（默认 `http://192.168.69.94:8068/hls/{推流码}/index.m3u8`）。本地演示若未部署流媒体服务，播放器会按 3 秒间隔自动重试并在每格显示“视频流暂不可用 / 重新连接”降级提示，列表、分组切换与全屏交互不受影响；部署流媒体服务后同一推流码即可正常出流。
- 7-3 AI 报警抓拍图在 Mock 模式下以内联 SVG 数据 URI 提供，离线也可正常显示；对接真实后端时由 `VITE_AI_IMAGE_BASE_URL` 或 Vuex `imgShowRoad` 拼接 `/ai_image/{alertImg}`。
- 环境实时监测页的 10 秒自动刷新在离开页面时自动停止；切回页面会重新拉取最新聚合数据。
- 首页总览图中的静态标注与动态统计基于同一组 Mock 数据。