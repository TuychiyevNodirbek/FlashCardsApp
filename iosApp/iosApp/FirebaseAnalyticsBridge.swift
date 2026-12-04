import FirebaseAnalytics
import ComposeApp

/// Мост Kotlin `AnalyticsBackend` → Firebase Analytics (iOS).
/// Общий код зовёт `Analytics.log(...)`, а события уходят в тот же Firebase-проект, что и на Android.
final class FirebaseAnalyticsBridge: NSObject, AnalyticsBackend {
    func logEvent(name: String, params: [String: Any]) {
        Analytics.logEvent(name, parameters: params.isEmpty ? nil : params)
    }

    func setUserProperty(name: String, value: String?) {
        Analytics.setUserProperty(value, forName: name)
    }
}
