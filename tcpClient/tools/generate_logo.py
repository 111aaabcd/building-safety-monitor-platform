# -*- coding: utf-8 -*-
"""使用标准库生成 160x160 的平台 Logo PNG（无需 Pillow）。"""
import struct
import zlib
from pathlib import Path

W = H = 160


def put_px(buf, x, y, color):
    if 0 <= x < W and 0 <= y < H:
        i = (y * W + x) * 4
        buf[i:i + 4] = bytes(color)


def rounded_mask(x, y, left, top, right, bottom, radius):
    if x < left or x > right or y < top or y > bottom:
        return False
    cx = min(max(x, left + radius), right - radius)
    cy = min(max(y, top + radius), bottom - radius)
    return (x - cx) ** 2 + (y - cy) ** 2 <= radius ** 2


buf = bytearray(W * H * 4)
for y in range(H):
    for x in range(W):
        if rounded_mask(x, y, 6, 6, W - 7, H - 7, 30):
            t = x / (W - 1)
            r = int(76 + (118 - 76) * t)
            g = int(110 + (75 - 110) * t)
            b = int(245 + (200 - 245) * t)
            put_px(buf, x, y, (r, g, b, 255))

WHITE = (255, 255, 255, 255)
LIGHT = (224, 235, 255, 255)


def line(x1, y1, x2, y2, width=6, color=WHITE):
    steps = max(abs(x2 - x1), abs(y2 - y1), 1)
    for s in range(steps + 1):
        x = round(x1 + (x2 - x1) * s / steps)
        y = round(y1 + (y2 - y1) * s / steps)
        for dx in range(-width // 2, width // 2 + 1):
            for dy in range(-width // 2, width // 2 + 1):
                if dx * dx + dy * dy <= (width / 2 + 0.6) ** 2:
                    put_px(buf, x + dx, y + dy, color)


# 塔吊主体
line(64, 38, 64, 122, 8)
line(64, 122, 40, 122, 6)
line(64, 122, 88, 122, 6)
line(38, 56, 126, 56, 7)
line(64, 38, 38, 56, 4)
line(64, 38, 92, 56, 4)
line(48, 56, 64, 38, 3, LIGHT)
line(64, 56, 80, 38, 3, LIGHT)
line(118, 56, 118, 94, 3)
line(108, 94, 128, 94, 5)
line(64, 86, 86, 86, 5)  # 驾驶室
line(46, 62, 56, 76, 4)
line(56, 76, 46, 90, 4)
line(56, 76, 72, 76, 4)
# 底部地面
line(28, 134, 132, 134, 4, LIGHT)

raw = bytearray()
for y in range(H):
    raw.append(0)
    raw.extend(buf[y * W * 4:(y + 1) * W * 4])


def chunk(tag, data):
    return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)


png = b'\x89PNG\r\n\x1a\n'
png += chunk(b'IHDR', struct.pack('>IIBBBBB', W, H, 8, 6, 0, 0, 0))
png += chunk(b'IDAT', zlib.compress(bytes(raw), 9))
png += chunk(b'IEND', b'')

out = Path(__file__).resolve().parent.parent / 'public' / 'img' / 'logo.png'
out.parent.mkdir(parents=True, exist_ok=True)
out.write_bytes(png)
print('generated', out, len(png), 'bytes')