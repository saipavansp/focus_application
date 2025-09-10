import 'package:flutter/material.dart';
import 'tasks/task_registry.dart';
import '../../data/repos/history_repo.dart';
import '../../data/repos/whitelist_repo.dart';
import '../../data/models/history_entry.dart';
import '../../services/lock_gate_platform.dart';
import 'tasks/task_types.dart';
import 'tasks/task_base.dart';
import '../../data/repos/settings_repo.dart';
import 'gate_completion_screen.dart';

class GateScreen extends StatefulWidget {
  final String platformId;
  const GateScreen({Key? key, required this.platformId}) : super(key: key);

  @override
  State<GateScreen> createState() => _GateScreenState();
}

class _GateScreenState extends State<GateScreen> {
  bool _running = false;
  String _status = 'Preparing task...';
  final _history = HistoryRepo();
  final _whitelist = WhitelistRepo();
  final _platform = MethodChannelLockGate();

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _startTask());
  }

  Future<void> _startTask() async {
    setState(() => _running = true);
    final settings = await SettingsRepo().load();
    final TaskType typeUsed = taskTypeFromString(settings.defaultTask);
    final Task task = TaskRegistry.byType(typeUsed);
    final int unlockMinutes = settings.defaultUnlockMinutes;

    final started = DateTime.now();
    final res = await task.run(
        context,
        TaskConfig(seconds: 60));
    final ended = DateTime.now();

    // record history
    await _history.add(HistoryEntry(
        dateTime: ended,
        appId: widget.platformId,
        taskType: taskTypeToString(typeUsed),
        durationSecs: ended.difference(started).inSeconds,
        success: res.completed));

    // whitelist on success
    int scaledMinutes = settings.defaultUnlockMinutes;
    if (res.completed) {
      // Variable unlock: scale minutes by performance ratio (min 5, max 60)
      final ratio = (res.maxMetric == 0) ? 1.0 : (res.performance / res.maxMetric).clamp(0.0, 1.0);
      scaledMinutes = (unlockMinutes * ratio).clamp(5, 60).toInt();
      final expiry = DateTime.now()
          .add(Duration(minutes: scaledMinutes))
          .millisecondsSinceEpoch;
      await _whitelist.setExpiry(widget.platformId, expiry);
      await _platform.liftForMinutes(widget.platformId, scaledMinutes);
    }
    setState(() {
      _running = false;
      _status = res.completed ? 'Completed' : 'Failed';
    });
    // Show completion page
    if (mounted) {
      await Navigator.of(context).push(MaterialPageRoute(
          builder: (_) => GateCompletionScreen(success: res.completed, minutes: scaledMinutes)));
      // Return result to caller if this screen was pushed.
      // Keep maybePop to signal upstream flows (iOS soft mode launcher).
      Future.microtask(() => Navigator.of(context).maybePop(res.completed));
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Gate')),
      body: Center(
        child: _running
            ? Column(mainAxisSize: MainAxisSize.min, children: [
                const CircularProgressIndicator(),
                const SizedBox(height: 12),
                const Text('Running task...')
              ])
            : Text(_status),
      ),
    );
  }
}
