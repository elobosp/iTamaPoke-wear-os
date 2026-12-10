package com.itamapoke.wear.game

import java.io.File
import java.io.FileOutputStream

/** The save blob on disk. Written to a temp file first and renamed over the
 *  old one, so being killed mid-write leaves the previous save intact. */
class SaveStore(private val dir: File) {
    private val target = File(dir, "save.tpsave")
    private val temp = File(dir, "save.tpsave.tmp")

    fun read(): ByteArray? =
        if (target.isFile && target.length() > 0) target.readBytes() else null

    fun write(bytes: ByteArray) {
        dir.mkdirs()
        FileOutputStream(temp).use {
            it.write(bytes)
            it.fd.sync()
        }
        if (!temp.renameTo(target)) {
            // Windows (unit tests) refuses to rename over a file; Android does not.
            target.delete()
            check(temp.renameTo(target)) { "could not replace ${target.name}" }
        }
    }
}
