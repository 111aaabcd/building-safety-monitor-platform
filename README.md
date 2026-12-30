# 建筑安全智能监控平台

本项目用于演示建筑工地的设备监测、环境告警和安全管理流程。Windows 启动脚本可以同时启动以下四个服务。

| 子工程 | 作用 |
| --- | --- |
| `backend` | Spring Boot 后端、H2 演示库、Netty TCP 9099 接收端 |
| `AIRecognize` | Flask AI 识别/塔吊安全预测服务（默认轻量桩模式） |
| `tcpClient` | Node.js 设备模拟器 + Socket.IO 可视化界面 |
| `SafetyMonitorVue` | Vue3 前端大屏/管理端（默认 Mock 数据） |

> 前端默认展示模拟数据，AI 服务默认返回固定的演示结果，后端使用 H2 内存库。有关真实接口和设备接入的限制，请查看第六节。

---

## 一、环境要求

| 软件 | 版本 | 说明 |
| --- | --- | --- |
| Windows | Windows 10/11 64 位 | 启动脚本为 PowerShell / bat |
| JDK | 17 或更高 | 设置 `JAVA_HOME`，确保 Maven 也使用 JDK 17 或更高版本 |
| Node.js 和 npm | 推荐 Node.js 22 | 用于前端和设备模拟器 |
| Maven | 3.8 或更高 | 在命令行中可运行 `mvn` |
| Python | **3.9–3.12**（仅 AI 需要） | 首次运行会创建 `AIRecognize\.venv` 并联网安装轻量依赖 |
| 浏览器 | Edge / Chrome | 打开前端与 tcpClient 页面 |

- 首次启动需要联网下载 Maven、npm 和 Python 依赖。默认演示模式可直接使用 H2。
- 首次启动 AI 服务需要网络安装 `flask / numpy / pandas / scikit-learn / Pillow`；若网络慢，可先手动执行：
  `AIRecognize\.venv\Scripts\python.exe -m pip install -r AIRecognize\requirements-lite.txt -i https://pypi.tuna.tsinghua.edu.cn/simple`
- 告警图片使用系统字体。如果中文显示为方框，请安装支持中文的系统字体。
- 如果电脑的 `python` 命令不可用，可设置环境变量 `AIRECOGNIZE_PYTHON` 指向可用的 `python.exe` 后再启动。

---

## 二、一键启动（推荐）

1. 克隆仓库或解压 GitHub 下载的 ZIP，进入包含 `一键启动.bat` 的目录。首次运行建议先按第七节构建项目，避免下载依赖时超过启动脚本的等待时间。
2. 双击根目录 **`一键启动.bat`**。如果提示端口被占用，先双击 **`一键停止.bat`** 再重新启动。
3. 脚本会依次做：
   - 检查 8081 / 9099 / 3000 / 5180 / 5000 端口是否空闲；
   - 新窗口启动后端（Java 17），等待 `GET /api/health` 通过；
   - 新窗口启动 AIRecognize（默认 `AIRECOGNIZE_STUB_MODELS=1`）；
   - 新窗口启动 tcpClient，默认指向后端 `127.0.0.1:9099`、换行分帧；
   - 启动前端。已有 `dist` 时使用静态服务，否则使用 Vite 开发服务器。
   - 自动打开浏览器 `http://127.0.0.1:5180/login`。
4. 看到 `[backend] Health check passed.` 即表示后端就绪。首次启动 AI 服务需要等待依赖安装完成。

### 启动后的访问地址与账号

| 服务 | 地址 | 演示账号 |
| --- | --- | --- |
| 前端（默认 Mock） | http://127.0.0.1:5180/login | `admin / qst123456` 或 `safety / 123456` |
| 后端健康检查 | http://127.0.0.1:8081/api/health | 无需登录 |
| 后端接口登录 | POST http://127.0.0.1:8081/api/auth/login | `admin / admin123` 或 `safety / 123456` |
| AIRecognize 健康检查 | http://127.0.0.1:5000/health | 无需登录 |
| tcpClient 界面 | http://127.0.0.1:3000/ | 无需登录 |

> 注意：前端 Mock 登录密码是 `admin / qst123456`，后端登录密码是 `admin / admin123`，两者是原工程各自内置的演示账号，不要混用。

### 一键停止

双击根目录 **`一键停止.bat`**。脚本会按端口（默认 8081、9099、5000、3000、5180）找到并结束 java/node/python 进程。若修改过端口，请用同样的环境变量再执行停止脚本。

---

## 三、快速自测（确认真的跑通）

