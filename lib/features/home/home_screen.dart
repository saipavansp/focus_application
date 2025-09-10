import 'package:flutter/material.dart';
import '../../data/repos/settings_repo.dart';
import '../../services/lock_gate_platform.dart';
import 'dart:convert';
import 'package:go_router/go_router.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({Key? key}) : super(key: key);

  @override
  HomeScreenState createState() => HomeScreenState();
}

class HomeScreenState extends State<HomeScreen> {
  Future<void> addGuardedApp() async {
    // Ensure required permissions first
    final ready = await MethodChannelLockGate().isPlatformReady();
    if (!ready) {
      if (!mounted) return;
      final go = await showDialog<bool>(
          context: context,
          builder: (c) => AlertDialog(
                title: const Text('Enable permissions'),
                content: const Text('To guard apps, please enable Accessibility, Usage Access, Exact Alarms, and Notifications.'),
                actions: [
                  TextButton(onPressed: () => Navigator.of(c).pop(false), child: const Text('Later')),
                  TextButton(onPressed: () => Navigator.of(c).pop(true), child: const Text('Open')),
                ],
              ));
      if (go == true && mounted) {
        GoRouter.of(context).push('/onboarding/permissions');
      }
      return;
    }
    final installed = await MethodChannelLockGate().listInstalledApps();
    final selected = await showModalBottomSheet<String>(
        context: context,
        builder: (c) => ListView(
              children: installed
                  .map((app) => ListTile(
                        leading: app['icon'] != null
                            ? CircleAvatar(backgroundImage: MemoryImage(const Base64Decoder().convert(app['icon']!)))
                            : const CircleAvatar(child: Icon(Icons.apps)),
                        title: Text(app['label'] ?? app['platformId'] ?? ''),
                        subtitle: Text(app['platformId'] ?? ''),
                        onTap: () => Navigator.of(c).pop(app['platformId']),
                      ))
                  .toList(),
            ));
    if (selected == null) return;
    // Ask for daily limit
    final limitCtrl = TextEditingController(text: '60');
    final limit = await showDialog<int?>(
        context: context,
        builder: (c) => AlertDialog(
              title: const Text('Daily limit (minutes)'),
              content: TextField(controller: limitCtrl, keyboardType: TextInputType.number),
              actions: [
                TextButton(onPressed: () => Navigator.of(c).pop(), child: const Text('Cancel')),
                TextButton(onPressed: () => Navigator.of(c).pop(int.tryParse(limitCtrl.text)), child: const Text('Save')),
              ],
            ));
    if (limit == null || limit <= 0) return;
    final current = await SettingsRepo().loadGuardedApps();
    final updated = {...current, selected}.toList();
    await SettingsRepo().saveGuardedApps(updated);
    await MethodChannelLockGate().setGuardedApps(updated);
    await MethodChannelLockGate().setDailyLimit(selected, limit);
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('App guarded. Open it to start a session.')));
    setState(() {});
  }

  Future<void> _removeGuardedApp(String pkg) async {
    final current = await SettingsRepo().loadGuardedApps();
    final updated = List<String>.from(current)..remove(pkg);
    await SettingsRepo().saveGuardedApps(updated);
    await MethodChannelLockGate().setGuardedApps(updated);
    if (!mounted) return;
    setState(() {});
  }

  Future<List<Map<String, String>>> _loadGuardedWithIcons() async {
    final pkgs = await SettingsRepo().loadGuardedApps();
    final installed = await MethodChannelLockGate().listInstalledApps();
    final byId = {for (final a in installed) (a['platformId'] ?? ''): a};
    return pkgs.map((p) {
      final a = byId[p] ?? const {};
      return {
        'platformId': p,
        'label': (a['label'] ?? p),
        'icon': (a['icon'] ?? ''),
      };
    }).toList();
  }

  Future<Map<String, dynamic>> _loadHomeModel() async {
    final apps = await _loadGuardedWithIcons();
    final now = DateTime.now().millisecondsSinceEpoch;
    final enriched = <Map<String, dynamic>>[];
    for (final app in apps) {
      final id = app['platformId'] ?? '';
      final expiry = await MethodChannelLockGate().getWhitelistExpiry(id);
      final remaining = await MethodChannelLockGate().getDailyRemaining(id);
      enriched.add({
        ...app,
        'expiry': expiry,
        'remaining': remaining,
      });
    }
    final active = enriched.where((e) => (e['expiry'] as int) > now).toList()
      ..sort((a, b) => (b['expiry'] as int).compareTo(a['expiry'] as int));
    final activeFirst = active.isNotEmpty ? active.first : null;
    return {'apps': enriched, 'active': activeFirst};
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Home')),
      body: FutureBuilder<Map<String, dynamic>>(
          future: _loadHomeModel(),
          builder: (context, snap) {
            final model = snap.data ?? const {'apps': []};
            final apps = (model['apps'] as List).cast<Map<String, dynamic>>();
            if (apps.isEmpty) {
              return const Center(child: Text('Tap + to add an app to guard'));
            }
            final widgets = <Widget>[];
            final active = model['active'] as Map<String, dynamic>?;
            if (active != null) {
              final leftMs = (active['expiry'] as int) - DateTime.now().millisecondsSinceEpoch;
              final leftMin = leftMs > 0 ? (leftMs / 60000).ceil() : 0;
              widgets.add(Card(
                margin: const EdgeInsets.all(12),
                child: Padding(
                  padding: const EdgeInsets.all(12),
                  child: Row(children: [
                    (active['icon'] as String).isNotEmpty
                        ? CircleAvatar(backgroundImage: MemoryImage(const Base64Decoder().convert(active['icon'] as String)))
                        : const CircleAvatar(child: Icon(Icons.apps)),
                    const SizedBox(width: 12),
                    Expanded(child: Text('Active: ${active['label']} • $leftMin m left')),
                    TextButton(
                        onPressed: () async {
                          await MethodChannelLockGate().cancelSession(active['platformId'] as String);
                          if (!mounted) return; setState(() {});
                        },
                        child: const Text('End now')),
                    const SizedBox(width: 8),
                    TextButton(
                        onPressed: () async {
                          await MethodChannelLockGate().snoozeSession(active['platformId'] as String, 5, 'Stay on track');
                          if (!mounted) return; setState(() {});
                        },
                        child: const Text('Snooze 5m')),
                  ]),
                ),
              ));
            }
            widgets.addAll(apps.map((app) {
              final pkg = app['platformId'] as String? ?? '';
              final label = app['label'] as String? ?? pkg;
              final icon = app['icon'] as String? ?? '';
              final remaining = app['remaining'] as int? ?? 0;
              return ListTile(
                  leading: icon.isNotEmpty
                      ? CircleAvatar(backgroundImage: MemoryImage(const Base64Decoder().convert(icon)))
                      : const CircleAvatar(child: Icon(Icons.apps)),
                  title: Text(label),
                  subtitle: Text('$pkg • Remaining today: ${remaining}m'),
                  trailing: Row(mainAxisSize: MainAxisSize.min, children: [
                    FutureBuilder<int>(
                        future: MethodChannelLockGate().getWhitelistExpiry(pkg),
                        builder: (context, s) {
                          final expiry = s.data ?? 0;
                          final left = expiry - DateTime.now().millisecondsSinceEpoch;
                          if (left > 0) {
                            final mins = (left / 60000).ceil();
                            return Padding(
                              padding: const EdgeInsets.only(right: 8.0),
                              child: Text('$mins m', style: const TextStyle(color: Colors.green)),
                            );
                          }
                          return const SizedBox.shrink();
                        }),
                    IconButton(
                      icon: const Icon(Icons.snooze),
                      onPressed: () => MethodChannelLockGate().snoozeSession(pkg, 5, 'Stay on track'),
                      tooltip: 'Snooze 5m',
                    ),
                    IconButton(
                      icon: const Icon(Icons.delete_outline),
                      onPressed: () => _removeGuardedApp(pkg),
                      tooltip: 'Remove',
                    ),
                  ]),
                  onLongPress: () async {
                    final limitCtrl = TextEditingController(text: remaining.toString());
                    final newLimit = await showDialog<int?>(
                        context: context,
                        builder: (c) => AlertDialog(
                              title: const Text('Edit daily limit (minutes)'),
                              content: TextField(controller: limitCtrl, keyboardType: TextInputType.number),
                              actions: [
                                TextButton(onPressed: () => Navigator.of(c).pop(), child: const Text('Cancel')),
                                TextButton(onPressed: () => Navigator.of(c).pop(int.tryParse(limitCtrl.text)), child: const Text('Save')),
                              ],
                            ));
                    if (newLimit != null && newLimit > 0) {
                      await MethodChannelLockGate().setDailyLimit(pkg, newLimit);
                      if (!mounted) return; setState(() {});
                    }
                  },
                );
            }));
            return ListView(children: widgets);
          }),
      floatingActionButton: FloatingActionButton(
        onPressed: addGuardedApp,
        child: const Icon(Icons.add),
      ),
    );
  }
}


