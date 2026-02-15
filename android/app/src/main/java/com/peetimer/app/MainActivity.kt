package com.peetimer.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.peetimer.app.data.PeeRepository
import com.peetimer.app.data.SupabaseConfig
import org.json.JSONObject
import org.json.JSONArray

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            webViewClient = WebViewClient()
            webChromeClient = object : android.webkit.WebChromeClient() {
                override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage): Boolean {
                    android.util.Log.d("WebViewConsole", "${consoleMessage.message()} -- From line ${consoleMessage.lineNumber()} of ${consoleMessage.sourceId()}")
                    return true
                }
                override fun onJsAlert(view: android.webkit.WebView?, url: String?, message: String?, result: android.webkit.JsResult?): Boolean {
                    android.app.AlertDialog.Builder(this@MainActivity)
                        .setMessage(message)
                        .setPositiveButton(android.R.string.ok) { _, _ -> result?.confirm() }
                        .setCancelable(false)
                        .create()
                        .show()
                    return true
                }
            }
            addJavascriptInterface(PeeBridge(this@MainActivity), "AndroidBridge")
            android.webkit.WebView.setWebContentsDebuggingEnabled(true)
        }

        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    override fun onResume() {
        super.onResume()
        loadConfigAndSync()
    }

    private fun loadConfigAndSync() {
        webView.evaluateJavascript("localStorage.getItem('supabase_config')") { value ->
            if (value != null && value != "null") {
                try {
                    val cleaned = value.trim('"').replace("\\\"", "\"")
                    val json = org.json.JSONObject(cleaned)
                    val url = json.optString("url")
                    val key = json.optString("key")
                    if (url.isNotEmpty() && key.isNotEmpty()) {
                        com.peetimer.app.data.SupabaseConfig.URL = url
                        com.peetimer.app.data.SupabaseConfig.KEY = key
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            // Sync with Cloud and update WebView (now that config might be loaded)
            PeeRepository.sync(this) {
                syncDataToWebView()
                PeeTimerWidget.updateAllWidgets(this)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        syncDataFromWebView()
        PeeTimerWidget.updateAllWidgets(this)
        // Also trigger cloud sync if local data changed? 
        // For simplicity, we rely on immediate addRecord and explicit sync on load.
    }

    private fun syncDataToWebView() {
        val records = PeeDataStore.getRecords(this)
        if (records.isNotEmpty()) {
            val isoArray = records.joinToString(",") { "\"${java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(it))}\"" }
            val js = "localStorage.setItem('dog_pee_records', '[$isoArray]'); if(typeof updateElapsed === 'function'){updateElapsed(); renderHistory();}"
            
            // Run on UI thread just in case
            runOnUiThread {
                webView.evaluateJavascript(js, null)
            }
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
            PeeRepository.addRecord(context)
            runOnUiThread {
                PeeTimerWidget.updateAllWidgets(context)
            }
        }
        
        @JavascriptInterface
        fun saveSettings(url: String, key: String) {
            com.peetimer.app.data.SupabaseConfig.URL = url
            com.peetimer.app.data.SupabaseConfig.KEY = key
            // Trigger sync immediately
            PeeRepository.sync(context) {
                runOnUiThread {
                    syncDataToWebView()
                }
            }
        }
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
