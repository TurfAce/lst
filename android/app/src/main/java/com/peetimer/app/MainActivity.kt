package com.peetimer.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            addJavascriptInterface(PeeBridge(this@MainActivity), "AndroidBridge")
        }

        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    override fun onResume() {
        super.onResume()
        // Sync data from SharedPreferences to WebView localStorage
        syncDataToWebView()
    }

    override fun onPause() {
        super.onPause()
        // Sync data from WebView to SharedPreferences
        syncDataFromWebView()
        PeeTimerWidget.updateAllWidgets(this)
    }

    private fun syncDataToWebView() {
        val records = PeeDataStore.getRecords(this)
        if (records.isNotEmpty()) {
            val isoArray = records.joinToString(",") { "\"${java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(it))}\"" }
            val js = "localStorage.setItem('dog_pee_records', '[$isoArray]'); if(typeof updateElapsed === 'function'){updateElapsed(); renderHistory();}"
            webView.evaluateJavascript(js, null)
        }
    }

    private fun syncDataFromWebView() {
        webView.evaluateJavascript("localStorage.getItem('dog_pee_records')") { value ->
            // value comes as a JSON string like "\"[...]\""
            if (value != null && value != "null") {
                val cleaned = value.trim('"').replace("\\\"", "\"")
                try {
                    val arr = org.json.JSONArray(cleaned)
                    val records = mutableListOf<Long>()
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    for (i in 0 until arr.length()) {
                        val iso = arr.getString(i)
                        try {
                            val date = sdf.parse(iso.substringBefore("."))
                            if (date != null) records.add(date.time)
                        } catch (_: Exception) {}
                    }
                    // Save to SharedPreferences so widget can read it
                    val prefs = getSharedPreferences("pee_timer_prefs", MODE_PRIVATE)
                    val jsonArr = org.json.JSONArray()
                    records.forEach { jsonArr.put(it) }
                    prefs.edit().putString("pee_records", jsonArr.toString()).apply()
                } catch (_: Exception) {}
            }
        }
    }

    inner class PeeBridge(private val context: android.content.Context) {
        @JavascriptInterface
        fun recordPee() {
            PeeDataStore.addRecord(context)
            PeeTimerWidget.updateAllWidgets(context)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }
}
