package com.peetimer.app
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.peetimer.app.data.PeeRepository

class PeeRecordReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.peetimer.app.ACTION_RECORD_PEE") {
            PeeRepository.addRecord(context)
            Toast.makeText(context, "🐾 記録しました！", Toast.LENGTH_SHORT).show()
            PeeTimerWidget.updateAllWidgets(context)
        }
    }
}
