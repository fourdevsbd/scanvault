package com.fourdevs.scanvault.core.analytics

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import javax.inject.Inject
import javax.inject.Singleton

interface AnalyticsTracker {
    fun logEvent(name: String, params: Bundle = Bundle())
    fun setUserProperty(name: String, value: String)
}

@Singleton
class FirebaseAnalyticsTracker @Inject constructor(
    private val analytics: FirebaseAnalytics
) : AnalyticsTracker {

    override fun logEvent(name: String, params: Bundle) {
        analytics.logEvent(name, params)
    }

    override fun setUserProperty(name: String, value: String) {
        analytics.setUserProperty(name, value)
    }
}