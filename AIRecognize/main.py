# -*- coding: utf-8 -*-
"""AIRecognize：多危险源图片识别 + 塔吊安全状态预测 Flask 服务。

接口：
  POST /detect        表单 image + 多个 type（1 未戴安全帽，2 未穿安全衣，3 吸烟，6 明火）
  POST /crane_safety  JSON {"crane_data": [20 条塔吊运行数据]}
  GET  /health        查看各模型加载状态

环境变量：
  AIRECOGNIZE_STUB_MODELS=1  使用确定性桩模型（仅用于无模型/无 GPU 时的接口联调，
                             不会下载真实模型，也不会返回真实识别结果）。
"""
import json
import logging
import os
from pathlib import Path

import numpy as np
import pandas as pd
from flask import Flask, jsonify, request
from PIL import Image, UnidentifiedImageError

BASE_DIR = Path(__file__).resolve().parent
MODEL_DIR = BASE_DIR / "model"
STUB_MODE = os.environ.get("AIRECOGNIZE_STUB_MODELS", "0").strip().lower() in ("1", "true", "yes", "on")

app = Flask(__name__)
app.config["JSON_AS_ASCII"] = False
if hasattr(app, "json"):
    app.json.ensure_ascii = False
logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s")
logger = logging.getLogger("airecognize")

# -------------------------- 检测配置 --------------------------
DETECTION_CONFIG = {
    1: {"name": "未戴安全帽", "confidence_threshold": 0.5},
    2: {"name": "未穿安全衣", "base_confidence": 0.5, "unsafe_confidence": 0.65},
    3: {"name": "吸烟", "confidence_threshold": 0.5},
    6: {"name": "明火", "confidence_threshold": 0.5},
}

# 模型全局变量（Flask 启动时初始化）
helmet_model = None
safety_vest_model = None
smoking_model = None
fire_model = None
crane_predictor = None
MODEL_LOAD_ERRORS = {}


class ModelUnavailableError(RuntimeError):
    """模型未加载成功（依赖缺失、权重缺失或初始化报错）。"""


# -------------------------- 1. 模型加载 --------------------------
def _load_modelscope_pipeline(model_id):
    from modelscope.pipelines import pipeline
    from modelscope.utils.constant import Tasks

    return pipeline(
        Tasks.domain_specific_object_detection,
        model=model_id,
        trust_remote_code=True,
    )


class _StubModelScopeModel(object):
    """与 ModelScope pipeline 返回结构一致的确定性桩模型。"""

    is_stub = True

    def __init__(self, mode):
        self.mode = mode

    def __call__(self, image):
        if self.mode == "helmet":
            return {
                # 只有 person 属于允许标签（person/no safety hat），safety hat 用于验证标签过滤
                "labels": ["person", "safety hat"],
                "boxes": [[10.0, 10.0, 80.0, 120.0], [30.0, 40.0, 70.0, 90.0]],
                "scores": [0.95, 0.80],
            }
        if self.mode == "smoking":
            return {
                "labels": ["cigarette", "smoking"],
                "boxes": [[20.0, 30.0, 60.0, 70.0], [25.0, 35.0, 55.0, 65.0]],
                "scores": [0.88, 0.72],
            }
        if self.mode == "fire":
            return {
                "labels": ["fire", "smoke"],
                "boxes": [[15.0, 20.0, 90.0, 110.0], [40.0, 60.0, 70.0, 90.0]],
                "scores": [0.91, 0.60],
            }
        raise ValueError("未知桩模型类型: %s" % self.mode)


class _StubBox(object):
    def __init__(self, xyxy, conf, cls):
        self.xyxy = [[float(v) for v in xyxy]]
        self.conf = [float(conf)]
        self.cls = [int(cls)]


class _StubYoloResult(object):
    def __init__(self, boxes):
        self.boxes = boxes


class _StubVestModel(object):
    is_stub = True
    names = {0: "nor_cloths", 1: "cloths"}

    def __call__(self, img, conf=0.5):
        return [
            _StubYoloResult([
                _StubBox([30, 40, 90, 140], 0.82, 0),
                _StubBox([8, 8, 25, 25], 0.30, 1),
            ])
        ]


