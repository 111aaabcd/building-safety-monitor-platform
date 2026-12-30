# model 目录

请将课程资料“Python依赖配置”中的 `last.pt`（安全衣检测 UII 权重）放到本目录：

```text
AIRecognize/model/last.pt
```

`last.pt` 由任务书中的 `Liberty2023/cloths_detect` 安全衣模型训练得到，类别中包含 `nor_cloths`（未穿安全衣）。
当前仓库未随附该二进制权重；缺失时 `main.py` 仍可启动，但 `/detect` 的 `type=2` 会返回 503 和明确错误，`/health` 可查看加载状态。