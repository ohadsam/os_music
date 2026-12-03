package com.ohadsam.osmusic.radio

import android.content.Context
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.core.radio.StationRules
import com.ohadsam.osmusic.log.AppLog
import org.json.JSONObject

/** Loads the shipped station list (assets/radio_stations.json, filled by scripts/probe-radio.mjs) through the :core sanitiser. */
object RadioStations {
    fun load(context: Context): List<RadioStation> = try {
        val root = JSONObject(context.assets.open("radio_stations.json").bufferedReader().use { it.readText() })
        val arr = root.getJSONArray("stations")
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val urls = o.optJSONArray("urls")
            StationRules.sanitize(o.optString("id"), o.optString("he"), o.optString("en"), (0 until (urls?.length() ?: 0)).map { urls!!.getString(it) })
        }
    } catch (e: Exception) {
        AppLog.e("radio", "station list unreadable: ${e.message}")
        emptyList()
    }
}
