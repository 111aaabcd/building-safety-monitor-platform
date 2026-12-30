# -*- coding: utf-8 -*-
"""AIRecognize 接口契约联调测试（桩模型模式，不依赖 TensorFlow/ModelScope/GPU）。

运行：
  AIRECOGNIZE_STUB_MODELS=1 python tools/verify_api.py
或直接：
  python tools/verify_api.py
"""
import io
import json
import os
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))
os.environ["AIRECOGNIZE_STUB_MODELS"] = "1"

import main  # noqa: E402

RESULTS = []


def check(name, cond, detail=""):
    RESULTS.append((name, bool(cond)))
    print("%s %s%s" % ("PASS" if cond else "FAIL", name, (" :: " + str(detail)) if detail else ""))


def make_png(width=64, height=64):
    from PIL import Image

    img = Image.new("RGB", (width, height), (120, 160, 200))
    buf = io.BytesIO()
    img.save(buf, format="PNG")
    buf.seek(0)
    return buf


def post_detect(client, types, filename="test.png", data=None):
    form = {"type": [str(t) for t in types]} if types is not None else {}
    file_tuple = (data if data is not None else make_png(), filename) if filename is not None else None
    if file_tuple is not None:
        form["image"] = file_tuple
    return client.post("/detect", data=form, content_type="multipart/form-data")


def load_sample():
    with open(ROOT / "sample_crane_request.json", "r", encoding="utf-8") as f:
        return json.load(f)


