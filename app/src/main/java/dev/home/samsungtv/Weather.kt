package dev.home.samsungtv

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.roundToInt

/** [rise] and [set]: sunrise and sunset in minutes of the day, or null when unknown. */
class Weather(val temp: Int, code: Int, val isDay: Boolean, val rise: Int?, val set: Int?) {
    val sky = skyOf(code)
}

/** Current weather from Open-Meteo. Sends only a position rounded to about 10 km. */
class WeatherSource(private val c: Context) {
    private val prefs = c.getSharedPreferences("weather", Context.MODE_PRIVATE)

    /** Last known weather, or null when it is too old to show. */
    fun cached(now: Long): Weather? {
        val at = prefs.getLong("at", 0)
        val body = prefs.getString("body", null) ?: return null
        return if (now - at in 0..MAX_AGE) runCatching { parse(body) }.getOrNull() else null
    }

    /** Blocking: call it off the main thread. Any failure keeps the previous value. */
    fun refresh(now: Long) {
        if (now - prefs.getLong("at", 0) in 0 until EVERY) return
        runCatching {
            val (lat, lon) = position() ?: return
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code,is_day&daily=sunrise,sunset&timezone=auto&forecast_days=1"
            val http = URL(url).openConnection() as HttpURLConnection
            http.connectTimeout = 8000
            http.readTimeout = 8000
            val body = try { http.inputStream.bufferedReader().readText() } finally { http.disconnect() }
            parse(body) // reject a malformed answer before storing it
            prefs.edit().putString("body", body).putLong("at", now).apply()
        }.onFailure { android.util.Log.w("SamsungHome", "weather: ${it.javaClass.simpleName}") }
    }

    private fun position(): Pair<String, String>? {
        if (c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = c.getSystemService(LocationManager::class.java)
        val here = lm.allProviders.mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time } ?: return null
        fun round(v: Double) = String.format(Locale.US, "%.1f", v)
        return round(here.latitude) to round(here.longitude)
    }

    private fun parse(body: String): Weather {
        val o = JSONObject(body)
        val now = o.getJSONObject("current")
        fun minutes(name: String) = o.optJSONObject("daily")?.getJSONArray(name)?.getString(0) // 2026-12-28T07:46
            ?.let { LocalDateTime.parse(it) }?.let { it.hour * 60 + it.minute }
        return Weather(
            now.getDouble("temperature_2m").roundToInt(),
            now.getInt("weather_code"), now.getInt("is_day") == 1, minutes("sunrise"), minutes("sunset")
        )
    }

    private companion object {
        const val EVERY = 30 * 60_000L
        const val MAX_AGE = 3 * 3600_000L
    }
}
