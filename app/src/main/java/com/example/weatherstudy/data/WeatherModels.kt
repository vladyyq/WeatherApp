package com.example.weatherstudy.data

import com.google.gson.annotations.SerializedName

data class GeocodingResponse(
    val results: List<GeoLocation>?
)

data class GeoLocation(
    val name: String,
    val country: String?,
    val latitude: Double,
    val longitude: Double
)

data class WeatherResponse(
    @SerializedName("current") val current: CurrentWeather?
)

data class CurrentWeather(
    @SerializedName("temperature_2m") val temperature: Double,
    @SerializedName("relative_humidity_2m") val humidity: Int,
    @SerializedName("apparent_temperature") val feelsLike: Double,
    @SerializedName("weather_code") val weatherCode: Int,
    @SerializedName("wind_speed_10m") val windSpeed: Double,
    val time: String?
)
