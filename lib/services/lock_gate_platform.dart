import 'dart:async';
import 'package:flutter/services.dart';

abstract class LockGatePlatform {
  Future<bool> requestPermissions();
  Future<void> setGuardedApps(List<String> platformIds);
  Future<void> liftForMinutes(String platformId, int minutes);
  Future<bool> isPlatformReady();
  Stream<String> get onGuardedAppTriggered;
  Future<int> getScreenTime(String platformId);
  Future<List<Map<String, String>>> listInstalledApps();
  Future<void> scheduleSession({required String platformId, required int minutes, required String reminder});
  Future<Map<String, dynamic>> getDeviceInfo();
  Future<Map<String, dynamic>> getPermissionsStatus();
  Future<bool> openPermission(String type);
  Future<int> getWhitelistExpiry(String platformId);
  Future<void> cancelSession(String platformId);
  Future<void> snoozeSession(String platformId, int minutes, String reminder);
  Future<void> setDailyLimit(String platformId, int minutes);
  Future<int> getDailyRemaining(String platformId);
  Future<void> addUsage(String platformId, int minutes);
}

class MethodChannelLockGate implements LockGatePlatform {
  static const _channel = MethodChannel('com.discipline.os/lock');
  final _ctrl = StreamController<String>.broadcast();

  MethodChannelLockGate() {
    _channel.setMethodCallHandler((call) async {
      if (call.method == 'trigger') {
        final app = call.arguments as String? ?? '';
        _ctrl.add(app);
      }
    });
  }

  @override
  Future<bool> requestPermissions() async {
    final res = await _channel.invokeMethod<bool>('requestPermissions');
    return res ?? false;
  }

  @override
  Future<void> setGuardedApps(List<String> platformIds) async {
    await _channel.invokeMethod('setGuardedApps', platformIds);
  }

  @override
  Future<void> liftForMinutes(String platformId, int minutes) async {
    await _channel
        .invokeMethod('liftForMinutes', {'id': platformId, 'minutes': minutes});
  }

  @override
  Future<bool> isPlatformReady() async {
    final res = await _channel.invokeMethod<bool>('isPlatformReady');
    return res ?? false;
  }

  @override
  Stream<String> get onGuardedAppTriggered => _ctrl.stream;

  @override
  Future<int> getScreenTime(String platformId) async {
    final res = await _channel.invokeMethod<int>('getScreenTime', platformId);
    return res ?? 0;
  }

  @override
  Future<List<Map<String, String>>> listInstalledApps() async {
    final res = await _channel.invokeMethod<List>('listInstalledApps');
    final list = (res ?? []).cast<Map>().map((e) => e.cast<String, String>()).toList();
    return list;
  }

  @override
  Future<void> scheduleSession({required String platformId, required int minutes, required String reminder}) async {
    await _channel.invokeMethod('scheduleSession', {
      'id': platformId,
      'minutes': minutes,
      'reminder': reminder,
    });
  }

  @override
  Future<int> getWhitelistExpiry(String platformId) async {
    final res = await _channel.invokeMethod<int>('getWhitelistExpiry', platformId);
    return res ?? 0;
  }

  @override
  Future<void> cancelSession(String platformId) async {
    await _channel.invokeMethod('cancelSession', platformId);
  }

  @override
  Future<void> snoozeSession(String platformId, int minutes, String reminder) async {
    await _channel.invokeMethod('snoozeSession', {
      'id': platformId,
      'minutes': minutes,
      'reminder': reminder,
    });
  }

  @override
  Future<void> setDailyLimit(String platformId, int minutes) async {
    await _channel.invokeMethod('setDailyLimit', {
      'id': platformId,
      'minutes': minutes,
    });
  }

  @override
  Future<int> getDailyRemaining(String platformId) async {
    final res = await _channel.invokeMethod<int>('getDailyRemaining', platformId);
    return res ?? 0;
  }

  @override
  Future<void> addUsage(String platformId, int minutes) async {
    await _channel.invokeMethod('addUsage', {
      'id': platformId,
      'minutes': minutes,
    });
  }

  @override
  Future<Map<String, dynamic>> getDeviceInfo() async {
    final res = await _channel.invokeMethod<Map>('getDeviceInfo');
    return (res ?? {}).cast<String, dynamic>();
  }

  @override
  Future<Map<String, dynamic>> getPermissionsStatus() async {
    final res = await _channel.invokeMethod<Map>('getPermissionsStatus');
    return (res ?? {}).cast<String, dynamic>();
  }

  @override
  Future<bool> openPermission(String type) async {
    final res = await _channel.invokeMethod<bool>('openPermission', {'type': type});
    return res ?? false;
  }
}
