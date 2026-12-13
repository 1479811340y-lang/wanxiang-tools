import 'dart:async';
import 'package:flutter/cupertino.dart';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sing_box/sing_box.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await SingBox.instance.initialize(const SingBoxOptions(
    ios: SingBoxIosOptions(
      profileName: '轻舟',
      appGroup: 'group.com.qingzhou.ios',
      tunnelBundleIdentifier: 'com.qingzhou.ios.PacketTunnel',
    ),
  ));
  runApp(const QingZhouApp());
}

class QingZhouApp extends StatelessWidget {
  const QingZhouApp({super.key});
  @override
  Widget build(BuildContext context) => MaterialApp(
    title: '轻舟',
    debugShowCheckedModeBanner: false,
    theme: ThemeData(
      useMaterial3: true,
      colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF2878F0)),
      scaffoldBackgroundColor: const Color(0xFFF4F6FA),
      cardTheme: CardThemeData(color: Colors.white, elevation: 0,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18))),
    ),
    home: const HomePage(),
  );
}

class HomePage extends StatefulWidget {
  const HomePage({super.key});
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  int tab = 0;
  final input = TextEditingController();
  final subscription = TextEditingController();
  List<SingBoxServerConfig> servers = [];
  String? selectedId;
  String message = '尚未连接';
  bool busy = false;
  StreamSubscription? statusSub;
  SingBoxConnectionStatus status = SingBox.instance.status;

  @override
  void initState() {
    super.initState();
    _load();
    statusSub = SingBox.instance.watchConnectionStatus().listen((s) {
      if (mounted) setState(() => status = s);
    });
  }

  Future<void> _load() async {
    final p = await SharedPreferences.getInstance();
    input.text = p.getString('subscription') ?? '';
    try {
      final all = await SingBox.instance.getServerConfigs();
      if (mounted) setState(() => servers = all);
    } catch (_) {}
  }

  Future<void> _import() async {
    final raw = input.text.trim();
    if (raw.isEmpty) { _toast('请先粘贴节点链接或订阅地址'); return; }
    setState(() { busy = true; message = '正在获取订阅…'; });
    try {
      String content = raw;
      if (raw.startsWith('http://') || raw.startsWith('https://')) {
        final response = await http.get(Uri.parse(raw)).timeout(const Duration(seconds: 25));
        if (response.statusCode < 200 || response.statusCode >= 300) {
          throw Exception('订阅服务器返回 HTTP ${response.statusCode}');
        }
        content = response.body;
      }
      final imported = await SingBox.instance.importServerConfigs(content, subscriptionId: 'qingzhou-main');
      final all = await SingBox.instance.getServerConfigs();
      final prefs = await SharedPreferences.getInstance();
      await prefs.setString('subscription', raw);
      if (!mounted) return;
      setState(() {
        servers = all;
        selectedId = imported.isNotEmpty ? imported.first.id : null;
        message = '成功导入 ${imported.length} 个节点';
      });
      _toast('导入完成：${imported.length} 个节点');
    } catch (e) {
      if (mounted) setState(() => message = '导入失败：$e');
      _toast('导入失败：$e');
    } finally {
      if (mounted) setState(() => busy = false);
    }
  }

  Future<void> _connect() async {
    if (busy) return;
    setState(() => busy = true);
    try {
      if (status == SingBoxConnectionStatus.connected ||
          status == SingBoxConnectionStatus.connecting) {
        await SingBox.instance.disconnect();
        if (mounted) setState(() => message = '已断开');
      } else {
        if (servers.isEmpty) { _toast('请先导入节点'); return; }
        if (selectedId != null) {
          await SingBox.instance.setActiveServerConfig(selectedId!);
          await SingBox.instance.connectToActiveServer();
        } else {
          await SingBox.instance.connectToServers(servers);
        }
        if (mounted) setState(() => message = '连接成功');
      }
    } catch (e) {
      if (mounted) setState(() => message = '连接失败：$e');
      _toast('连接失败：$e');
    } finally {
      if (mounted) setState(() => busy = false);
    }
  }

  Future<void> _select(SingBoxServerConfig s) async {
    setState(() { selectedId = s.id; message = '已选择：${s.name}'; });
    if (status == SingBoxConnectionStatus.connected) {
      try { await SingBox.instance.switchServer(s.outbound != null ? SingBoxShareLink.toLink(s.outbound!) : ''); }
      catch (e) { _toast('切换失败：$e'); }
    }
  }