1. 浏览器打开 http://127.0.0.1:5180/login 能进入登录页；用 `admin / qst123456` 登录，进入首页/设备管理/机械设备/监测分析/报警记录等页面。
2. 浏览器或 PowerShell 访问 `http://127.0.0.1:8081/api/health` 返回 JSON（含 `status`/`code` 等信息）。
3. 浏览器访问 `http://127.0.0.1:5000/health` 返回 JSON；可用 `AIRecognize/tools/verify_api.py` 进一步验证契约（20 项）。
4. 浏览器打开 `http://127.0.0.1:3000/`，在页面上点击某个设备图标才会发起 TCP 连接并开始模拟上报；界面连接状态变化即表示模拟器已连到 `127.0.0.1:9099`。

> 自测提示：如果本机之前已启动过旧服务，直接启动会提示端口被占用。请先运行 `一键停止.bat`，或按下面“修改端口/手动启动”换端口。

---

## 四、修改端口 / 手动启动

### 修改端口（PowerShell 中先设环境变量，再启动）

```powershell
# 在项目根目录运行
$env:BACKEND_PORT = '18081'
$env:BACKEND_TCP_PORT = '19099'
$env:TCP_CLIENT_PORT = '13000'
$env:WEB_PORT = '15180'
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\start-all.ps1
```

停止时使用同一组环境变量执行：

```powershell
$env:BACKEND_PORT='18081'; $env:BACKEND_TCP_PORT='19099'; $env:TCP_CLIENT_PORT='13000'; $env:WEB_PORT='15180'
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\stop-all.ps1
```

环境变量说明：

| 变量 | 默认值 | 用途 |
| --- | --- | --- |
| `BACKEND_PORT` | `8081` | 后端 HTTP 端口 |
| `BACKEND_TCP_PORT` | `9099` | 后端 Netty TCP 接收端口 |
| `TCP_CLIENT_PORT` | `3000` | tcpClient 的 Web 界面端口 |
| `WEB_PORT` | `5180` | 前端 dist 静态服务端口 |
| `TCP_SERVER_HOST` | `127.0.0.1` | tcpClient 连接的后端地址 |
| `TCP_SERVER_PORT` | 跟随 `BACKEND_TCP_PORT` | tcpClient 连接的后端 TCP 端口 |
| `TCP_FRAMING` | `newline` | 与后端 9099 匹配的换行分帧；原 tcpClient 默认是 `length` |
| `AIRECOGNIZE_PYTHON` | 自动探测 | 指定创建 AI 虚拟环境用的 python.exe |

### 手动分模块启动（每个命令开一个 PowerShell 窗口）

**后端：**

```powershell
cd backend
mvn -DskipTests package
java -jar target\safety-taskbook-1.0.0.jar --server.port=8081 --app.tcp.port=9099
```

**AIRecognize：**

```powershell
cd AIRecognize
$env:AIRECOGNIZE_STUB_MODELS = '1'
.\.venv\Scripts\python.exe main.py
# 若还没有 .venv：先执行 python -m venv .venv，再安装 requirements-lite.txt
```

**tcpClient：**

```powershell
cd tcpClient
npm ci --omit=dev
$env:PORT = '3000'
$env:TCP_SERVER_HOST = '127.0.0.1'
$env:TCP_SERVER_PORT = '9099'
$env:TCP_FRAMING = 'newline'
node server.js
```

**前端（构建后启动静态服务）：**

```powershell
cd SafetyMonitorVue
npm ci
npm run build
$env:WEB_PORT = '5180'
node tools\serve-dist.cjs
```

---

## 五、目录结构

```text
building-safety-monitor-platform/
├─ README.md                     本说明
├─ 一键启动.bat                  双击启动全部服务
├─ 一键停止.bat                  双击停止服务
├─ scripts/
│  ├─ check-env.ps1              检查 Java/Node/Python 与端口占用
│  ├─ start-all.ps1              总启动脚本（端口检查 + 依次启动 + 健康检查）
│  ├─ start-backend.ps1          启动后端，缺少 JAR 时调用 Maven 构建
│  ├─ start-ai.ps1               创建/复用 venv，装轻量依赖，以桩模式启动 AI
│  ├─ start-tcp.ps1              启动 tcpClient，默认连后端 9099 换行分帧
│  ├─ start-web.ps1              启动前端静态服务（dist 不存在时回退 Vite）
│  └─ stop-all.ps1               按端口停止项目进程
├─ backend/
│  ├─ pom.xml
│  └─ src/                       后端源码
├─ AIRecognize/
│  ├─ main.py
│  ├─ requirements-lite.txt      轻量依赖（默认桩模式所需）
│  ├─ requirements.txt           完整依赖（真实模型训练/推理，含 torch 等）
│  ├─ model/                     模型目录（不含真实权重）
│  ├─ sample_data/               示例数据
│  ├─ tools/                     校验脚本
│  └─ README.md / API.md         原 AI 工程文档
├─ tcpClient/
│  ├─ server.js                  模拟器服务端（Express + Socket.IO）
│  ├─ device-config.json         设备配置（模拟器默认设备编码）
│  └─ README.md                  原 tcpClient 文档
└─ SafetyMonitorVue/
   ├─ tools/serve-dist.cjs       纯 Node 静态服务器（SPA 回退 index.html）
   ├─ src/                       前端源码
   ├─ package.json / vite.config.js
   └─ README.md                  原前端文档
```