class _StubCranePredictor(object):
    """确定性桩预测器：仅用于接口联调，不代替真实训练模型。"""

    is_stub = True
    feature_names = ["weight", "amplitude", "obliguity", "windSpeed", "moment", "height", "rotation"]

    def __init__(self):
        self.classes = ["安全", "预警", "危险"]
        self.seq_length = 20

    def predict_last_10(self, crane_data_df):
        missing = [c for c in self.feature_names if c not in crane_data_df.columns]
        if missing:
            raise ValueError("缺少必需特征列，需包含：%s" % self.feature_names)
        if len(crane_data_df) != self.seq_length:
            raise ValueError("塔吊数据数量错误，需传入%d条，实际传入%d条" % (self.seq_length, len(crane_data_df)))
        try:
            numeric = crane_data_df[self.feature_names].apply(pd.to_numeric, errors="coerce")
        except Exception as exc:
            raise ValueError("塔吊数据包含非数值字段: %s" % exc)
        if numeric.isna().any().any():
            raise ValueError("塔吊数据存在空值或非数值")

        row = numeric.iloc[-1]
        moment = float(row["moment"])
        wind_speed = float(row["windSpeed"])
        amplitude = float(row["amplitude"])
        if moment > 450 or wind_speed > 15 or amplitude > 60:
            status = "危险"
            probs = {"安全": 0.05, "预警": 0.15, "危险": 0.80}
        elif moment > 420 or wind_speed > 12 or amplitude > 55:
            status = "预警"
            probs = {"安全": 0.20, "预警": 0.70, "危险": 0.10}
        else:
            status = "安全"
            probs = {"安全": 0.90, "预警": 0.07, "危险": 0.03}

        last_10 = []
        for idx in range(10, 20):
            last_10.append({
                "data_index": idx + 1,
                "safety_status": status,
                "confidence": probs[status],
                "prob_distribution": dict(probs),
            })
        counts = {
            "安全": sum(1 for r in last_10 if r["safety_status"] == "安全"),
            "预警": sum(1 for r in last_10 if r["safety_status"] == "预警"),
            "危险": sum(1 for r in last_10 if r["safety_status"] == "危险"),
        }
        return last_10, counts


