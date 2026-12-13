import NetworkExtension

final class PacketTunnelProvider: NEPacketTunnelProvider {
    override func startTunnel(options: [String : NSObject]?, completionHandler: @escaping (Error?) -> Void) {
        // 安全占位：未接入经过验证的代理协议核心前，不创建虚假的连接状态。
        let error = NSError(domain: "QingZhou", code: 1, userInfo: [NSLocalizedDescriptionKey: "代理核心尚未集成，当前版本不能建立 VPN 连接。"])
        completionHandler(error)
    }
    override func stopTunnel(with reason: NEProviderStopReason, completionHandler: @escaping () -> Void) {
        completionHandler()
    }
}
