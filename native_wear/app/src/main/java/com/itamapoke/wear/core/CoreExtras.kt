// Hand-written half of the bridge -- see jni_extra.cpp.
package com.itamapoke.wear.core

/** Receives the core's sound-effect ids (the firmware's SFX_* values). */
fun interface SfxListener {
    fun onSfx(id: Int)
}

object CoreExtras {
    init { System.loadLibrary("tpcore") }

    external fun exportState(): ByteArray
    external fun importState(data: ByteArray)
    external fun setSfxListener(listener: SfxListener?)
}
