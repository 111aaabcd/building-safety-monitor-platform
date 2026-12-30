# -*- coding: utf-8 -*-
"""生成符合任务书列结构的合成塔吊 CSV，仅用于数据预处理检查/训练脚本冒烟测试。

真实训练请把课程资料中的 tower_crane_data.csv 放到项目根目录。
用法：
  python tools/make_sample_crane_csv.py sample_data/tower_crane_data.sample.csv
"""
import csv
import os
import random
import sys
from datetime import datetime, timedelta

FEATURES = ["weight", "amplitude", "obliguity", "windSpeed", "moment", "height", "rotation"]


def generate(output_path, rows=600, seed=42):
    rng = random.Random(seed)
    os.makedirs(os.path.dirname(os.path.abspath(output_path)), exist_ok=True)
    start = datetime(2025, 11, 12, 17, 0, 0)
    fieldnames = ["monitorTime", "assetId"] + FEATURES + ["安全状态"]
    with open(output_path, "w", newline="", encoding="utf-8-sig") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        for i in range(rows):
            # 周期性负载变化，保证连续 20 条中能看到类别迁移
            phase = (i % 120) / 120.0
            weight = round(max(5.0, 10.0 + 6.0 * phase + rng.gauss(0, 1.2)), 2)
            amplitude = round(max(20.0, 42.0 + 6.0 * phase + rng.gauss(0, 1.0)), 2)
            wind = round(max(0.5, 6.0 + 4.0 * phase + rng.gauss(0, 1.0)), 2)
            obliquity = round(min(2.0, max(0.02, 0.25 + 0.55 * phase + rng.gauss(0, 0.12))), 2)
            moment = round(weight * amplitude * 0.62 + rng.gauss(0, 6.0), 2)
            height = round(55.0 + rng.gauss(0, 5.0), 2)
            rotation = round((i * 11.0) % 360.0, 2)

            if moment > 470 or wind > 11.8 or weight > 17.5:
                status = "危险"
            elif moment > 410 or wind > 10.3 or weight > 16.0:
                status = "预警"
            else:
                status = "安全"

            writer.writerow({
                "monitorTime": (start + timedelta(seconds=3 * i)).strftime("%Y-%m-%d %H:%M:%S"),
                "assetId": 373,
                "weight": weight,
                "amplitude": amplitude,
                "obliguity": obliquity,
                "windSpeed": wind,
                "moment": moment,
                "height": height,
                "rotation": rotation,
                "安全状态": status,
            })
    print("generated", output_path, "rows=", rows)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "sample_data/tower_crane_data.sample.csv"
    generate(out)