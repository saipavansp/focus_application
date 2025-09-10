import Flutter
import UIKit
import UserNotifications

@main
@objc class AppDelegate: FlutterAppDelegate {
  override func application(
    _ application: UIApplication,
    didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
  ) -> Bool {
    GeneratedPluginRegistrant.register(with: self)
    UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .badge, .sound]) { _, _ in }
    // Soft-mode iOS bridge
    if let controller = window?.rootViewController as? FlutterViewController {
      let channel = FlutterMethodChannel(name: "com.discipline.os/lock", binaryMessenger: controller.binaryMessenger)
      channel.setMethodCallHandler { [weak self] (call: FlutterMethodCall, result: FlutterResult) in
        guard let self = self else { result(FlutterError(code: "unavailable", message: "AppDelegate released", details: nil)); return }
        let defaults = UserDefaults.standard
        func todayKey() -> String {
          let now = Date()
          let cal = Calendar.current
          let comps = cal.dateComponents([.year, .month, .day], from: now)
          let y = comps.year ?? 0, m = comps.month ?? 0, d = comps.day ?? 0
          return String(format: "%04d-%02d-%02d", y, m, d)
        }
        func getLimit(_ id: String) -> Int { defaults.integer(forKey: "limit_\(id)") }
        func getUsedToday(_ id: String) -> Int { defaults.integer(forKey: "used_\(todayKey())_\(id)") }
        func setUsedToday(_ id: String, _ v: Int) { defaults.set(v, forKey: "used_\(todayKey())_\(id)") }
        func notificationsEnabled() -> Bool {
          var enabled = true
          let sem = DispatchSemaphore(value: 0)
          UNUserNotificationCenter.current().getNotificationSettings { settings in
            enabled = settings.authorizationStatus == .authorized || settings.authorizationStatus == .provisional
            sem.signal()
          }
          _ = sem.wait(timeout: .now() + 1)
          return enabled
        }

        switch call.method {
        case "setDailyLimit":
          if let args = call.arguments as? [String: Any], let id = args["id"] as? String, let minutes = args["minutes"] as? Int {
            defaults.set(minutes, forKey: "limit_\(id)")
          }
          result(nil)
        case "getDailyRemaining":
          if let id = call.arguments as? String {
            let rem = max(0, getLimit(id) - getUsedToday(id))
            result(rem)
          } else { result(0) }
        case "addUsage":
          if let args = call.arguments as? [String: Any], let id = args["id"] as? String, let minutes = args["minutes"] as? Int {
            let used = getUsedToday(id)
            setUsedToday(id, used + minutes)
          }
          result(nil)
        case "scheduleSession":
          if let args = call.arguments as? [String: Any], let id = args["id"] as? String, let minutes = args["minutes"] as? Int {
            let reminder = (args["reminder"] as? String) ?? "Time is up"
            let content = UNMutableNotificationContent()
            content.title = "Focus reminder"
            content.body = reminder
            content.sound = .default
            content.userInfo = ["pkg": id]
            let trigger = UNTimeIntervalNotificationTrigger(timeInterval: TimeInterval(minutes * 60), repeats: false)
            let req = UNNotificationRequest(identifier: "focus_\(id)", content: content, trigger: trigger)
            UNUserNotificationCenter.current().add(req, withCompletionHandler: nil)
          }
          result(nil)
        case "getDeviceInfo":
          let info: [String: Any] = [
            "platform": "ios",
            "brand": "apple",
            "manufacturer": "apple",
            "model": UIDevice.current.model,
            "sdkInt": UIDevice.current.systemVersion
          ]
          result(info)
        case "getPermissionsStatus":
          result(["notificationsEnabled": notificationsEnabled()])
        case "openPermission":
          if let args = call.arguments as? [String: Any], let type = args["type"] as? String, type == "notifications" {
            if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
          }
          result(true)
        default:
          result(FlutterMethodNotImplemented)
        }
      }
    }
    return super.application(application, didFinishLaunchingWithOptions: launchOptions)
  }
}
