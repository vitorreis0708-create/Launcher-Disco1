package com.vitor.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var torch = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        web = WebView(this)
        web.setBackgroundColor(Color.BLACK)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl("file:///android_asset/index.html")
        setContentView(web)
    }

    override fun onNewIntent(i: Intent?) {
        super.onNewIntent(i)
        web.evaluateJavascript("window.voltarInicio&&voltarInicio()", null)
    }

    override fun onBackPressed() {}

    inner class Bridge {
        @JavascriptInterface
        fun apps(): String {
            val pm = packageManager
            val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val arr = JSONArray()
            pm.queryIntentActivities(q, 0)
                .filter { it.activityInfo.packageName != packageName }
                .sortedBy { it.loadLabel(pm).toString().lowercase() }
                .forEach {
                    val d = it.loadIcon(pm)
                    val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                    val c = Canvas(bmp); d.setBounds(0, 0, 96, 96); d.draw(c)
                    val out = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    arr.put(JSONObject().put("n", it.loadLabel(pm).toString())
                        .put("p", it.activityInfo.packageName)
                        .put("i", Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)))
                }
            return arr.toString()
        }
        @JavascriptInterface
        fun abrir(pkg: String) {
            packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
        }
        @JavascriptInterface
        fun bateria(): String {
            val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val nivel = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val i = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val carga = (i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
            return "$nivel,$carga"
        }
        @JavascriptInterface
        fun vibrar() {
            val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            v.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
        }
        @JavascriptInterface
        fun lanterna(): Boolean {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            try { torch = !torch; cm.setTorchMode(cm.cameraIdList[0], torch) } catch (e: Exception) { torch = false }
            return torch
        }
        @JavascriptInterface
        fun fundo(): String = getSharedPreferences("l", 0).getString("fav", "") ?: ""
        @JavascriptInterface
        fun salvarFav(s: String) { getSharedPreferences("l", 0).edit().putString("fav", s).apply() }
    }
}
