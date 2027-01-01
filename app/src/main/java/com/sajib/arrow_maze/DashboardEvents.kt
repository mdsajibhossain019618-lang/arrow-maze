package com.sajib.arrow_maze

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.util.UUID
import kotlin.concurrent.thread

/**
 * Sends gameplay events to the owner's My Games Dashboard, exactly like the
 * other Sajib Play Studio games: Firestore REST POST to the shared
 * `prism_pop_events` collection with fields
 * app(tag) / type / deviceId / appVersion / clientTime / score / level.
 *
 * - deviceId is a random app-generated UUID kept in SharedPreferences
 *   (never IMEI / Android ID / advertising ID).
 * - HTTPS on a background thread; never blocks gameplay.
 * - Offline: events queue locally (max 50) and retry on next app open.
 * - No dashboard/admin code or secrets in the game. The Firebase API key
 *   is injected at build time (local.properties / GitHub Secrets).
 */
class DashboardEvents(context: Context) {
    private val prefs = context.getSharedPreferences("arrow_maze_events", Context.MODE_PRIVATE)

    val deviceId: String
        get() = prefs.getString("deviceId", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("deviceId", it).apply()
        }

    fun installIfFirst() {
        if (!prefs.getBoolean("installed", false)) {
            prefs.edit().putBoolean("installed", true).apply()
            event("install")
        }
    }

    fun event(type: String, score: Int? = null, level: Int? = null) {
        val item = JSONObject()
            .put("type", type)
            .put("clientTime", Instant.now().toString())
        if (score != null) item.put("score", score)
        if (level != null) item.put("level", level)
        enqueue(item)
        flush()
    }

    private fun enqueue(item: JSONObject) {
        synchronized(this) {
            val queue = JSONArray(prefs.getString("queue", "[]"))
            queue.put(item)
            // Keep only the newest 50 queued events.
            val trimmed = JSONArray()
            for (i in maxOf(0, queue.length() - 50) until queue.length()) trimmed.put(queue.get(i))
            prefs.edit().putString("queue", trimmed.toString()).apply()
        }
    }

    fun flush() {
        // No API key needed: Firestore rules allow public create on
        // prism_pop_events, and the REST POST works without ?key=.
        // (v1.0.0 shipped with an empty key and silently never sent.)
        thread {
            while (true) {
                val item: JSONObject = synchronized(this) {
                    val queue = JSONArray(prefs.getString("queue", "[]"))
                    if (queue.length() == 0) return@thread
                    queue.getJSONObject(0)
                }
                if (!post(item)) return@thread // offline: retry next open
                synchronized(this) {
                    val queue = JSONArray(prefs.getString("queue", "[]"))
                    if (queue.length() > 0) queue.remove(0)
                    prefs.edit().putString("queue", queue.toString()).apply()
                }
            }
        }
    }

    private fun post(item: JSONObject): Boolean = try {
        val fields = JSONObject()
        fun s(k: String, v: String) = fields.put(k, JSONObject().put("stringValue", v))
        fun i(k: String, v: Int) = fields.put(k, JSONObject().put("integerValue", v.toString()))
        s("app", "arrow_maze")
        s("type", item.getString("type"))
        s("deviceId", deviceId)
        s("appVersion", BuildConfig.VERSION_NAME)
        s("clientTime", item.getString("clientTime"))
        if (item.has("score")) i("score", item.getInt("score"))
        if (item.has("level")) i("level", item.getInt("level"))
        val keyPart =
            if (BuildConfig.FIREBASE_API_KEY.isEmpty()) ""
            else "?key=${BuildConfig.FIREBASE_API_KEY}"
        val url = URL(
            "https://firestore.googleapis.com/v1/projects/bangla-golpo-studio" +
                "/databases/(default)/documents/prism_pop_events$keyPart"
        )
        (url.openConnection() as HttpURLConnection).run {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
            outputStream.write(JSONObject().put("fields", fields).toString().toByteArray())
            val code = responseCode
            disconnect()
            code in 200..299
        }
    } catch (_: Exception) {
        false // offline hole game cholbe
    }
}
