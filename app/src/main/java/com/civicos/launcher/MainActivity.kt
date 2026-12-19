package com.civicos.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Base64
import android.view.KeyEvent
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class MainActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var audio: AudioManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audio = getSystemService(AUDIO_SERVICE) as AudioManager
        window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        goImmersive()

        web = WebView(this)
        web.setBackgroundColor(Color.BLACK)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = true
        // The dashboard is fully local; never navigate away from it.
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
        }
        web.webChromeClient = WebChromeClient()
        web.addJavascriptInterface(Bridge(), "Civic")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    @Suppress("DEPRECATION")
    private fun goImmersive() {
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }

    // Re-hide the system bars whenever we regain focus (e.g. after returning from Maps)
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goImmersive()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun launchPackage(pkg: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { startActivity(intent); true } catch (e: Exception) { false }
    }

    private fun startSafely(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { startActivity(intent); true } catch (e: Exception) { false }
    }

    private fun drawableToPngBase64(d: Drawable, size: Int): String {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        d.setBounds(0, 0, size, size)
        d.draw(canvas)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    // JS-bridge methods run on a WebView background thread, so anything touching UI goes through runOnUiThread.
    inner class Bridge {
        @JavascriptInterface fun setVolume(percent: Int) {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val level = Math.round(max * percent.coerceIn(0, 100) / 100.0f)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
        }

        @JavascriptInterface fun getVolume(): Int {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (max <= 0) return 0
            return audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max
        }

        @JavascriptInterface fun media(action: String) {
            val code = when (action) {
                "play" -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
                "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                else -> return
            }
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        }

        @JavascriptInterface fun openMaps() {
            runOnUiThread {
                val ok = launchPackage("com.google.android.apps.maps") ||
                    startSafely(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")))
                if (!ok) toast("No maps app found on this head unit")
            }
        }

        @JavascriptInterface fun openApp(which: String) {
            runOnUiThread {
                val ok = when (which) {
                    "youtube" -> launchPackage("com.google.android.youtube")
                    "ytmusic" -> launchPackage("com.google.android.apps.youtube.music")
                    "spotify" -> launchPackage("com.spotify.music")
                    "bluetooth" -> startSafely(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    "settings" -> startSafely(Intent(Settings.ACTION_SETTINGS))
                    "phone" -> startSafely(Intent(Intent.ACTION_DIAL))
                    else -> false
                }
                if (!ok) toast("App not installed on this head unit")
            }
        }

        @JavascriptInterface fun launch(pkg: String) {
            runOnUiThread { if (!launchPackage(pkg)) toast("Unable to open app") }
        }

        /** JSON array of {label, pkg} for every launchable app (except CivicOS itself). */
        @JavascriptInterface fun getApps(): String {
            val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val seen = HashSet<String>()
            val items = packageManager.queryIntentActivities(query, 0)
                .filter { it.activityInfo.packageName != packageName && seen.add(it.activityInfo.packageName) }
                .map { Pair(it.loadLabel(packageManager).toString(), it.activityInfo.packageName) }
                .sortedBy { it.first.lowercase() }
            val arr = JSONArray()
            for ((label, pkg) in items) arr.put(JSONObject().put("label", label).put("pkg", pkg))
            return arr.toString()
        }

        /** Base64 PNG of an app's icon. */
        @JavascriptInterface fun getIcon(pkg: String): String {
            return try { drawableToPngBase64(packageManager.getApplicationIcon(pkg), 96) } catch (e: Exception) { "" }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Back only closes overlays; a launcher must never exit to nothing.
        web.evaluateJavascript("window.handleBack && window.handleBack()", null)
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
