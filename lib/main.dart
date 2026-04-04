import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() {
  runApp(const KeyPlusApp());
}

class KeyPlusApp extends StatelessWidget {
  const KeyPlusApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'KeyPlus',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: Colors.blue),
        useMaterial3: true,
      ),
      home: const HomePage(),
      debugShowCheckedModeBanner: false,
    );
  }
}

class HomePage extends StatefulWidget {
  const HomePage({super.key});

  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> with WidgetsBindingObserver {
  static const _channel = MethodChannel('com.example.keyplus/accessibility');
  
  bool _isAccessibilityEnabled = false;
  bool _hasOverlayPermission = false;
  bool _isDeviceAdminEnabled = false;
  int _androidVersion = 0;
  
  static const int androidP = 28;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _checkAllPermissions();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _checkAllPermissions();
    }
  }

  Future<void> _checkAllPermissions() async {
    try {
      final accessibility = await _channel.invokeMethod<bool>('isAccessibilityEnabled') ?? false;
      final overlay = await _channel.invokeMethod<bool>('hasOverlayPermission') ?? false;
      final deviceAdmin = await _channel.invokeMethod<bool>('isDeviceAdminEnabled') ?? false;
      final androidVersion = await _channel.invokeMethod<int>('getAndroidVersion') ?? 0;
      
      setState(() {
        _isAccessibilityEnabled = accessibility;
        _hasOverlayPermission = overlay;
        _isDeviceAdminEnabled = deviceAdmin;
        _androidVersion = androidVersion;
      });
    } on PlatformException catch (e) {
      debugPrint('Error checking permissions: ${e.message}');
    }
  }

  Future<void> _openAccessibilitySettings() async {
    try {
      await _channel.invokeMethod('openAccessibilitySettings');
    } on PlatformException catch (e) {
      debugPrint('Error opening accessibility settings: ${e.message}');
    }
  }

  Future<void> _requestOverlayPermission() async {
    try {
      await _channel.invokeMethod('requestOverlayPermission');
    } on PlatformException catch (e) {
      debugPrint('Error requesting overlay permission: ${e.message}');
    }
  }

  Future<void> _requestDeviceAdmin() async {
    try {
      await _channel.invokeMethod('requestDeviceAdmin');
    } on PlatformException catch (e) {
      debugPrint('Error requesting device admin: ${e.message}');
    }
  }
  
  bool get _needsDeviceAdmin => _androidVersion < androidP;

  @override
  Widget build(BuildContext context) {
    final allGranted = _isAccessibilityEnabled && _hasOverlayPermission;
    
    return Scaffold(
      appBar: AppBar(
        title: const Text('KeyPlus'),
        centerTitle: true,
        backgroundColor: Theme.of(context).colorScheme.inversePrimary,
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            _buildStatusCard(),
            const SizedBox(height: 24),
            _buildPermissionSection(),
            const SizedBox(height: 24),
            _buildInstructionsSection(),
          ],
        ),
      ),
    );
  }

  Widget _buildStatusCard() {
    final allGranted = _isAccessibilityEnabled && _hasOverlayPermission;
    
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Row(
          children: [
            Icon(
              allGranted ? Icons.check_circle : Icons.error,
              color: allGranted ? Colors.green : Colors.orange,
              size: 48,
            ),
            const SizedBox(width: 16),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    allGranted ? '服务已就绪' : '需要配置权限',
                    style: Theme.of(context).textTheme.titleLarge,
                  ),
                  const SizedBox(height: 4),
                  Text(
                    allGranted 
                        ? 'SOS按键功能已启用，请按下按键测试'
                        : '请完成下方权限配置以启用功能',
                    style: Theme.of(context).textTheme.bodyMedium,
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildPermissionSection() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          '权限配置',
          style: Theme.of(context).textTheme.titleMedium,
        ),
        const SizedBox(height: 12),
        _buildPermissionItem(
          title: '无障碍服务',
          description: '监听SOS按键事件',
          isGranted: _isAccessibilityEnabled,
          onTap: _isAccessibilityEnabled ? null : _openAccessibilitySettings,
        ),
        const SizedBox(height: 8),
        _buildPermissionItem(
          title: '悬浮窗权限',
          description: '显示操作悬浮窗',
          isGranted: _hasOverlayPermission,
          onTap: _hasOverlayPermission ? null : _requestOverlayPermission,
        ),
        if (_needsDeviceAdmin) ...[
          const SizedBox(height: 8),
          _buildPermissionItem(
            title: '设备管理员',
            description: '锁屏功能需要此权限（Android 9以下）',
            isGranted: _isDeviceAdminEnabled,
            onTap: _isDeviceAdminEnabled ? null : _requestDeviceAdmin,
            isOptional: true,
          ),
        ],
      ],
    );
  }

  Widget _buildPermissionItem({
    required String title,
    required String description,
    required bool isGranted,
    required VoidCallback? onTap,
    bool isOptional = false,
  }) {
    return Card(
      child: ListTile(
        leading: Icon(
          isGranted ? Icons.check_circle : Icons.radio_button_unchecked,
          color: isGranted ? Colors.green : (isOptional ? Colors.grey : Colors.orange),
        ),
        title: Row(
          children: [
            Text(title),
            if (isOptional) ...[
              const SizedBox(width: 8),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                decoration: BoxDecoration(
                  color: Colors.grey.shade200,
                  borderRadius: BorderRadius.circular(4),
                ),
                child: Text(
                  '可选',
                  style: TextStyle(
                    fontSize: 10,
                    color: Colors.grey.shade600,
                  ),
                ),
              ),
            ],
          ],
        ),
        subtitle: Text(description),
        trailing: onTap != null
            ? TextButton(
                onPressed: onTap,
                child: const Text('去设置'),
              )
            : Text(
                '已开启',
                style: TextStyle(color: Colors.green.shade700),
              ),
      ),
    );
  }

  Widget _buildInstructionsSection() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          '按键操作说明',
          style: Theme.of(context).textTheme.titleMedium,
        ),
        const SizedBox(height: 12),
        _buildInstructionItem(
          icon: Icons.touch_app,
          title: '短按SOS键',
          description: '锁屏',
        ),
        _buildInstructionItem(
          icon: Icons.touch_app,
          title: '长按SOS键',
          description: '显示电源菜单',
        ),
        _buildInstructionItem(
          icon: Icons.double_arrow,
          title: '双击SOS键',
          description: '打开多任务界面',
        ),
        _buildInstructionItem(
          icon: Icons.add,
          title: 'SOS键 + 音量下键',
          description: '截屏',
        ),
      ],
    );
  }

  Widget _buildInstructionItem({
    required IconData icon,
    required String title,
    required String description,
  }) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 8),
      child: Row(
        children: [
          Container(
            padding: const EdgeInsets.all(8),
            decoration: BoxDecoration(
              color: Theme.of(context).colorScheme.primaryContainer,
              borderRadius: BorderRadius.circular(8),
            ),
            child: Icon(
              icon,
              size: 20,
              color: Theme.of(context).colorScheme.onPrimaryContainer,
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: const TextStyle(fontWeight: FontWeight.w500),
                ),
                Text(
                  description,
                  style: TextStyle(
                    color: Colors.grey.shade600,
                    fontSize: 13,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