  void _toast(String s) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(s)));
  }

  @override
  void dispose() {
    statusSub?.cancel();
    input.dispose();
    subscription.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('轻舟', style: TextStyle(fontWeight: FontWeight.bold)),
      centerTitle: false, backgroundColor: const Color(0xFFF4F6FA)),
    body: IndexedStack(index: tab, children: [_home(), _subscriptions(), _settings()]),
    bottomNavigationBar: NavigationBar(selectedIndex: tab, onDestinationSelected: (v) => setState(() => tab = v),
      destinations: const [
        NavigationDestination(icon: Icon(CupertinoIcons.house), label: '首页'),
        NavigationDestination(icon: Icon(CupertinoIcons.square_stack_3d_up), label: '节点'),
        NavigationDestination(icon: Icon(CupertinoIcons.settings), label: '设置'),
      ]),
  );

  Widget _home() => ListView(padding: const EdgeInsets.all(18), children: [
    Card(child: Padding(padding: const EdgeInsets.all(24), child: Column(children: [
      const Text('连接状态', style: TextStyle(color: Colors.black54)),
      const SizedBox(height: 14),
      Icon(status == SingBoxConnectionStatus.connected ? CupertinoIcons.checkmark_shield_fill : CupertinoIcons.shield,
        size: 62, color: status == SingBoxConnectionStatus.connected ? Colors.green : const Color(0xFF2878F0)),
      const SizedBox(height: 12),
      Text(_statusText(), style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold)),
      const SizedBox(height: 8),
      Text(message, textAlign: TextAlign.center, style: const TextStyle(color: Colors.black54)),
      const SizedBox(height: 22),
      SizedBox(width: double.infinity, height: 52, child: FilledButton(
        onPressed: busy ? null : _connect,
        child: Text(busy ? '请稍候…' : (status == SingBoxConnectionStatus.connected ? '断开连接' : '连接')),
      )),
    ]))),
    const SizedBox(height: 14),
    Card(child: ListTile(leading: const Icon(CupertinoIcons.server_rack),
      title: const Text('当前节点'), subtitle: Text(_selectedName()),
      trailing: TextButton(onPressed: () => setState(() => tab = 1), child: const Text('选择')))),
    const SizedBox(height: 8),
    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('轻舟使用 sing-box 网络核心。请仅导入你有权使用的代理节点。'))),
  ]);

  String _statusText() => switch (status) {
    SingBoxConnectionStatus.connected => '已连接',
    SingBoxConnectionStatus.connecting => '正在连接',
    SingBoxConnectionStatus.disconnecting => '正在断开',
    _ => '未连接',
  };
  String _selectedName() {
    for (final s in servers) { if (s.id == selectedId) return s.name; }
    return servers.isEmpty ? '尚未导入节点' : servers.first.name;
  }

  Widget _subscriptions() => ListView(padding: const EdgeInsets.all(18), children: [
    const Text('添加订阅或节点', style: TextStyle(fontSize: 21, fontWeight: FontWeight.bold)),
    const SizedBox(height: 8),
    const Text('支持粘贴订阅 URL、分享链接，或多条节点文本。'),
    const SizedBox(height: 14),
    Card(child: Padding(padding: const EdgeInsets.all(14), child: Column(children: [
      TextField(controller: input, minLines: 4, maxLines: 8,
        decoration: const InputDecoration(hintText: '粘贴订阅地址或节点链接（vless://、vmess://、ss://、trojan://、hy2:// 等）', border: InputBorder.none)),
      const Divider(),
      SizedBox(width: double.infinity, child: FilledButton.icon(
        onPressed: busy ? null : _import, icon: const Icon(CupertinoIcons.arrow_down_circle), label: const Text('导入 / 刷新'))),
    ]))),
    const SizedBox(height: 20),
    Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
      Text('节点列表（${servers.length}）', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
      TextButton(onPressed: busy ? null : _import, child: const Text('刷新订阅')),
    ]),
    if (servers.isEmpty) const Card(child: Padding(padding: EdgeInsets.all(22), child: Center(child: Text('还没有节点')))),
    ...servers.map((s) => Card(child: ListTile(
      leading: const Icon(CupertinoIcons.globe),
      title: Text(s.name, maxLines: 1, overflow: TextOverflow.ellipsis),
      subtitle: Text(s.outbound?['type']?.toString() ?? '代理节点'),
      trailing: Icon(selectedId == s.id ? CupertinoIcons.checkmark_circle_fill : CupertinoIcons.circle,
        color: selectedId == s.id ? Colors.blue : Colors.grey),
      onTap: () => _select(s),
    ))),
  ]);

  Widget _settings() => ListView(padding: const EdgeInsets.all(18), children: [
    const Text('设置', style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold)),
    const SizedBox(height: 14),
    const Card(child: Column(children: [
      ListTile(leading: Icon(CupertinoIcons.arrow_clockwise), title: Text('订阅自动刷新'), subtitle: Text('当前版本支持手动刷新；后台自动刷新待完善')),
      Divider(height: 1, indent: 16, endIndent: 16),
      ListTile(leading: Icon(CupertinoIcons.info_circle), title: Text('核心'), subtitle: Text('sing-box')),
      Divider(height: 1, indent: 16, endIndent: 16),
      ListTile(leading: Icon(CupertinoIcons.info), title: Text('版本'), subtitle: Text('轻舟 1.0.0')),
    ])),
  ]);
}
