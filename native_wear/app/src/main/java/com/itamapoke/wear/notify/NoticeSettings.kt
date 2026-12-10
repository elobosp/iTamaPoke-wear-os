// The player's choice about notices, together with the system's permission.
package com.itamapoke.wear.notify

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat

/** [ask] shows the system's permission request. */
class NoticeSettings(private val context: Context, private val ask: () -> Unit) {
    private val prefs = context.getSharedPreferences("settings", 0)
    private var revision by mutableIntStateOf(0)  // redraws the settings row

    private val allowed: Boolean
        get() = NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** A notice would really be shown. */
    val on: Boolean
        get() = revision >= 0 && prefs.getBoolean("notices", true) && allowed

    fun toggle() {
        val wanted = !on
        prefs.edit().putBoolean("notices", wanted).apply()
        if (wanted && !allowed) ask()
        changed()
    }

    /** The first time only; later it is the settings row that asks. */
    fun askOnce() {
        if (allowed || prefs.getBoolean("askedNotices", false)) return
        prefs.edit().putBoolean("askedNotices", true).apply()
        ask()
    }

    fun changed() {
        revision++
    }
}
