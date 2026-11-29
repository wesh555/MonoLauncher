package com.mono.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WeatherInfo(
    val temp: Int,
    val summary: String,
    val high: Int,
    val low: Int,
    val city: String
)

/** Free weather from open-meteo.com (no account or key). You just type a city in settings. */
object WeatherRepo {

    var info by mutableStateOf<WeatherInfo?>(null)
        private set

    private var lastCity = ""
    private var lastFetch = 0L

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        try {
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun refresh(city: String) {
        val name = city.trim()
        if (name.isEmpty()) {
            info = null
            lastCity = ""
            return
        }
        val fresh = System.currentTimeMillis() - lastFetch < 30 * 60 * 1000L
        if (name == lastCity && fresh && info != null) return

        val result = withContext(Dispatchers.IO) {
            runCatching {
                val geo = JSONObject(
                    get(
                        "https://geocoding-api.open-meteo.com/v1/search?count=1&name=" +
                            URLEncoder.encode(name, "UTF-8")
                    )
                )
                val place = geo.getJSONArray("results").getJSONObject(0)
                val lat = place.getDouble("latitude")
                val lon = place.getDouble("longitude")
                val w = JSONObject(
                    get(
                        "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                            "&current=temperature_2m,weather_code" +
                            "&daily=temperature_2m_max,temperature_2m_min" +
                            "&timezone=auto&forecast_days=1"
                    )
                )
                val cur = w.getJSONObject("current")
                val daily = w.getJSONObject("daily")
                WeatherInfo(
                    temp = Math.round(cur.getDouble("temperature_2m")).toInt(),
                    summary = describe(cur.getInt("weather_code")),
                    high = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0)).toInt(),
                    low = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0)).toInt(),
                    city = place.optString("name", name)
                )
            }.getOrNull()
        }
        if (result != null) {
            info = result
            lastCity = name
            lastFetch = System.currentTimeMillis()
        }
    }

    private fun describe(code: Int): String = when (code) {
        0 -> "clear"
        1 -> "mostly clear"
        2 -> "partly cloudy"
        3 -> "overcast"
        45, 48 -> "fog"
        in 51..57 -> "drizzle"
        in 61..67 -> "rain"
        in 71..77 -> "snow"
        in 80..82 -> "showers"
        85, 86 -> "snow showers"
        in 95..99 -> "thunderstorm"
        else -> "weather"
    }
}
