import SwiftUI

struct MainView: View {
    var body: some View {
        TabView {
            HomeView().tabItem { Label("首页", systemImage: "paperplane") }
            SubscriptionsView().tabItem { Label("订阅", systemImage: "arrow.triangle.2.circlepath") }
            SettingsView().tabItem { Label("设置", systemImage: "gearshape") }
        }
        .tint(.blue)
    }
}

struct HomeView: View {
    @State private var selected = "尚未选择节点"
    var body: some View {
        NavigationStack {
            List {
                Section {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("轻舟").font(.largeTitle.bold())
                        Text("连接功能正在开发，当前版本不会建立 VPN 隧道。")
                            .font(.footnote).foregroundStyle(.secondary)
                    }.padding(.vertical, 8)
                }
                Section("当前节点") {
                    Text(selected)
                    Text("导入订阅后，解析出的节点将在这里显示。")
                        .font(.footnote).foregroundStyle(.secondary)
                }
            }.navigationTitle("首页")
        }
    }
}

struct SubscriptionsView: View {
    @AppStorage("qingzhou.subscriptions") private var stored = "[]"
    @State private var address = ""
    @State private var message = ""
    @State private var isLoading = false
    private var links: [String] { (try? JSONDecoder().decode([String].self, from: Data(stored.utf8))) ?? [] }

    var body: some View {
        NavigationStack {
            Form {
                Section("添加共享订阅") {
                    TextField("粘贴 https:// 订阅地址", text: $address)
                        .textInputAutocapitalization(.never).keyboardType(.URL)
                    Button("添加订阅") { add() }
                }
                Section("我的订阅") {
                    if links.isEmpty { Text("还没有订阅地址").foregroundStyle(.secondary) }
                    ForEach(links, id: \.self) { link in
                        VStack(alignment: .leading, spacing: 6) {
                            Text(URL(string: link)?.host ?? "订阅").font(.headline)
                            Text(link).font(.caption).foregroundStyle(.secondary).lineLimit(2)
                            Button("手动刷新") { Task { await refresh(link) } }
                                .disabled(isLoading)
                        }.padding(.vertical, 4)
                    }.onDelete(perform: remove)
                }
                if !message.isEmpty { Section("状态") { Text(message).font(.footnote) } }
            }.navigationTitle("订阅管理")
        }
    }

    private func add() {
        let s = address.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let u = URL(string: s), ["http", "https"].contains(u.scheme?.lowercased() ?? ""), u.host != nil else {
            message = "请输入有效的 HTTPS 或 HTTP 订阅地址"; return
        }
        var a = links; guard !a.contains(s) else { message = "该订阅已存在"; return }
        a.append(s); save(a); address = ""; message = "订阅地址已保存"
    }
    private func remove(at offsets: IndexSet) { var a = links; a.remove(atOffsets: offsets); save(a) }
    private func save(_ a: [String]) { if let d = try? JSONEncoder().encode(a) { stored = String(decoding: d, as: UTF8.self) } }
    @MainActor private func refresh(_ link: String) async {
        guard let url = URL(string: link) else { return }
        isLoading = true; defer { isLoading = false }
        do {
            var req = URLRequest(url: url); req.timeoutInterval = 20
            let (data, response) = try await URLSession.shared.data(for: req)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else { message = "刷新失败：服务器响应异常"; return }
            message = "已获取订阅内容（\(data.count) 字节）。协议解析与节点导入尚未接入。"
        } catch { message = "刷新失败：\(error.localizedDescription)" }
    }
}

struct SettingsView: View {
    @AppStorage("qingzhou.autoRefresh") private var autoRefresh = true
    @AppStorage("qingzhou.interval") private var interval = 6
    var body: some View {
        NavigationStack {
            Form {
                Section("订阅更新") {
                    Toggle("自动刷新订阅", isOn: $autoRefresh)
                    Picker("刷新间隔", selection: $interval) {
                        Text("每 1 小时").tag(1); Text("每 6 小时").tag(6)
                        Text("每 12 小时").tag(12); Text("每天").tag(24)
                    }.disabled(!autoRefresh)
                }
                Section("关于轻舟") {
                    LabeledContent("版本", value: "开发预览")
                    Text("后台自动刷新、协议解析、节点测速和真实 VPN 连接将在后续阶段接入。iOS 后台任务受系统调度限制，不能保证精确到点刷新。")
                        .font(.footnote).foregroundStyle(.secondary)
                }
            }.navigationTitle("设置")
        }
    }
}
