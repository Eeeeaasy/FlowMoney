# 第三方组件

准备脚本只下载 dependencies.json 列出的文件，按 SHA-256 校验。上游发布文件与运行时缓存不加入 Git。

| 组件 | 来源 | 用途 |
| --- | --- | --- |
| tess-two 9.1.0 | [rmtheis/tess-two](https://github.com/rmtheis/tess-two) | Android OCR 与图像处理，包含原生库 |
| tessdata 3.04.00 | [tesseract-ocr/tessdata](https://github.com/tesseract-ocr/tessdata/tree/3.04.00) | 中文简体和英文识别数据 |
| ONNX Runtime Web 1.17.3 | [Microsoft ONNX Runtime](https://github.com/microsoft/onnxruntime/tree/v1.17.3) | WASM 推理 |
| u2netp.onnx | [rembg 模型发布](https://github.com/danielgatis/rembg/releases/tag/v0.0.0) · [U²-Net](https://github.com/xuebinqin/U-2-Net) | 照片前景分割 |

仓库保留了项目随附的 [Apache 2.0 文本](bundle/assets/LICENSE-APACHE.txt) 和 [数据说明](bundle/assets/NOTICE.txt)。第三方代码、原生库、权重及品牌图形各自受其原始许可或权利约束。公开再分发前需另行核对各组件的完整声明和授权。