def main_tests():
    client = main.app.test_client()

    # ---------- health ----------
    r = client.get("/health")
    body = r.get_json()
    check("health 200 & stub mode", r.status_code == 200 and body.get("status") == "ok" and body.get("stub_mode") is True, body)
    check("health all models loaded (stub)", all(body.get("models", {}).values()) and len(body.get("models", {})) == 5, body.get("models"))

    # ---------- /detect 参数校验 ----------
    r = post_detect(client, [1], filename=None)
    check("detect missing image -> 400", r.status_code == 400 and "图片" in r.get_json().get("error", ""), r.get_json())

    r = post_detect(client, [])
    check("detect missing type -> 400", r.status_code == 400 and "检测类型" in r.get_json().get("error", ""), r.get_json())

    r = client.post("/detect", data={"type": ["1"], "image": (io.BytesIO(b"not-an-image"), "bad.png")},
                    content_type="multipart/form-data")
    check("detect invalid image -> 400", r.status_code == 400 and "有效" in r.get_json().get("error", ""), r.get_json())

    r = post_detect(client, [9])
    check("detect unsupported type -> 400", r.status_code == 400 and "不支持" in r.get_json().get("error", ""), r.get_json())

    # ---------- /detect 单类型 ----------
    r = post_detect(client, [1])
    body = r.get_json()
    ok = (r.status_code == 200 and isinstance(body, list) and len(body) == 1 and
          body[0]["type"] == 1 and body[0]["detection_name"] == "未戴安全帽" and
          body[0]["total_objects"] == 2 and body[0]["valid_count"] == 1 and
          len(body[0]["boxes"]) == 1 and abs(body[0]["boxes"][0]["confidence"] - 0.95) < 1e-6 and
          set(body[0]["boxes"][0].keys()) == {"x1", "y1", "x2", "y2", "confidence"})
    check("detect type=1 helmet response schema", ok, body)

    r = post_detect(client, [2])
    body = r.get_json()
    ok = (r.status_code == 200 and len(body) == 1 and body[0]["type"] == 2 and
          body[0]["detection_name"] == "未穿安全衣" and body[0]["total_objects"] == 2 and
          body[0]["valid_count"] == 1 and abs(body[0]["boxes"][0]["confidence"] - 0.82) < 1e-6)
    check("detect type=2 vest nor_cloths filter", ok, body)

    r = post_detect(client, [3])
    body = r.get_json()
    ok = (r.status_code == 200 and len(body) == 1 and body[0]["type"] == 3 and
          body[0]["detection_name"] == "吸烟" and body[0]["total_objects"] == 2 and
          body[0]["valid_count"] == 2 and len(body[0]["boxes"]) == 2)
    check("detect type=3 smoking response", ok, body)

    r = post_detect(client, [6])
    body = r.get_json()
    ok = (r.status_code == 200 and len(body) == 1 and body[0]["type"] == 6 and
          body[0]["detection_name"] == "明火" and body[0]["total_objects"] == 2 and
          body[0]["valid_count"] == 1 and abs(body[0]["boxes"][0]["confidence"] - 0.91) < 1e-6)
    check("detect type=6 fire response", ok, body)

    # ---------- /detect 多类型 ----------
    r = post_detect(client, [1, 2, 3, 6])
    body = r.get_json()
    check("detect multi types -> 4 ordered results",
          r.status_code == 200 and isinstance(body, list) and [x["type"] for x in body] == [1, 2, 3, 6],
          [x.get("type") for x in body] if isinstance(body, list) else body)

    # ---------- /crane_safety 参数校验 ----------
    sample = load_sample()
    r = client.post("/crane_safety", data=json.dumps({"foo": []}), content_type="application/json")
    check("crane missing crane_data -> 400", r.status_code == 400 and r.get_json().get("status") == "error", r.get_json())

    bad = {"crane_data": sample["crane_data"][:19]}
    r = client.post("/crane_safety", json=bad)
    check("crane 19 rows -> 400 with count", r.status_code == 400 and "19" in r.get_json().get("error", ""), r.get_json())

    missing_feature = {"crane_data": [dict(row) for row in sample["crane_data"]]}
    for row in missing_feature["crane_data"]:
        row.pop("moment")
    r = client.post("/crane_safety", json=missing_feature)
    check("crane missing feature -> 400", r.status_code == 400 and "数据预处理失败" in r.get_json().get("error", ""), r.get_json())

    non_numeric = {"crane_data": [dict(row) for row in sample["crane_data"]]}
    non_numeric["crane_data"][0]["weight"] = "abc"
    r = client.post("/crane_safety", json=non_numeric)
    check("crane non-numeric -> 400", r.status_code == 400 and "数据预处理失败" in r.get_json().get("error", ""), r.get_json())

    not_dict = {"crane_data": [1] * 20}
    r = client.post("/crane_safety", json=not_dict)
    check("crane rows must be objects -> 400", r.status_code == 400 and "对象" in r.get_json().get("error", ""), r.get_json())

    # ---------- /crane_safety 正常预测 ----------
    r = client.post("/crane_safety", json=sample)
    body = r.get_json()
    results = body.get("last_10_safety_results", [])
    ok = (r.status_code == 200 and body.get("status") == "success" and
          body.get("request_info") == {"safety_count": 10, "warning_count": 0, "danger_count": 0} and
          len(results) == 10 and [x["data_index"] for x in results] == list(range(11, 21)) and
          all(x["safety_status"] == "安全" for x in results) and
          all(abs(sum(x["prob_distribution"].values()) - 1.0) < 1e-6 for x in results) and
          all(0 <= x["confidence"] <= 1 for x in results))
    check("crane sample -> all safe 10 results", ok, body.get("request_info"))

    # 预警 & 危险分支
    warn = {"crane_data": [dict(row, moment=440.0, windSpeed=13.0, amplitude=52.0) for row in sample["crane_data"]]}
    r = client.post("/crane_safety", json=warn)
    body = r.get_json()
    check("crane warning branch -> warning_count 10",
          r.status_code == 200 and body["request_info"] == {"safety_count": 0, "warning_count": 10, "danger_count": 0} and
          all(x["safety_status"] == "预警" for x in body["last_10_safety_results"]), body.get("request_info"))

    danger = {"crane_data": [dict(row, moment=500.0) for row in sample["crane_data"]]}
    r = client.post("/crane_safety", json=danger)
    body = r.get_json()
    check("crane danger branch -> danger_count 10",
          r.status_code == 200 and body["request_info"] == {"safety_count": 0, "warning_count": 0, "danger_count": 10} and
          all(x["safety_status"] == "危险" for x in body["last_10_safety_results"]), body.get("request_info"))

    # ---------- 未加载真实模型时的降级行为（子进程） ----------
    code = r'''
import io, json, os, sys
os.environ.pop("AIRECOGNIZE_STUB_MODELS", None)
sys.path.insert(0, r"%s")
import main
from PIL import Image
c = main.app.test_client()
buf = io.BytesIO(); Image.new("RGB", (20, 20), (1, 2, 3)).save(buf, "PNG"); buf.seek(0)
r1 = c.post("/detect", data={"type": ["6"], "image": (buf, "x.png")}, content_type="multipart/form-data")
with open(r"%s", "r", encoding="utf-8") as f: sample = json.load(f)
r2 = c.post("/crane_safety", json=sample)
h = c.get("/health").get_json()
print(json.dumps({"detect_status": r1.status_code, "crane_status": r2.status_code,
                  "models": h["models"], "error_keys": sorted(h["errors"].keys())}, ensure_ascii=False))
''' % (str(ROOT), str(ROOT / "sample_crane_request.json"))
    env = dict(os.environ)
    env.pop("AIRECOGNIZE_STUB_MODELS", None)
    proc = subprocess.run([sys.executable, "-c", code], capture_output=True, text=True, cwd=str(ROOT), env=env, timeout=120)
    try:
        info = json.loads(proc.stdout.strip().splitlines()[-1]) if proc.stdout.strip() else {}
    except Exception:
        info = {"parse_error": proc.stdout[-500:], "stderr": proc.stderr[-500:]}
    ok = (proc.returncode == 0 and info.get("detect_status") == 503 and info.get("crane_status") == 503 and
          info.get("models") == {"helmet": False, "vest": False, "smoking": False, "fire": False, "crane": False} and
          info.get("error_keys") == ["crane", "fire", "helmet", "smoking", "vest"])
    check("no models -> Flask starts, endpoints return 503", ok, info)

    passed = sum(1 for _, ok in RESULTS if ok)
    print("\n===== AI API RESULT: %d/%d passed =====" % (passed, len(RESULTS)))
    return 0 if passed == len(RESULTS) else 1


if __name__ == "__main__":
    sys.exit(main_tests())