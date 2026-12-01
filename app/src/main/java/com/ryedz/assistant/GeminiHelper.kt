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

    fun getBackendUrl(ctx: Context): String =
        getPrefs(ctx).getString("backend_url",
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent")
            ?: ""

    fun setBackendUrl(ctx: Context, url: String) {
        getPrefs(ctx).edit().putString("backend_url", url).apply()
    }

    fun ask(ctx: Context, prompt: String, cb: (String) -> Unit) {
        val key = getApiKey(ctx)
        if (key.isBlank()) { cb("API key belum diisi di pengaturan."); return }

        val body = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            }))
        }
        post(ctx, body, cb)
    }

    fun askImage(ctx: Context, base64: String, cb: (String) -> Unit) {
        val key = getApiKey(ctx)
        if (key.isBlank()) { cb("API key belum diisi."); return }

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
        val key = getApiKey(ctx)
        val url = "${getBackendUrl(ctx)}?key=$key"
        val req = Request.Builder()
            .url(url)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).enqueue(object : Callback {
            override fun onResponse(call: Call, res: Response) {
                val text = try {
                    JSONObject(res.body?.string() ?: "{}")
                        .getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts")
                        .getJSONObject(0).getString("text")
                } catch (e: Exception) { "Gagal parse: ${e.message}" }
                cb(text)
            }
            override fun onFailure(call: Call, e: IOException) { cb("Error: ${e.message}") }
        })
    }
}
