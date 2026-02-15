package com.peetimer.app.data

import android.content.Context
import android.util.Log
import com.peetimer.app.PeeDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PeeRepository {
    private const val TAG = "PeeRepository"

    fun addRecord(context: Context) {
        // Optimistic UI update: Save to local SharedPrefs immediately
        val timestamp = PeeDataStore.addRecord(context)
        Log.d(TAG, "Local record added: $timestamp")

        // Sync to Cloud
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val service = RetrofitClient.instance
                if (service == null) {
                    Log.w(TAG, "Supabase not configured, skipping cloud sync")
                    return@launch
                }

                val iso = formatIso(timestamp)
                val log = PeeLog(
                    groupId = SupabaseConfig.DEFAULT_GROUP_ID,
                    recordedAt = iso
                )
                service.addLog(log)
                Log.d(TAG, "Cloud sync success")
            } catch (e: Exception) {
                Log.e(TAG, "Cloud sync failed", e)
                // TODO: Add to retry queue? For now just log error.
            }
        }
    }

    fun sync(context: Context, onComplete: () -> Unit = {}) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val service = RetrofitClient.instance
                if (service == null) {
                    return@launch
                }

                val logs = service.getLogs()
                val timestamps = logs.mapNotNull { parseIso(it.recordedAt) }
                
                // Merge with local? Or overwrite locally?
                // For simplicity, overwrite local with cloud data (source of truth)
                // But we should keep unsynced local data... 
                // Let's just merge and sort.
                
                val currentLocal = PeeDataStore.getRecords(context)
                val merged = (currentLocal + timestamps).distinct().sortedDescending().take(50)
                
                // Update SharedPrefs directly (PeeDataStore needs update method?)
                // Actually PeeDataStore.saveRecords is private. I should make it public or add update method.
                // Or simply add one by one? No, efficient bulk update needed.
                
                // I will add updateRecords public method to PeeDataStore
                PeeDataStore.updateRecords(context, merged)
                
                Log.d(TAG, "Sync complete, ${merged.size} records")
                
                CoroutineScope(Dispatchers.Main).launch {
                    onComplete()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Sync failed", e)
            }
        }
    }

    private fun formatIso(time: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(time))
    }

    private fun parseIso(iso: String): Long? {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US) // Supabase returns microsec sometimes, let's lenient parse
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            // Handle varying precision if needed. For now simple parse.
            // Supabase ISO string: "2023-10-27T10:00:00+00:00"
            // Or "2023-10-27T10:00:00.123456+00:00"
            // Gson might handle it? No, String.
            // Let's try basic ISO parse
            val zdt = java.time.ZonedDateTime.parse(iso)
            return zdt.toInstant().toEpochMilli()
        } catch (e: Exception) {
            Log.e(TAG, "Parse error: $iso", e)
            return null
        }
    }
}
