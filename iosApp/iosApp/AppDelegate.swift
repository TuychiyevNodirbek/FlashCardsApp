import UIKit
import FirebaseCore

/// Инициализация Firebase (Analytics + Crashlytics) до создания UI.
/// Подключите в iosAppApp.swift: `@UIApplicationDelegateAdaptor(AppDelegate.self) var delegate`.
final class AppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        FirebaseApp.configure() // читает GoogleService-Info.plist из бандла
        return true
    }
}
