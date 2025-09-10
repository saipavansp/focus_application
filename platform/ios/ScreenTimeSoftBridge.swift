import Foundation
import Flutter

public class ScreenTimeSoftBridge: NSObject {
    static func register(with registrar: FlutterPluginRegistrar) {
        let channel = FlutterMethodChannel(name: "com.discipline.os/lock", binaryMessenger: registrar.messenger())
        registrar.addMethodCallDelegate(Instance(), channel: channel)
    }
}

class Instance: NSObject, FlutterPlugin {
    func handle(_ call: FlutterMethodCall, result: @escaping FlutterResult) {
        switch call.method {
        case "requestPermissions":
            result(true)
        case "setGuardedApps":
            result(nil)
        case "liftForMinutes":
            result(nil)
        case "isPlatformReady":
            result(true)
        case "listInstalledApps":
            // iOS: cannot list installed apps without private APIs. Return empty and rely on manual entry or curated list.
            result([])
        case "getScreenTime":
            // Soft stub returns 0 for now
            result(0)
        default:
            result(FlutterMethodNotImplemented)
        }
    }
}
