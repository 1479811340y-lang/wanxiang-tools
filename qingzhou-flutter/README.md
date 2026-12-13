# 轻舟 iOS

轻舟是基于 Flutter + sing-box 的 iOS Packet Tunnel 客户端工程。

## 当前功能
- 导入订阅 URL、单条/多条分享链接
- sing-box 支持的分享链接与协议由核心解析
- 节点列表、节点选择、连接/断开
- iOS Network Extension Packet Tunnel 集成脚本
- 本地保存订阅地址

## 重要说明
核心来自 sing_box Flutter 插件，基于 sing-box。插件支持 VLESS、VMess、Trojan、Shadowsocks、Hysteria2、TUIC、WireGuard、AnyTLS、SOCKS、HTTP 等；不支持 SSR。订阅格式支持 plain/base64、JSON 和 SIP008。具体兼容性以 sing-box 当前核心为准。

本项目当前通过手动刷新订阅；后台自动刷新、测速展示、复杂 Clash YAML 配置导入尚未实现。不要将 UI 中显示的状态当作未经测试的生产级可用性保证。

## 构建
GitHub Actions 工作流 `.github/workflows/qingzhou-unsigned-ipa.yml` 生成未签名 IPA。用户需使用具备 Network Extension / Packet Tunnel 权限的描述文件重新签名安装。主 App 与扩展需使用同一 Team，并配置 App Group `group.com.qingzhou.ios`。
