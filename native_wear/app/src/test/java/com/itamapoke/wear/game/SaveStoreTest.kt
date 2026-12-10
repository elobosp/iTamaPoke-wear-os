package com.itamapoke.wear.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SaveStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun store() = SaveStore(tmp.root)

    @Test fun read_absent_returns_null() = assertNull(store().read())

    @Test fun write_then_read_round_trips() {
        store().write(byteArrayOf(1, 2, 3))
        assertArrayEquals(byteArrayOf(1, 2, 3), store().read())
    }

    @Test fun empty_file_reads_as_null() {
        File(tmp.root, "save.tpsave").writeBytes(ByteArray(0))
        assertNull(store().read())
    }

    @Test fun write_replaces_atomically() {
        store().write(byteArrayOf(1))
        store().write(byteArrayOf(2, 2))
        assertArrayEquals(byteArrayOf(2, 2), store().read())
        assertFalse(File(tmp.root, "save.tpsave.tmp").exists())
    }

    @Test fun leftover_tmp_does_not_replace_good_save() {
        store().write(byteArrayOf(5))
        File(tmp.root, "save.tpsave.tmp").writeBytes(byteArrayOf(0, 0, 0))
        assertArrayEquals(byteArrayOf(5), store().read())
    }
}
