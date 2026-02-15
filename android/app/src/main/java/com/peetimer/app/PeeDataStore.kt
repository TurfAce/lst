package com.peetimer.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

object PeeDataStore {

    private const val PREFS_NAME = "pee_timer_prefs"
    private const val KEY_RECORDS = "pee_records"

    private fun prefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getRecords(context: Context): List<Long> {
        val json = prefs(context).getString(KEY_RECORDS, "[]") ?: "[]"
        val arr = JSONArray(json)
        val list = mutableListOf<Long>()
        for (i in 0 until arr.length()) {
            list.add(arr.getLong(i))
        }
        return list
    }

    fun addRecord(context: Context): Long {
        val records = getRecords(context).toMutableList()
        val now = System.currentTimeMillis()
        records.add(0, now)
        // Keep last 50
        val trimmed = if (records.size > 50) records.subList(0, 50) else records
        saveRecords(context, trimmed)
        return now
    }

    fun getLastRecord(context: Context): Long? {
        val records = getRecords(context)
        return records.firstOrNull()
    }

    fun updateRecords(context: Context, records: List<Long>) {
        saveRecords(context, records)
    }

    private fun saveRecords(context: Context, records: List<Long>) {
        val arr = JSONArray()
        records.forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    fun formatElapsed(elapsedMs: Long): String {
        val totalMinutes = elapsedMs / 60000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60

        return when {
            hours >= 24 -> {
                val days = hours / 24
                val remHours = hours % 24
                "${days}日 ${remHours}時間"
            }
            hours > 0 -> "${hours}時間 ${minutes}分"
            else -> "${minutes}分"
        }
    }
}
