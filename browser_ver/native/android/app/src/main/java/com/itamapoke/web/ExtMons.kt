// The player's own mons/ files, put on the device with `adb push` (a watch
// has no file picker). Shared by the WebView path (MainActivity's asset
// loader) and the browser path (LocalServer). Only the known mons file
// names are ever listed or served, and no path separator reaches File().
package com.itamapoke.web

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ExtMons(private val filesDir: File) {
    private val known = Regex(
        "^(thumbs\\.bin|ps?\\d{1,3}\\.bin|psnd\\d{1,3}\\.(m4a|mp3|wav|ogg)|dex_entries_[a-z]{2}\\.txt)$",
        RegexOption.IGNORE_CASE
    )

    // `adb push mons <files dir>` lands in files/mons; pushing the files
    // straight in works too.
    private fun base(): File = File(filesDir, "mons").takeIf { it.isDirectory } ?: filesDir

    fun indexJson(): String {
        val arr = JSONArray()
        base().listFiles()?.filter { it.isFile && known.matches(it.name) }?.forEach {
            arr.put(JSONObject().put("name", it.name).put("size", it.length()).put("mtime", it.lastModified()))
        }
        return arr.toString()
    }

    fun file(name: String): File? {
        if (!known.matches(name)) return null
        return File(base(), name).takeIf { it.isFile }
    }

    fun mime(name: String): String = when {
        name.endsWith(".txt", true) -> "text/plain"
        name.endsWith(".m4a", true) -> "audio/mp4"
        else -> "application/octet-stream"
    }
}
