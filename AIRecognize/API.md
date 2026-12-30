# AIRecognize 接口文档

服务默认监听：`http://localhost:5000`  
请求与响应编码：UTF-8，JSON 响应 `Content-Type: application/json`。

## 1. 健康检查 `GET /health`

查看各模型是否加载成功、当前是否为桩模型模式。

**响应 200**

```json
{
  "status": "ok",
  "stub_mode": false,
  "models": {
    "helmet": true,
    "vest": true,
    "smoking": true,
    "fire": true,
    "crane": true
  },
  "errors": {}
}
```

- `stub_mode=true` 表示当前使用确定性桩模型（仅做接口联调，不返回真实识别结果）。
- 某模型加载失败时对应字段为 `false`，`errors` 中会给出原因。

---

## 2. 多危险源图片识别 `POST /detect`

**请求格式**：`multipart/form-data`

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `image` | file | 是 | 待检测图片，支持 JPG / PNG 等 PIL 可识别格式 |
| `type` | int | 是 | 检测类型：`1` 未戴安全帽、`2` 未穿安全衣、`3` 吸烟、`6` 明火 |

`type` 可重复传多个字段，也支持逗号分隔（例如 `type=1,3,6`），服务会按传入顺序返回多个结果对象。

**成功响应 200**

```json
[
  {
    "boxes": [],
    "detection_name": "未戴安全帽",
    "total_objects": 1,
    "type": 1,
    "valid_count": 0
  },
  {
    "boxes": [
      {
        "confidence": 0.7867,
        "x1": 390.78,
        "x2": 441.62,
        "y1": 228.41,
        "y2": 264.06
      }
    ],
    "detection_name": "吸烟",
    "total_objects": 1,
    "type": 3,
    "valid_count": 1
  }
]
```

**返回字段说明**

| 字段 | 说明 |
| --- | --- |
| `type` | 检测类型编码 |
| `detection_name` | 类型中文名称 |
| `total_objects` | 模型返回的原始目标总数 |
| `valid_count` | 经过置信度与标签过滤后确认的危险目标数 |
| `boxes` | 确认危险目标的坐标框与置信度；坐标为原图像素坐标 |

**各类型过滤规则**

| type | 名称 | 模型 | 过滤规则 |
| --- | --- | --- | --- |
| 1 | 未戴安全帽 | `iic/cv_tinynas_object-detection_damoyolo_safety-helmet` | `score >= 0.5` 且标签为 `person` / `no safety hat` |
| 2 | 未穿安全衣 | `Liberty2023/cloths_detect`（`model/last.pt`，Ultralytics YOLO） | 基础置信度 `0.5`，类名 `nor_cloths` 且 `conf >= 0.65` 才判定为未穿安全衣 |
| 3 | 吸烟 | `iic/cv_tinynas_object-detection_damoyolo_cigarette` | `score >= 0.5` 且标签为 `cigarette` / `smoking` |
| 6 | 明火 | `iic/cv_tinynas_object-detection_damoyolo_smokefire` | `score >= 0.5` 且标签为 `fire`（忽略大小写） |

**错误响应**

| 状态码 | 场景 | 示例 `error` |
| --- | --- | --- |
| 400 | 未上传图片 / 文件名为空 | `无效的图片输入，需上传图片文件` |
| 400 | 未传 `type` | `未指定检测类型，需传递type参数（1=安全帽，2=安全衣，3=吸烟，6=明火）` |
| 400 | 不支持的 `type` | `不支持的检测类型: [4]（仅支持 1/2/3/6）` |
| 400 | 图片无法解码 | `上传文件不是有效的图片格式` |
| 503 | 对应模型未加载成功 | `检测失败：模型未加载...` |
| 500 | 其他推理异常 | `检测失败：<原因>` |

**调用示例（curl）**

```bash
curl -X POST http://localhost:5000/detect \
  -F "image=@test.jpg" \
  -F "type=1" -F "type=3" \
  -F "type=6"
```

---

## 3. 塔吊安全状态预测 `POST /crane_safety`

根据连续 20 条塔吊运行数据，预测对应后 10 条数据的安全状态（安全 / 预警 / 危险）。

**请求格式**：`application/json`

```json
{
  "crane_data": [
    {
      "amplitude": 50.0,
      "assetId": 373,
      "height": 60.0,
      "moment": 396.84305,
      "monitorTime": "2025-11-12 17:07:35",
      "obliguity": 0.25,
      "rotation": 0.0,
      "weight": 13.91,
      "windSpeed": 9.69
    }
  ]
}
```

- `crane_data` 必须恰好 20 条对象。
- 必需特征列：`weight`、`amplitude`、`obliguity`、`windSpeed`、`moment`、`height`、`rotation`。
- 完整请求样例见 `sample_crane_request.json`。

**成功响应 200**

```json
{
  "status": "success",
  "request_info": {
    "safety_count": 10,
    "warning_count": 0,
    "danger_count": 0
  },
  "last_10_safety_results": [
    {
      "data_index": 11,
      "safety_status": "安全",
      "confidence": 0.9312,
      "prob_distribution": {
        "安全": 0.9312,
        "预警": 0.0521,
        "危险": 0.0167
      }
    }
  ]
}
```

- `last_10_safety_results` 固定 10 条，`data_index` 为 11~20（对应输入序列后 10 个位置）。
- 当前模型对所有后 10 位输出同一组类别概率（序列级分类），因此 10 条的安全状态与置信度相同，`request_info` 为对应计数。

**错误响应**

| 状态码 | 场景 | 响应 |
| --- | --- | --- |
| 400 | 非 JSON / 缺少 `crane_data` | `{"status":"error","error":"请求格式错误，需包含'crane_data'字段（20条塔吊运行数据列表）"}` |
| 400 | 数据不是数组 | `{"status":"error","error":"'crane_data'必须是包含20条数据的数组"}` |
| 400 | 数据条数不是 20 | `{"status":"error","error":"塔吊数据数量错误，需传入20条，实际传入N条"}` |
| 400 | 缺少必需特征列 | `{"status":"error","error":"数据预处理失败：缺少必需特征列，需包含：..."}` |
| 503 | 预测模型未加载 | `{"status":"error","error":"塔吊安全预测模型未加载..."}` |
| 500 | 其他预测异常 | `{"status":"error","error":"预测失败：<原因>"}` |

**调用示例（PowerShell）**

```powershell
$body = Get-Content .\sample_crane_request.json -Raw -Encoding UTF8
Invoke-RestMethod -Uri http://localhost:5000/crane_safety -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

---

## 4. 模型文件与加载顺序

服务启动时按以下顺序加载，任一模型失败不会阻止服务启动，只会在 `/health` 中记录错误，并在调用相关接口时返回 503：

1. 安全帽检测：ModelScope `iic/cv_tinynas_object-detection_damoyolo_safety-helmet`
2. 安全衣检测：本地 `model/last.pt`（Ultralytics `YOLO`）
3. 吸烟检测：ModelScope `iic/cv_tinynas_object-detection_damoyolo_cigarette`
4. 明火检测：ModelScope `iic/cv_tinynas_object-detection_damoyolo_smokefire`
5. 塔吊预测：`enhanced_crane_model_v4.h5` + `scaler_params.npy` + `label_classes.npy`

安全衣模型权重 `last.pt` 需要放置于 `AIRecognize/model/last.pt`。