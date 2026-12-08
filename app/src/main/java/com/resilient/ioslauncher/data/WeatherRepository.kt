package com.resilient.ioslauncher.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WeatherSnapshot(
    val temperatureC: Int,
    val condition: String,
    val isDay: Boolean = true,
    val locationLabel: String = "Local"
)

object WeatherRepository {
    @Volatile
    private var cached: WeatherSnapshot? = null

    /**
     * Fetches current weather from Open-Meteo (no API key required).
     * Uses IP-free default coordinates when location permission is not granted.
     */
    suspend fun fetchCurrentWeather(
        latitude: Double = 19.0760,
        longitude: Double = 72.8777,
        locationLabel: String = "Mumbai"
    ): WeatherSnapshot {
        cached?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val endpoint =
                    "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,is_day,weather_code"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val current = JSONObject(body).getJSONObject("current")
                val temp = current.optDouble("temperature_2m", 28.0).toInt()
                val isDay = current.optInt("is_day", 1) == 1
                val code = current.optInt("weather_code", 0)
                val snapshot = WeatherSnapshot(
                    temperatureC = temp,
                    condition = mapWmoCode(code),
                    isDay = isDay,
                    locationLabel = locationLabel
                )
                cached = snapshot
                snapshot
            } catch (_: Exception) {
                WeatherSnapshot(
                    temperatureC = 28,
                    condition = "Clear",
                    isDay = true,
                    locationLabel = locationLabel
                )
            }
        }
    }

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2, 3 -> "Partly Cloudy"
        45, 48 -> "Foggy"
        51, 53, 55, 61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Fair"
    }
}