class CraneSafetyPredictor(object):
    """塔吊安全状态预测器，封装模型加载、数据预处理和预测逻辑。"""

    FEATURE_NAMES = ["weight", "amplitude", "obliguity", "windSpeed", "moment", "height", "rotation"]
    LABEL_NAMES = ["安全", "预警", "危险"]

    def __init__(self, model_path=None, scaler_path=None, label_path=None, seq_length=20):
        try:
            from tensorflow.keras.models import load_model
        except Exception as exc:
            raise ImportError("加载塔吊模型需要 tensorflow，请先执行 pip install -r requirements.txt") from exc

        model_path = Path(model_path) if model_path else BASE_DIR / "enhanced_crane_model_v4.h5"
        scaler_path = Path(scaler_path) if scaler_path else BASE_DIR / "scaler_params.npy"
        label_path = Path(label_path) if label_path else BASE_DIR / "label_classes.npy"
        for path in (model_path, scaler_path, label_path):
            if not path.is_file():
                raise FileNotFoundError("缺少塔吊预测模型文件: %s" % path)

        # 自定义损失函数必须与训练时一致；优先完整加载，失败时仅加载结构用于推理
        try:
            self.model = load_model(
                str(model_path),
                custom_objects={"weighted_focal_loss": self._weighted_focal_loss},
            )
        except Exception as first_error:
            logger.warning("完整加载塔吊模型失败，改为仅加载推理结构: %s", first_error)
            self.model = load_model(
                str(model_path),
                custom_objects={"weighted_focal_loss": self._weighted_focal_loss},
                compile=False,
            )

        scaler_params = np.load(str(scaler_path), allow_pickle=True).item()
        self.mean = np.asarray(scaler_params["mean"], dtype=np.float64)
        self.scale = np.asarray(scaler_params["scale"], dtype=np.float64)
        if self.mean.size != len(self.FEATURE_NAMES) or self.scale.size != len(self.FEATURE_NAMES):
            raise ValueError("scaler_params.npy 特征维度与模型不一致，应为 7 维")

        classes = np.load(str(label_path), allow_pickle=True)
        self.classes = [str(c) for c in list(classes)]
        self.seq_length = int(seq_length)
        logger.info("塔吊预测模型加载完成，支持类别：%s", self.classes)

    @staticmethod
    def _weighted_focal_loss(y_true, y_pred):
        import tensorflow as tf

        # 危险类 0.5，预警类 0.4，安全类 0.1
        alpha = tf.where(
            tf.equal(y_true, 2),
            0.5,
            tf.where(tf.equal(y_true, 1), 0.4, 0.1),
        )
        gamma = 2.0
        ce_loss = tf.keras.losses.sparse_categorical_crossentropy(y_true, y_pred)
        pt = tf.exp(-ce_loss)
        return tf.reduce_mean(alpha * tf.pow(1 - pt, gamma) * ce_loss)

    def preprocess_data(self, crane_data_df):
        """预处理塔吊输入数据：提取特征 → 标准化 → 生成固定长度时序序列。"""
        if not isinstance(crane_data_df, pd.DataFrame):
            raise ValueError("塔吊数据必须是 DataFrame")
        missing = [c for c in self.FEATURE_NAMES if c not in crane_data_df.columns]
        if missing:
            raise ValueError("缺少必需特征列，需包含：%s" % self.FEATURE_NAMES)
        if len(crane_data_df) != self.seq_length:
            raise ValueError("塔吊数据数量错误，需传入%d条，实际传入%d条" % (self.seq_length, len(crane_data_df)))

        try:
            numeric = crane_data_df[self.FEATURE_NAMES].apply(pd.to_numeric, errors="coerce")
        except Exception as exc:
            raise ValueError("塔吊数据包含非数值内容: %s" % exc)
        if numeric.isna().any().any():
            raise ValueError("塔吊数据存在空值或非数值")
        values = numeric.values.astype(np.float64)
        if np.any(self.scale == 0):
            raise ValueError("scaler_params.npy 中存在 scale=0，无法标准化")
        scaled_data = (values - self.mean) / self.scale
        if not np.all(np.isfinite(scaled_data)):
            raise ValueError("塔吊数据标准化后出现 NaN/Inf")
        return scaled_data.reshape(1, self.seq_length, len(self.FEATURE_NAMES)).astype(np.float32)

    def predict_last_10(self, crane_data_df):
        """预测 20 条数据中“后 10 条”对应的安全状态。"""
        sequence = self.preprocess_data(crane_data_df)
        pred_probs = np.asarray(self.model.predict(sequence, verbose=0))[0].astype(np.float64)
        if pred_probs.size != len(self.classes):
            raise ValueError("模型输出类别数与 label_classes.npy 不一致")
        pred_class_idx = int(np.argmax(pred_probs))
        pred_class = self.classes[pred_class_idx]
        classes = list(self.classes)

        def prob_of(name):
            return round(float(pred_probs[classes.index(name)]), 4) if name in classes else 0.0

        prob_distribution = {
            "安全": prob_of("安全"),
            "预警": prob_of("预警"),
            "危险": prob_of("危险"),
        }
        last_10_results = []
        for idx in range(10, 20):
            last_10_results.append({
                "data_index": idx + 1,
                "safety_status": pred_class,
                "confidence": round(float(pred_probs[pred_class_idx]), 4),
                "prob_distribution": dict(prob_distribution),
            })

        status_counts = {
            "安全": sum(1 for res in last_10_results if res["safety_status"] == "安全"),
            "预警": sum(1 for res in last_10_results if res["safety_status"] == "预警"),
            "危险": sum(1 for res in last_10_results if res["safety_status"] == "危险"),
        }
        return last_10_results, status_counts


