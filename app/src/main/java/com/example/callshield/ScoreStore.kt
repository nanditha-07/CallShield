package com.example.callshield

import android.content.Context

object ScoreStore {
    private fun prefs(c: Context) =
        c.getSharedPreferences("scores", Context.MODE_PRIVATE)

    private fun key(number: String) = number.filter { it.isDigit() }.takeLast(10)

    fun reports(c: Context, number: String) = prefs(c).getInt(key(number), 0)

    fun score(c: Context, number: String): Int {
        val counted = (reports(c, number) - 1).coerceAtLeast(0)
        return (100 - counted * 10).coerceAtLeast(0)
    }

    fun addReport(c: Context, number: String): Int {
        val total = reports(c, number) + 1
        prefs(c).edit().putInt(key(number), total).apply()
        return total
    }

    fun setLastCaller(c: Context, number: String?) {
        prefs(c).edit().putString("last", number)
            .putLong("lastTime", System.currentTimeMillis()).apply()
    }

    fun lastCaller(c: Context): String? {
        val age = System.currentTimeMillis() - prefs(c).getLong("lastTime", 0)
        return if (age < 60 * 60 * 1000) prefs(c).getString("last", null) else null
    }

    fun reset(c: Context) {
        prefs(c).edit().clear().apply()
    }
}