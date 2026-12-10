// Tiny HTTP server on 127.0.0.1 for devices with no WebView (Wear OS has
// none -- WebView() throws UnsupportedOperationException). It serves the
// bundled web/ folder and the player's adb-pushed mons/ files, and the game
// then runs in the watch's own browser at http://127.0.0.1:PORT/. A fixed
// port keeps the browser origin -- and with it the IndexedDB save -- stable,
// and http://127.0.0.1 counts as a secure context. Loopback only: nothing on
// the network can reach it.
package com.itamapoke.web

import android.content.Context
import android.net.Uri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

class LocalServer private constructor(private val context: Context) {
    private val ext = ExtMons(context.getExternalFilesDir(null) ?: context.filesDir)
    private val pool = Executors.newCachedThreadPool()
    private var server: ServerSocket? = null

    @Synchronized
    @Throws(IOException::class)
    fun start() {
        if (server != null) return
        val s = ServerSocket()
        s.reuseAddress = true
        s.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT))
        server = s
        Thread {
            while (!s.isClosed) {
                try {
                    val c = s.accept()
                    pool.execute { handle(c) }
                } catch (e: IOException) {
                    break
                }
            }
        }.apply { isDaemon = true; name = "tp-http" }.start()
    }

    @Synchronized
    fun stop() {
        server?.close()
        server = null
    }

    private fun readLine(input: InputStream): String? {
        val sb = StringBuilder()
        while (sb.length < 8192) {
            val b = input.read()
            if (b < 0) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) return sb.toString().trimEnd('\r')
            sb.append(b.toChar())
        }
        return null
    }

    private fun handle(sock: Socket) {
        try {
            sock.use {
                it.soTimeout = 10000
                val input = BufferedInputStream(it.getInputStream())
                val out = BufferedOutputStream(it.getOutputStream())
                val reqLine = readLine(input) ?: return
                while (true) {   // drain the headers; none are needed
                    val l = readLine(input) ?: break
                    if (l.isEmpty()) break
                }
                val parts = reqLine.split(" ")
                if (parts.size < 2) return
                val head = parts[0] == "HEAD"
                if (parts[0] != "GET" && !head) {
                    respond(out, 405, "text/plain", "method not allowed".byteInputStream(), 18, head)
                    return
                }
                route(out, Uri.decode(parts[1].substringBefore('?').substringBefore('#')), head)
            }
        } catch (e: IOException) {
            // client went away or timed out: nothing to do
        }
    }

    private fun route(out: OutputStream, rawPath: String, head: Boolean) {
        var path = rawPath.trimStart('/')
        if (path.isEmpty()) path = "index.html"
        if (path.contains("..") || path.contains('\\')) {
            respond(out, 400, "text/plain", "bad path".byteInputStream(), 8, head); return
        }
        if (path == "extmons/index.json") {
            val b = ext.indexJson().toByteArray()
            respond(out, 200, "application/json", b.inputStream(), b.size.toLong(), head); return
        }
        if (path.startsWith("extmons/")) {
            val name = path.removePrefix("extmons/")
            val f = if ('/' in name) null else ext.file(name)
            if (f == null) { notFound(out, head); return }
            respond(out, 200, ext.mime(name), FileInputStream(f), f.length(), head); return
        }
        try {
            val bytes = context.assets.open("web/$path").use { it.readBytes() }
            respond(out, 200, mimeFor(path), bytes.inputStream(), bytes.size.toLong(), head)
        } catch (e: FileNotFoundException) {
            notFound(out, head)
        }
    }

    private fun notFound(out: OutputStream, head: Boolean) =
        respond(out, 404, "text/plain", "not found".byteInputStream(), 9, head)

    private fun mimeFor(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
        "html" -> "text/html; charset=utf-8"
        "js" -> "text/javascript; charset=utf-8"
        "wasm" -> "application/wasm"   // streaming compile requires this exact type
        "json", "webmanifest" -> "application/json"
        "png" -> "image/png"
        else -> "application/octet-stream"
    }

    private fun respond(out: OutputStream, status: Int, mime: String, body: InputStream, length: Long, head: Boolean) {
        val reason = when (status) { 200 -> "OK"; 400 -> "Bad Request"; 404 -> "Not Found"; else -> "Error" }
        out.write(
            ("HTTP/1.1 $status $reason\r\nContent-Type: $mime\r\nContent-Length: $length\r\n" +
                "Cache-Control: no-cache\r\nConnection: close\r\n\r\n").toByteArray()
        )
        body.use { if (!head) it.copyTo(out) }
        out.flush()
    }

    companion object {
        const val PORT = 18080
        @Volatile private var inst: LocalServer? = null
        fun get(ctx: Context): LocalServer =
            inst ?: synchronized(this) { inst ?: LocalServer(ctx.applicationContext).also { inst = it } }
    }
}
