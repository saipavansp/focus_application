import 'package:flutter/material.dart';
import '../../services/lock_gate_platform.dart';
import 'package:go_router/go_router.dart';
import '../../data/repos/settings_repo.dart';

class PermissionsScreen extends StatefulWidget {
  const PermissionsScreen({Key? key}) : super(key: key);

  @override
  State<PermissionsScreen> createState() => _PermissionsScreenState();
}

class _PermissionsScreenState extends State<PermissionsScreen> {
  Future<Map<String, dynamic>> _load() => MethodChannelLockGate().getPermissionsStatus();
  @override
  void initState() {
    super.initState();
    // Periodically refresh to reflect background changes
    WidgetsBinding.instance.addPostFrameCallback((_) {
      Future.doWhile(() async {
        if (!mounted) return false;
        setState(() {});
        await Future.delayed(const Duration(seconds: 3));
        return mounted && ModalRoute.of(context)?.isCurrent == true;
      });
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Permissions')),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: FutureBuilder<Map<String, dynamic>>(
          future: _load(),
          builder: (context, snap) {
            final st = snap.data ?? const {};
            bool acc = st['accessibilityEnabled'] == true;
            bool usage = st['usageAccessGranted'] == true;
            bool alarm = st['exactAlarmsGranted'] == true;
            bool noti = st['notificationsEnabled'] == true;
            return Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text('To enforce sessions, enable the following:'),
                const SizedBox(height: 12),
                ListTile(leading: Icon(acc ? Icons.check_circle : Icons.error, color: acc ? Colors.green : Colors.orange), title: const Text('Accessibility Service'), trailing: TextButton(onPressed: () async { await MethodChannelLockGate().openPermission('accessibility'); if (!mounted) return; setState(() {}); }, child: const Text('Open'))),
                ListTile(leading: Icon(usage ? Icons.check_circle : Icons.error, color: usage ? Colors.green : Colors.orange), title: const Text('Usage Access'), trailing: TextButton(onPressed: () async { await MethodChannelLockGate().openPermission('usage'); if (!mounted) return; setState(() {}); }, child: const Text('Open'))),
                ListTile(leading: Icon(alarm ? Icons.check_circle : Icons.error, color: alarm ? Colors.green : Colors.orange), title: const Text('Exact Alarms'), trailing: TextButton(onPressed: () async { await MethodChannelLockGate().openPermission('exact_alarm'); if (!mounted) return; setState(() {}); }, child: const Text('Open'))),
                ListTile(leading: Icon(noti ? Icons.check_circle : Icons.error, color: noti ? Colors.green : Colors.orange), title: const Text('Notifications'), trailing: TextButton(onPressed: () async { await MethodChannelLockGate().openPermission('notifications'); if (!mounted) return; setState(() {}); }, child: const Text('Open'))),
                const SizedBox(height: 12),
                const Text('Recommended on Xiaomi/MIUI:'),
                ListTile(leading: const Icon(Icons.bolt), title: const Text('Autostart'), trailing: TextButton(onPressed: () => MethodChannelLockGate().openPermission('miui_autostart'), child: const Text('Open'))),
                ListTile(leading: const Icon(Icons.battery_full), title: const Text('Battery saver: No restrictions'), trailing: TextButton(onPressed: () => MethodChannelLockGate().openPermission('miui_battery'), child: const Text('Open'))),
                ListTile(leading: const Icon(Icons.open_in_new), title: const Text('Allow pop-ups/lock screen display'), trailing: TextButton(onPressed: () => MethodChannelLockGate().openPermission('miui_popups'), child: const Text('Open'))),
                const Spacer(),
                Row(children: [
                  Expanded(
                    child: ElevatedButton(
                      onPressed: () async {
                        await MethodChannelLockGate().requestPermissions();
                        if (!mounted) return;
                        setState(() {});
                      },
                      child: const Text('Open Settings'),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: ElevatedButton(
                      onPressed: () async {
                        final ready = await MethodChannelLockGate().isPlatformReady();
                        if (!ready) {
                          if (context.mounted) {
                            ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Permissions incomplete. Enable all toggles.')));
                          }
                          return;
                        }
                        await SettingsRepo().setOnboardingCompleted(true);
                        if (context.mounted) GoRouter.of(context).go('/home');
                      },
                      child: const Text('Continue'),
                    ),
                  ),
                ])
              ],
            );
          },
        ),
      ),
    );
  }
}