def initialize_models():
    """Flask 启动时加载 4 个视觉模型与 1 个塔吊预测模型。"""
    global helmet_model, safety_vest_model, smoking_model, fire_model, crane_predictor
    MODEL_LOAD_ERRORS.clear()

    if STUB_MODE:
        helmet_model = _StubModelScopeModel("helmet")
        safety_vest_model = _StubVestModel()
        smoking_model = _StubModelScopeModel("smoking")
        fire_model = _StubModelScopeModel("fire")
        crane_predictor = _StubCranePredictor()
        logger.warning("AIRECOGNIZE_STUB_MODELS=1：当前使用确定性桩模型，仅用于接口联调，不代表真实识别/预测结果")
        return

    loaders = [
        ("helmet", "安全帽检测模型", lambda: _load_modelscope_pipeline(
            "iic/cv_tinynas_object-detection_damoyolo_safety-helmet")),
        ("vest", "安全衣检测模型", lambda: _load_safety_vest_model()),
        ("smoking", "吸烟检测模型", lambda: _load_modelscope_pipeline(
            "iic/cv_tinynas_object-detection_damoyolo_cigarette")),
        ("fire", "明火检测模型", lambda: _load_modelscope_pipeline(
            "iic/cv_tinynas_object-detection_damoyolo_smokefire")),
        ("crane", "塔吊安全预测模型", lambda: CraneSafetyPredictor()),
    ]
    targets = {
        "helmet": "helmet_model",
        "vest": "safety_vest_model",
        "smoking": "smoking_model",
        "fire": "fire_model",
        "crane": "crane_predictor",
    }
    values = {}
    for key, display_name, loader in loaders:
        try:
            values[targets[key]] = loader()
            logger.info("%s加载成功", display_name)
        except Exception as exc:
            message = "%s: %s" % (type(exc).__name__, exc)
            MODEL_LOAD_ERRORS[key] = message
            logger.error("%s加载失败：%s", display_name, message)

    helmet_model = values.get("helmet_model")
    safety_vest_model = values.get("safety_vest_model")
    smoking_model = values.get("smoking_model")
    fire_model = values.get("fire_model")
    crane_predictor = values.get("crane_predictor")


def _load_safety_vest_model():
    weights = MODEL_DIR / "last.pt"
    if not weights.is_file():
        raise FileNotFoundError("缺少安全衣模型权重: %s" % weights)
    try:
        from ultralytics import YOLO
    except Exception as exc:
        raise ImportError("加载安全衣模型需要 ultralytics，请先执行 pip install -r requirements.txt") from exc
    return YOLO(str(weights))


# -------------------------- 2. 检测工具函数 --------------------------
def format_box(box, score):
    """统一格式化目标检测框坐标。"""
    return {
        "x1": round(float(box[0]), 2),
        "y1": round(float(box[1]), 2),
        "x2": round(float(box[2]), 2),
        "y2": round(float(box[3]), 2),
        "confidence": round(float(score), 4),
    }


def _iter_modelscope_detections(result):
    """兼容 ModelScope pipeline 的 dict 与 list[dict] 两种返回形态。"""
    if isinstance(result, dict):
        labels = result.get("labels", []) or []
        boxes = result.get("boxes", []) or []
        scores = result.get("scores", []) or []
        for i in range(min(len(labels), len(boxes), len(scores))):
            yield labels[i], boxes[i], scores[i]
        return
    if isinstance(result, (list, tuple)):
        for item in result:
            if not isinstance(item, dict):
                continue
            label = item.get("label", item.get("labels"))
            box = item.get("box", item.get("boxes"))
            score = item.get("score", item.get("scores"))
            if isinstance(label, (list, tuple)) and len(label) == 1:
                label = label[0]
            if isinstance(box, (list, tuple)) and len(box) == 1 and isinstance(box[0], (list, tuple, np.ndarray)):
                box = box[0]
            if isinstance(score, (list, tuple, np.ndarray)) and len(score) == 1:
                score = score[0]
            if label is not None and box is not None and score is not None:
                yield label, box, score


