package com.ryedz.assistant

import android.content.Context
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

object GeminiHelper {

    private val client = OkHttpClient()

    private fun getPrefs(ctx: Context) =
        ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun getApiKey(ctx: Context): String =
        getPrefs(ctx).getString("gemini_key", "") ?: ""
    fun setApiKey(ctx: Context, key: String) {
        getPrefs(ctx).edit().putString("gemini_key", key).apply()
    }

    fun getModel(ctx: Context): String =
        getPrefs(ctx).getString("model", "gemini-1.5-flash") ?: "gemini-1.5-flash"
    fun setModel(ctx: Context, m: String) {
        getPrefs(ctx).edit().putString("model", m.ifBlank { "gemini-1.5-flash" }).apply()
    }

    fun getBackendUrl(ctx: Context): String =
        getPrefs(ctx).getString("backend_url",
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent")
            ?: ""
    fun setBackendUrl(ctx: Context, url: String) {
        val u = if (url.isBlank())
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent"
        else url
        getPrefs(ctx).edit().putString("backend_url", u).apply()
    }

    private fun buildUrl(ctx: Context): String {
        val base = getBackendUrl(ctx)
        val model = getModel(ctx)
        // Kalau base masih default (ada gemini-1.5-flash di path), replace dengan model yg dipilih
        val fixed = if (base.contains("/models/"))
            base.replace(Regex("/models/[^:]+:"), "/models/$model:")
        else base
        val sep = if (fixed.contains("?")) "&" else "?"
        return "$fixed${sep}key=${getApiKey(ctx)}"
    }

    fun ask(ctx: Context, prompt: String, cb: (String) -> Unit) {
        if (getApiKey(ctx).isBlank()) { cb("API key belum diisi."); return }

        val body = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            }))
        }
        post(ctx, body, cb)
    }

    fun askImage(ctx: Context, base64: String, cb: (String) -> Unit) {
        if (getApiKey(ctx).isBlank()) { cb("API key belum diisi."); return }

        val body = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().apply {
                    put("inline_data", JSONObject().apply {
                        put("mime_type", "image/png")
                        put("data", base64)
                    })
                }))
            }))
        }
        post(ctx, body, cb)
    }

    private fun post(ctx: Context, body: JSONObject, cb: (String) -> Unit) {
        val req = Request.Builder()
            .url(buildUrl(ctx))
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).enqueue(object : Callback {
            override fun onResponse(call: Call, res: Response) {
                val raw = res.body?.string() ?: "{}"
                val text = try {
                    JSONObject(raw).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts")
                        .getJSONObject(0).getString("text")
                } catch (e: Exception) {
                    "Gagal parse (HTTP ${res.code}): ${e.message}\n$raw"
                }
                cb(text)
            }
            override fun onFailure(call: Call, e: IOException) { cb("Error: ${e.message}") }
        })
    }
}
