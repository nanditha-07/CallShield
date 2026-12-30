package com.example.callshield

import android.os.Handler
import android.os.Looper
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object AiHelper {
    private const val API_KEY = "PASTE_YOUR_API_KEY_HERE"
    private const val FALLBACK =
        "AI is unavailable. If they want money or secrecy, hang up and call family."

    fun explain(flags: List<String>, notes: String, onResult: (String) -> Unit) {
        thread {
            val answer = try {
                ask(flags, notes)
            } catch (e: Exception) {
                Log.e("CallShield", "AI failed", e)
                offlineAdvice(flags)
            }
            Handler(Looper.getMainLooper()).post { onResult(answer) }
        }
    }

    private fun offlineAdvice(flags: List<String>): String {
        if (flags.isEmpty()) return FALLBACK
        return "Offline advice: you ticked ${flags.size} warning sign(s): " +
                flags.joinToString(", ") + ". Don't pay or share any details. " +
                "Hang up and call your family or 1930."
    }
    private fun ask(flags: List<String>, notes: String): String {
        val prompt = """
            You help people in India spot "digital arrest" phone scams.
            The user is on a call now and may be frightened.
            Warning signs ticked: ${flags.joinToString("; ").ifEmpty { "none" }}
            What the caller said: ${notes.ifEmpty { "not given" }}
            In under 40 simple words, say why this may be a scam and the
            one safest thing to do now. Never tell them to pay, share
            details or stay on the call. Use plain text only.Never claim 100% certainty. Do not say police never call; say real
            police do  not arrest people or demand money over a call.
            If the details do not suggest a scam, say so, and suggest checking
            by calling the organisation's official number.
        """.trimIndent()

        val body = JSONObject()
            .put("model", "gemini-3.5-flash-lite")
            .put("input", prompt)

        val url = URL("https://generativelanguage.googleapis.com/v1beta/interactions")
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 10000
            conn.readTimeout = 45000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", API_KEY)
            conn.outputStream.use { it.write(body.toString().toByteArray()) }

            if (conn.responseCode != 200) {
                val error = conn.errorStream?.bufferedReader()?.readText()
                throw Exception("Error ${conn.responseCode}: $error")
            }
            val reply = JSONObject(conn.inputStream.bufferedReader().readText())
            val steps = reply.getJSONArray("steps")
            for (i in 0 until steps.length()) {
                val step = steps.getJSONObject(i)
                if (step.optString("type") == "model_output") {
                    return step.getJSONArray("content")
                        .getJSONObject(0).getString("text").trim()
                }
            }
            throw Exception("No answer in reply")
        } finally {
            conn.disconnect()
        }
    }
}