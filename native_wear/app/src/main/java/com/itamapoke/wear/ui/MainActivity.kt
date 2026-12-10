package com.itamapoke.wear.ui

import android.os.Bundle
import android.os.SystemClock
import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.itamapoke.wear.assets.MonsDir
import com.itamapoke.wear.audio.CryPlayer
import com.itamapoke.wear.audio.Sound
import com.itamapoke.wear.core.Core
import com.itamapoke.wear.core.CoreExtras
import com.itamapoke.wear.game.Game
import com.itamapoke.wear.game.NativeCore
import com.itamapoke.wear.game.SaveStore
import com.itamapoke.wear.game.coreLanguageFor
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var game: Game
    private lateinit var mons: MonsDir
    private lateinit var sound: Sound
    private val cry = CryPlayer()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Asking for the external dir also creates it, which is where
        // `adb push Resources/mons` puts the player's files.
        mons = MonsDir(getExternalFilesDir(null) ?: filesDir)
        sound = Sound(this)
        // Before start(): loading can already raise a sound.
        CoreExtras.setSfxListener { sound.play(it) }
        game = Game(SaveStore(filesDir), NativeCore)
        if (game.start(SystemClock.elapsedRealtime())) {
            Core.tp_set_language(coreLanguageFor(Locale.getDefault().language))
        }
        // One bezel click scrolls this far, so it moves the focus one slot.
        val clickPx = ViewConfiguration.get(this).scaledVerticalScrollFactor
        val focus = FocusRing(Action.values().size, clickPx)
        setContent { PetScene(game, mons, focus, sound::play, cry) }
    }

    override fun onResume() {
        super.onResume()
        mons.clearCache()  // files may have been pushed meanwhile
    }

    override fun onPause() {
        game.pause(SystemClock.elapsedRealtime())
        sound.release()
        cry.stop()
        super.onPause()
    }
}