---

## 六、功能边界

1. **前端默认使用模拟数据**。页面数据来自 `src/mock`。接入后端时，将 `VITE_USE_MOCK` 设为 `false`，将 `VITE_API_TARGET` 指向 `http://127.0.0.1:8081` 并逐页核对接口。部分页面尚未完成联调。
2. **AIRecognize 默认桩模式**：启动脚本设置 `AIRECOGNIZE_STUB_MODELS=1`，接口 `/detect`、`/crane_safety` 返回确定性的演示结果，不加载 YOLO/真实模型。包内不包含 `model/last.pt` 等训练权重；如需真实模型，把权重和训练产物放到 `AIRecognize/model/`，去掉环境变量并按 `requirements.txt` 安装完整依赖（torch 等）。
3. **后端为 H2 内存演示库**：默认 `demo` profile，重启后数据恢复为种子数据；不内置 MySQL、Redis、FFmpeg、OBS、JavaCV 真实环境，Token 在 Redis 不可用时走本地降级，视频流地址是演示占位。
4. **tcpClient 与后端的编码映射**：启动脚本已把连接目标改为后端 `127.0.0.1:9099` 并使用 `newline` 分帧，但原 `device-config.json` 里的模拟器设备编码（如 `TowerCrane`、`ee1`、`hfm1`）与后端演示设备编码（`DEV-TOWER-001`、`DEV-HOIST-001`、`DEV-FORM-001` 等）并非完全一一对应。因此可以演示“模拟器连上后端 TCP、界面切换设备/开始上报”，但不能宣称所有模拟数据都已写入后端业务表；需要入库时请按 `backend` 的演示设备编码调整 `device-config.json`。
5. 如需接入实时视频，请另行配置流媒体服务。
6. **原前端测试脚本**：`SafetyMonitorVue/tests` 中原有脚本硬编码了原开发者电脑上的 Puppeteer 路径，不能直接作为接收方验收脚本；接收方以“一键启动 + 页面自测 + 后端/AI 健康检查”为准。

---

## 七、重新构建（可选）
## 七、从源码构建

在项目根目录打开 PowerShell，依次运行以下命令。完成后回到根目录双击 `一键启动.bat`。
```powershell
# 1) 重新构建后端 JAR（需要 JDK 17 + Maven）
cd backend
mvn -DskipTests package
New-Item -ItemType Directory -Force release | Out-Null
Copy-Item target\safety-taskbook-1.0.0.jar release\

# 2) 构建前端
cd ..\SafetyMonitorVue
npm ci
npm run build

# 3) 安装模拟器依赖
cd ..\tcpClient
npm ci --omit=dev
cd ..
```

---

## 八、常见问题

- **提示 `Java 17+ not found`**：电脑默认 `java` 可能是 Java 8。安装 JDK 17（Temurin/Oracle/OpenJDK 均可），设置 `JAVA_HOME` 指向 JDK 17 安装目录，重开命令行再启动。也可先运行 `scripts\check-env.ps1` 查看环境。
- **提示端口被占用**：先运行 `一键停止.bat`；若占用者是别的软件，按“修改端口”换端口，或用 `netstat -ano | findstr :8081` 查占用进程。
- **AI 窗口提示 pip 安装失败**：多为网络问题；用上面的清华镜像命令手动安装，或检查 Python 版本是否为 3.9–3.12。
- **AI 启动失败提示 5000 端口占用**：关闭占用 5000 端口的程序后重试；`main.py` 默认固定监听 5000。
- **tcpClient 页面设备点了没反应**：确认后端窗口没有报错，且 tcpClient 窗口打印的目标为 `127.0.0.1:9099 framing=newline`；原页面需要点击设备卡片才会发起连接。
- **一键停止没关掉某些窗口**：停止脚本只结束监听端口的 java/node/python 进程；如果某个子窗口已经异常退出，手动关闭残留 PowerShell 窗口即可。