def _require_model(model, key, display_name):
    if model is None:
        detail = MODEL_LOAD_ERRORS.get(key, "模型尚未初始化")
        raise ModelUnavailableError("%s未加载：%s" % (display_name, detail))
    return model


def process_helmet(image):
    """安全帽检测 (type=1)。"""
    model = _require_model(helmet_model, "helmet", "安全帽检测模型")
    result = model(image)
    items = list(_iter_modelscope_detections(result))
    valid_boxes = []
    for label, box, score in items:
        if float(score) >= DETECTION_CONFIG[1]["confidence_threshold"] and str(label) in ("person", "no safety hat"):
            valid_boxes.append(format_box(box, score))
    return {
        "type": 1,
        "detection_name": DETECTION_CONFIG[1]["name"],
        "total_objects": len(items),
        "valid_count": len(valid_boxes),
        "boxes": valid_boxes,
    }


def process_safety_vest(image):
    """安全衣检测 (type=2)。"""
    model = _require_model(safety_vest_model, "vest", "安全衣检测模型")
    rgb = np.array(image.convert("RGB"))
    if getattr(model, "is_stub", False):
        img = rgb
    else:
        import cv2

        img = cv2.cvtColor(rgb, cv2.COLOR_RGB2BGR)

    results = model(img, conf=DETECTION_CONFIG[2]["base_confidence"])
    if not isinstance(results, (list, tuple)):
        results = [results]

    valid_boxes = []
    total_objects = 0
    names = getattr(model, "names", {}) or {}
    for result in results:
        boxes = getattr(result, "boxes", None)
        if boxes is None:
            continue
        total_objects += len(boxes)
        for box in boxes:
            conf = float(box.conf[0])
            class_id = int(box.cls[0])
            class_name = names.get(class_id, str(class_id)) if isinstance(names, dict) else str(class_id)
            if class_name == "nor_cloths" and conf >= DETECTION_CONFIG[2]["unsafe_confidence"]:
                xyxy = box.xyxy[0]
                xyxy = xyxy.tolist() if hasattr(xyxy, "tolist") else list(xyxy)
                valid_boxes.append(format_box(xyxy, conf))
    return {
        "type": 2,
        "detection_name": DETECTION_CONFIG[2]["name"],
        "total_objects": total_objects,
        "valid_count": len(valid_boxes),
        "boxes": valid_boxes,
    }


def process_smoking(image):
    """吸烟检测 (type=3)。"""
    model = _require_model(smoking_model, "smoking", "吸烟检测模型")
    result = model(image)
    items = list(_iter_modelscope_detections(result))
    valid_boxes = []
    for label, box, score in items:
        if float(score) >= DETECTION_CONFIG[3]["confidence_threshold"] and str(label) in ("cigarette", "smoking"):
            valid_boxes.append(format_box(box, score))
    return {
        "type": 3,
        "detection_name": DETECTION_CONFIG[3]["name"],
        "total_objects": len(items),
        "valid_count": len(valid_boxes),
        "boxes": valid_boxes,
    }


def process_fire(image):
    """明火检测 (type=6)。"""
    model = _require_model(fire_model, "fire", "明火检测模型")
    result = model(image)
    items = list(_iter_modelscope_detections(result))
    valid_boxes = []
    for label, box, score in items:
        if float(score) >= DETECTION_CONFIG[6]["confidence_threshold"] and str(label).lower() == "fire":
            valid_boxes.append(format_box(box, score))
    return {
        "type": 6,
        "detection_name": DETECTION_CONFIG[6]["name"],
        "total_objects": len(items),
        "valid_count": len(valid_boxes),
        "boxes": valid_boxes,
    }


def detect_objects(image, detection_type):
    """统一检测入口。"""
    if detection_type == 1:
        return process_helmet(image)
    if detection_type == 2:
        return process_safety_vest(image)
    if detection_type == 3:
        return process_smoking(image)
    if detection_type == 6:
        return process_fire(image)
    raise ValueError("不支持的检测类型: %s" % detection_type)


