package com.easyvolume.app

import android.content.Context
import android.media.AudioManager
import android.widget.Toast

/** Settings kept between launches. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("easyvolume", Context.MODE_PRIVATE)

    /** false = act like the phone's own buttons (media while playing, otherwise ringer); true = always media. */
    var mediaOnly: Boolean
        get() = sp.getBoolean("mediaOnly", false)
        set(v) = sp.edit().putBoolean("mediaOnly", v).apply()
}

object Volume {
    /** Same as pressing the phone's volume key: changes the volume and shows the system volume panel. */
    fun adjust(context: Context, up: Boolean) {
        val am = context.getSystemService(AudioManager::class.java) ?: return
        val dir = if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        val flags = AudioManager.FLAG_SHOW_UI
        try {
            if (Prefs(context).mediaOnly) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, flags)
            } else {
                am.adjustSuggestedStreamVolume(dir, AudioManager.USE_DEFAULT_STREAM_TYPE, flags)
            }
        } catch (e: SecurityException) {
            // e.g. lowering the ringer into Do Not Disturb isn't allowed — fall back to media
            try { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, flags) } catch (_: Exception) {}
        }
    }

    /** Sets one stream directly (used by the sliders in the app). */
    fun set(context: Context, stream: Int, value: Int) {
        val am = context.getSystemService(AudioManager::class.java) ?: return
        try {
            am.setStreamVolume(stream, value, 0)
        } catch (e: SecurityException) {
            Toast.makeText(context, "Do Not Disturb is on — this volume can't be changed now", Toast.LENGTH_SHORT).show()
        }
    }
}
