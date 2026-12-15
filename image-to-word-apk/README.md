# 图文识别转 Word（Android）

这是 Android 原生首版项目。中文 OCR 使用 Google ML Kit Chinese Text Recognition，在设备本地处理图片；导出为标准 DOCX 文件。

## 当前首版能力
- 相机拍照、相册选择图片
- 本地中文文字识别（首次需要下载模型）
- 识别结果可编辑校对
- 通过系统文件保存器导出 DOCX
- 不上传图片，不需要账号或服务器

## 当前限制
- 首版以文字识别为主，表格会按 OCR 识别顺序输出为文本行；复杂表格的单元格结构和原图布局尚未完整重建。不能把它当成高保真扫描件还原工具。
- OCR 识别准确度取决于清晰度、倾斜和光线，导出前请校对。
- 构建依赖 Google Maven / Maven Central 网络访问。

## 编译
在此目录执行：
`gradle assembleDebug`
APK 输出：`app/build/outputs/apk/debug/app-debug.apk`
