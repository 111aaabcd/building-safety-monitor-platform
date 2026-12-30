# AIRecognize —— 多危险源识别与塔吊安全预测服务

基于魔搭社区开源模型与自训练塔吊时序模型实现的 Flask 服务，对应实训任务 1-2、1-3、2-1、2-2：

- **任务 1-2 / 1-3**：Python 工程骨架、依赖清单、开源模型加载，多危险源图片识别接口 `POST /detect`
- **任务 2-1**：CNN + BiLSTM + Attention 塔吊安全预测模型训练脚本 `tower_crane_train.py`
- **任务 2-2**：塔吊安全预测接口 `POST /crane_safety`

## 目录结构

```text
AIRecognize/
├── main.py                     Flask 服务：模型加载、/detect、/crane_safety、/health
├── tower_crane_train.py        塔吊安全预测模型训练脚本
├── test.py                     任务 1-2 的 ModelScope 安全帽检测示例
├── requirements.txt            完整环境依赖（Python 3.9 适用）
├── requirements-lite.txt       轻量测试依赖（仅接口桩验证，无 TensorFlow/ModelScope/Ultralytics）
├── .gitignore
├── API.md                      接口文档
├── sample_crane_request.json   /crane_safety 可直接使用的 20 条请求数据
├── model/
│   └── README.md               模型权重放置说明（需自行放入 last.pt）
├── sample_data/
│   └── tower_crane_data.sample.csv   字段格式样例数据（合成，非课程原始数据）
├── tools/
│   ├── make_sample_crane_csv.py      生成字段格式样例 CSV
│   └── verify_api.py                 接口契约自动化测试（20 项）
└── enhanced_crane_model_v4.h5  训练产物（运行训练脚本后生成，当前未生成）
```

## 快速开始

### 方式一：完整运行（真实模型）

要求 Python 3.9（任务书版本 3.9.12）。

```powershell
pip install -r requirements.txt -i https://pypi.tuna.tsinghua.edu.cn/simple
```

1. 将课程素材中的安全衣权重放到 `model/last.pt`。
2. 将课程素材中的真实运行数据 `tower_crane_data.csv` 放到项目根目录，运行训练：

```powershell
python tower_crane_train.py
```

训练完成后生成 `enhanced_crane_model_v4.h5`、`scaler_params.npy`、`label_classes.npy`。
也可先只检查数据与训练流程：

```powershell
python tower_crane_train.py --check-data
```

3. 启动服务：

```powershell
python main.py
```

服务监听 `0.0.0.0:5000`。首次运行 ModelScope 模型会自动下载模型文件，需要可访问模型源。

### 方式二：无模型 / 无 GPU 的接口联调（桩模型）

只安装轻量依赖，并开启桩模型模式。桩模型返回固定结构的模拟结果，**不会下载真实模型，也不代表真实识别效果**，仅用于验证请求解析、字段过滤和响应格式。

```powershell
pip install -r requirements-lite.txt -i https://pypi.tuna.tsinghua.edu.cn/simple

# PowerShell
$env:AIRECOGNIZE_STUB_MODELS = "1"
python main.py
```

```cmd
:: CMD
set AIRECOGNIZE_STUB_MODELS=1
python main.py
```

