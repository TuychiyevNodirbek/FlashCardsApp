package uz.nodirbek.flashcardsapp.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

class FirebaseAnalyticsBackend(context: Context) : AnalyticsBackend {
    private val firebase = FirebaseAnalytics.getInstance(context.applicationContext)

    override fun logEvent(name: String, params: Map<String, Any>) {
        val bundle = Bundle()
        params.forEach { (key, value) ->
            when (value) {
                is Int -> bundle.putLong(key, value.toLong())
                is Long -> bundle.putLong(key, value)
                is Float -> bundle.putDouble(key, value.toDouble())
                is Double -> bundle.putDouble(key, value)
                is Boolean -> bundle.putLong(key, if (value) 1L else 0L)
                else -> bundle.putString(key, value.toString().take(100))
            }
        }
        firebase.logEvent(name, bundle)
    }

    override fun setUserProperty(name: String, value: String?) {
        firebase.setUserProperty(name, value?.take(36))
    }
}
