package com.easyvolume.app

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tiles — work from inside any app (pull down the notification panel). */
abstract class VolumeTile(private val up: Boolean) : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
        // pulling down the panel also re-attaches the widget buttons
        VolumeWidget.refreshAll(this)
    }

    override fun onClick() {
        Volume.adjust(this, up)
    }
}

class VolumeUpTile : VolumeTile(up = true)
class VolumeDownTile : VolumeTile(up = false)

/** After restart / update: make sure the widget buttons work. */
class RefreshReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
        VolumeWidget.refreshAll(context)
    }
}
