package com.example.weatherstudy

import android.app.Application
import com.example.weatherstudy.analytics.AppAnalytics
import io.appmetrica.analytics.AppMetrica
import io.appmetrica.analytics.AppMetricaConfig

class WeatherApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val apiKey = getString(R.string.appmetrica_api_key).trim()
        if (apiKey.isNotEmpty() && apiKey != "PUT_APPMETRICA_API_KEY_HERE") {
            val config = AppMetricaConfig.newConfigBuilder(apiKey).build()
            AppMetrica.activate(this, config)
            AppAnalytics.enable()
            AppAnalytics.track("app_open")
        }
    }
}
