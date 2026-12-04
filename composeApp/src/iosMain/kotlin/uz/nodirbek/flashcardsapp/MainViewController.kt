package uz.nodirbek.flashcardsapp

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsBackend

fun MainViewController(): UIViewController = ComposeUIViewController {
    App(container = remember { AppContainer() })
}

/**
 * Точка входа с аналитикой: Swift передаёт свою реализацию [AnalyticsBackend]
 * поверх Firebase iOS SDK (см. iosApp/iosApp/FirebaseAnalyticsBridge.swift).
 * Firebase SDK подключается в Xcode через Swift Package Manager, поэтому
 * сам Kotlin-код от Firebase не зависит.
 */
fun MainViewControllerWithAnalytics(analytics: AnalyticsBackend): UIViewController {
    Analytics.backend = analytics
    return MainViewController()
}