## 接口一览

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/health` | 查看桩模式开关、各模型是否加载成功及错误信息 |
| POST | `/detect` | 上传图片 + 多个 `type`（1 未戴安全帽 / 2 未穿安全衣 / 3 吸烟 / 6 明火） |
| POST | `/crane_safety` | 传入 20 条塔吊运行 JSON 数据，返回后 10 条安全状态 |

详细字段、响应示例、错误码与 curl 示例见 [API.md](./API.md)。

## 模型说明

| 危险源 / 任务 | 模型 | 来源 / 权重 |
| --- | --- | --- |
| 未戴安全帽 | TinyNAS DamoYOLO | `iic/cv_tinynas_object-detection_damoyolo_safety-helmet` |
| 未穿安全衣 | YOLO 自定义权重 | 课程素材 `last.pt` → `model/last.pt` |
| 吸烟 | TinyNAS DamoYOLO | `iic/cv_tinynas_object-detection_damoyolo_cigarette` |
| 明火 | TinyNAS DamoYOLO | `iic/cv_tinynas_object-detection_damoyolo_smokefire` |
| 塔吊安全状态预测 | CNN + BiLSTM + Attention | `tower_crane_train.py` 训练产物 |

`main.py` 中参考了任务书的置信度与标签过滤规则，并额外做了以下健壮性处理：

- 图片解码失败、未传类型、非法类型均返回 400，而不是 500。
- `type` 同时支持重复表单字段（`type=1&type=3`）与逗号分隔（`type=1,3`）。
- 缺失模型或权重缺失时，对应接口返回 503，`/health` 汇总各模型加载错误，不影响其他接口。
- 安全衣过滤只把 `nor_cloths`（未穿反光衣/安全衣）且 `conf >= 0.65` 的目标计入危险框，降低误报。

## 塔吊预测模型训练说明

`tower_crane_train.py` 主要流程：

1. **数据校验**：检查 CSV 必需列 `weight / amplitude / obliguity / windSpeed / moment / height / rotation / 安全状态`。
2. **固定标签编码**：显式固定 `安全=0、预警=1、危险=2`，避免 `LabelEncoder` 按中文字符串排序得到错误的类别顺序。
3. **清洗与缺失处理**：数值列转数值、缺失值按列中位数填充；`安全状态` 去掉首尾空格。
4. **标准化**：`StandardScaler` 拟合 7 个特征，均值与标准差保存到 `scaler_params.npy`，推理时直接复用。
5. **时序样本构造**：窗口长度 20，对危险样本自动提高噪声水平（至少 0.05），其他样本 50% 概率加噪，噪声裁剪到 `[-3, 3]`。
6. **按时间划分**：前 80% 训练、后 20% 验证，避免随机划分造成时间泄漏。
7. **类别权重**：`{0: 1.0, 1: 4.0, 2: 8.0}`，加权 Focal Loss（安全 0.1 / 预警 0.4 / 危险 0.5，`gamma=2`）。
8. **模型结构**：Masking → Conv1D(64,3) → BN → Conv1D(128,5) → MaxPool → BiLSTM(192, return_sequences) → Additive Attention → Concat → BiLSTM(96) → BN → Dense(128, L2) → Dropout(0.4) → Softmax(3)。
9. **训练策略**：30 轮、batch 256、Nadam(lr=0.0005)；`EarlyStopping` 监控 `val_danger_recall`（由 `DangerFocusCallback` 写回 `logs`），`ReduceLROnPlateau` 5 轮不降则学习率减半；危险召回率低于 0.2 时额外降低学习率。
10. **产物**：`enhanced_crane_model_v4.h5`、`scaler_params.npy`、`label_classes.npy`。

> 说明：任务书中 Focal Loss 在不同段落存在权重描述不一致，本实现采用任务书“任务实现”最终代码中的 危险 0.5 / 预警 0.4 / 安全 0.1，并在 `CraneSafetyPredictor` 中保持一致以支持 `load_model` 自定义损失函数加载。

## 测试与验证

当前已完成的验证（轻量环境，未安装 TensorFlow / ModelScope / Ultralytics）：

```powershell
$env:AIRECOGNIZE_STUB_MODELS = "1"
# 启动 main.py 后执行
python tools/verify_api.py
```

结果：**20/20 通过**，覆盖 `/health`、`/detect` 参数校验、多类型检测、标签与阈值过滤、`/crane_safety` 参数校验、预测结构与业务错误。运行日志见控制台输出。

数据与训练流程检查：

```powershell
python tower_crane_train.py --check-data
```

样例数据（600 行合成数据）检查结果：

- 类别编码映射：`{'安全': 0, '预警': 1, '危险': 2}`
- 安全状态分布：安全 423 / 预警 135 / 危险 42
- 序列输入：`(580, 20, 7)`，训练集 `(464, 20, 7)` / 验证集 `(116, 20, 7)`

## 未能在本机执行的部分

- 未执行真实模型推理：本机缺少课程素材 `last.pt`，且轻量环境未安装 TensorFlow、ModelScope、Ultralytics、OpenCV、PyTorch。
- 未执行真实模型训练：本机缺少课程原始 `tower_crane_data.csv`；仅用 `sample_data/tower_crane_data.sample.csv` 验证了数据检查、标签编码和序列构造流程，未产出真实权重 `enhanced_crane_model_v4.h5`。
- `requirements.txt` 为按 Python 3.9 适配拟定的版本范围，并非课程原始文件（课程原始 `requirements.txt` 未能在本机素材中找到）；在标准 Python 3.9 环境中若遇版本冲突，以课程提供的原始依赖文件为准。

## 代码托管

项目已按任务书要求提供 `.gitignore`，可忽略 `__pycache__/`、虚拟环境、日志、模型权重与训练产物等大文件；推送 CodeArts 前请确认大模型权重不进入仓库。