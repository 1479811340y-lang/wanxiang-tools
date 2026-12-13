# 轻舟 iOS

全中文 iOS 节点管理客户端工程起点。界面参考常见代理客户端的信息层级，不复制第三方商标或素材。

## 当前阶段
- SwiftUI 中文界面：首页、订阅、设置。
- 订阅地址本地保存、手动拉取文本预览。
- 自动刷新频率设置（后台刷新调度仍待完善）。
- Packet Tunnel Extension 工程骨架。

**重要：当前不是可用代理客户端。** 尚未接入协议核心、订阅格式解析、真实节点测速和 Packet Tunnel 转发实现；连接按钮不会伪装成已连接。

## GitHub Actions 签名构建
在仓库 Settings → Secrets and variables → Actions 添加：
- `IOS_CERTIFICATE_BASE64`：P12 文件的 Base64 内容
- `IOS_CERTIFICATE_PASSWORD`：P12 密码
- `IOS_APP_PROFILE_BASE64`：主 App provisioning profile 的 Base64 内容
- `IOS_TUNNEL_PROFILE_BASE64`：Packet Tunnel extension provisioning profile 的 Base64 内容
- `IOS_TEAM_ID`：Apple Developer Team ID

不要把证书、私钥或密码提交到仓库。当前 workflow 需要上述 secrets 才能生成签名 IPA。

## 构建
在 Actions 中手动运行「轻舟 iOS IPA」。构建成功后从 workflow artifact 下载 IPA。
