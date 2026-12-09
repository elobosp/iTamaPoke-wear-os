// Minimal WebView shell for the browser build: serves browser_ver/web/
// (copied into this module's assets/web/ by the CI workflow, or by hand --
// see this folder's README.md) from inside the APK. No server, no network
// permission. Hand-rolled rather than Capacitor/Cordova to keep the port
// dependency-free.
//
// Two things a bare WebView does not give you, both required here:
//
//  * A real https origin. Plain file:///android_asset/ URLs are a
//    second-class origin in Chromium -- IndexedDB (where the save and the
//    user's sprites live) and the service worker are unreliable or refused
//    there. WebViewAssetLoader maps the bundled files to
//    https://appassets.androidplatform.net/assets/..., which behaves like
//    any normal site, offline.
//
//  * A file chooser. `<input type="file">` in a WebView does nothing at
//    all unless the host app implements onShowFileChooser and hands the
//    picked URIs back. Without it "Load sprites…" would be a dead button,
//    and the whole point of this shell is that the player picks their own
//    sprite/cry/dex files on the phone.
package com.itamapoke.web

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewAssetLoader
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream

// Serves the player's own mons/ files (put there with `adb push`, since a
// watch has no file picker) at /extmons/ -- see web/extassets.js. Lists them
// in index.json; serves each by bare name. Only the known mons file names
// are exposed, and no path separators ever reach the File().
private class ExtMonsHandler(private val filesDir: File) : WebViewAssetLoader.PathHandler {
    private val known = Regex(
        "^(thumbs\\.bin|ps?\\d{1,3}\\.bin|psnd\\d{1,3}\\.(m4a|mp3|wav|ogg)|dex_entries_[a-z]{2}\\.txt)$",
        RegexOption.IGNORE_CASE
    )

    // `adb push mons <files dir>` lands in files/mons; pushing the files
    // straight in works too.
    private fun base(): File = File(filesDir, "mons").takeIf { it.isDirectory } ?: filesDir

    override fun handle(path: String): WebResourceResponse? {
        val dir = base()
        if (path == "index.json") {
            val arr = JSONArray()
            dir.listFiles()?.filter { it.isFile && known.matches(it.name) }?.forEach {
                arr.put(JSONObject().put("name", it.name).put("size", it.length()).put("mtime", it.lastModified()))
            }
            return WebResourceResponse("application/json", "utf-8", arr.toString().byteInputStream())
        }
        if (!known.matches(path)) return null
        val f = File(dir, path)
        if (!f.isFile) return null
        val mime = when {
            path.endsWith(".txt", true) -> "text/plain"
            path.endsWith(".m4a", true) -> "audio/mp4"
            else -> "application/octet-stream"
        }
        return WebResourceResponse(mime, null, FileInputStream(f))
    }
}

class MainActivity : AppCompatActivity() {

    private var pendingChooser: ValueCallback<Array<Uri>>? = null

    // Receives whatever the system picker returns and forwards it to the
    // page's <input type="file" multiple>. A cancelled picker must still
    // resolve the callback (with null), or the input stays locked.
    private val pickFiles =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val cb = pendingChooser ?: return@registerForActivityResult
            pendingChooser = null
            val uris = mutableListOf<Uri>()
            val data = result.data
            if (result.resultCode == RESULT_OK && data != null) {
                data.clipData?.let { clip ->
                    for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
                }
                if (uris.isEmpty()) data.data?.let { uris.add(it) }
            }
            cb.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A watch must be allowed to sleep (small battery); a phone keeps the
        // game on while you play.
        val isWatch = packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)
        if (!isWatch) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val webView = WebView(this)
        setContentView(webView)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.settings.allowFileAccess = false

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            // getExternalFilesDir also creates the folder, so `adb push` has a target.
            .apply { getExternalFilesDir(null)?.let { addPathHandler("/extmons/", ExtMonsHandler(it)) } }
            .build()

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                pendingChooser?.onReceiveValue(null)
                pendingChooser = filePathCallback
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    // The page's accept= lists .bin/.txt/.m4a etc.; Android's
                    // picker filters by MIME, and "*/*" is the only value that
                    // reliably shows every one of those across file apps.
                    type = "*/*"
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
                return try {
                    pickFiles.launch(Intent.createChooser(intent, "Select files"))
                    true
                } catch (e: Exception) {
                    pendingChooser = null
                    filePathCallback.onReceiveValue(null)
                    false
                }
            }
        }

        // ?watch=1 switches the page to the round full-screen layout.
        webView.loadUrl(
            "https://appassets.androidplatform.net/assets/web/index.html" + if (isWatch) "?watch=1" else ""
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
