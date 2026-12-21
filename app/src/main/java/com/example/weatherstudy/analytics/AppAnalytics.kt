package com.example.weatherstudy.analytics

import android.util.Log
import io.appmetrica.analytics.AppMetrica

object AppAnalytics {
    @Volatile
    var enabled: Boolean = false
        private set

    fun enable() {
        enabled = true
    }

    fun track(eventName: String) {
        if (!enabled) return
        AppMetrica.reportEvent(eventName)
        Log.d("AppMetricaDemo", "Event sent: $eventName")
    }
}