# -------------------------- 3. API 接口 --------------------------
@app.route("/detect", methods=["POST"])
def detect():
    """多危险源图片检测：支持安全帽/安全衣/吸烟/明火。"""
    try:
        raw_types = request.form.getlist("type")
        detection_types = []
        for raw in raw_types:
            for piece in str(raw).split(","):
                piece = piece.strip()
                if piece:
                    detection_types.append(int(piece))
        image_file = request.files.get("image")

        if not image_file or image_file.filename == "":
            return jsonify({"error": "无效的图片输入，需上传图片文件"}), 400
        if not detection_types:
            return jsonify({"error": "未指定检测类型，需传递type参数（1=安全帽，2=安全衣，3=吸烟，6=明火）"}), 400
        unsupported = [t for t in detection_types if t not in DETECTION_CONFIG]
        if unsupported:
            return jsonify({"error": "不支持的检测类型: %s（仅支持 1/2/3/6）" % unsupported}), 400

        try:
            image = Image.open(image_file.stream)
            image.load()
            image = image.convert("RGB")
        except UnidentifiedImageError:
            return jsonify({"error": "上传文件不是有效的图片格式"}), 400
        except Exception:
            return jsonify({"error": "上传文件不是有效的图片格式"}), 400

        results = [detect_objects(image, dt) for dt in detection_types]
        return jsonify(results)
    except ModelUnavailableError as exc:
        return jsonify({"error": "检测失败：%s" % str(exc)}), 503
    except Exception as exc:
        return jsonify({"error": "检测失败：%s" % str(exc)}), 500


@app.route("/crane_safety", methods=["POST"])
def crane_safety_predict():
    """塔吊安全预测：接收 20 条 JSON 数据，返回后 10 条的安全状态。"""
    try:
        request_data = request.get_json(silent=True)
        if not isinstance(request_data, dict) or "crane_data" not in request_data:
            return jsonify({
                "status": "error",
                "error": "请求格式错误，需包含'crane_data'字段（20条塔吊运行数据列表）",
            }), 400

        crane_data_list = request_data["crane_data"]
        if not isinstance(crane_data_list, list):
            return jsonify({"status": "error", "error": "'crane_data'必须是包含20条数据的数组"}), 400
        if len(crane_data_list) != 20:
            return jsonify({
                "status": "error",
                "error": "塔吊数据数量错误，需传入20条，实际传入%s条" % len(crane_data_list),
            }), 400
        if any(not isinstance(item, dict) for item in crane_data_list):
            return jsonify({"status": "error", "error": "crane_data 每一项必须是对象"}), 400

        predictor = _require_model(crane_predictor, "crane", "塔吊安全预测模型")
        crane_data_df = pd.DataFrame(crane_data_list)
        last_10_results, status_counts = predictor.predict_last_10(crane_data_df)

        return jsonify({
            "status": "success",
            "request_info": {
                "safety_count": status_counts["安全"],
                "warning_count": status_counts["预警"],
                "danger_count": status_counts["危险"],
            },
            "last_10_safety_results": last_10_results,
        })
    except ModelUnavailableError as exc:
        return jsonify({"status": "error", "error": str(exc)}), 503
    except ValueError as exc:
        return jsonify({"status": "error", "error": "数据预处理失败：%s" % str(exc)}), 400
    except Exception as exc:
        return jsonify({"status": "error", "error": "预测失败：%s" % str(exc)}), 500


@app.route("/health", methods=["GET"])
def health():
    return jsonify({
        "status": "ok",
        "stub_mode": STUB_MODE,
        "models": {
            "helmet": helmet_model is not None,
            "vest": safety_vest_model is not None,
            "smoking": smoking_model is not None,
            "fire": fire_model is not None,
            "crane": crane_predictor is not None,
        },
        "errors": MODEL_LOAD_ERRORS,
    })


# 与任务书一致：模块加载（Flask 启动）时初始化模型
initialize_models()

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000, debug=False)