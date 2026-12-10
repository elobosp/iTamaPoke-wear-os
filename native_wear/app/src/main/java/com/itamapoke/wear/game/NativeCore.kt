package com.itamapoke.wear.game

import com.itamapoke.wear.core.Core
import com.itamapoke.wear.core.CoreExtras

object NativeCore : PetCore {
    override fun seed(seed: Int) = Core.tp_seed_random(seed)
    override fun importState(data: ByteArray) = CoreExtras.importState(data)
    override fun exportState(): ByteArray = CoreExtras.exportState()
    override fun tick(nowMs: Int) = Core.tp_tick(nowMs)
    override fun resume(nowMs: Int) = Core.tp_resume(nowMs)
    override fun setClock(nowMs: Int) = Core.tp_set_clock(nowMs)
    override fun ceremony() = Core.tp_ceremony() != 0
}
