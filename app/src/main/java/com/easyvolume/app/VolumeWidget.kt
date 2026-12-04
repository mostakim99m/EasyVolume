package com.easyvolume.app

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews

/** Home-screen widget: [ − ]  [ speaker → opens app ]  [ + ] */
class VolumeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, views(context))
    }

    companion object {
        /**
         * Some phones (Realme/Oppo/Xiaomi…) "force stop" an app when it is swiped away, which cancels
         * the widget's buttons. We re-attach them every time any part of the app runs.
         */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, VolumeWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(context))
        }

        private fun views(context: Context) = RemoteViews(context.packageName, R.layout.widget_volume).apply {
            setOnClickPendingIntent(R.id.btn_up, key(context, VolumeKeyActivity.ACTION_UP, 1))
            setOnClickPendingIntent(R.id.btn_down, key(context, VolumeKeyActivity.ACTION_DOWN, 2))
            setOnClickPendingIntent(
                R.id.btn_open,
                PendingIntent.getActivity(
                    context, 3,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        }

        // Buttons open an invisible activity instead of sending a broadcast: phones with strict
        // "auto-launch" rules block broadcasts to a closed app, but always allow a tap that opens an activity.
        private fun key(context: Context, action: String, code: Int): PendingIntent =
            PendingIntent.getActivity(
                context, code,
                Intent(context, VolumeKeyActivity::class.java)
                    .setAction(action)
                    .addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or Intent.FLAG_ACTIVITY_NO_HISTORY,
                    ),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
    }
}

/** Invisible (Theme.NoDisplay): changes the volume and closes at once. */
class VolumeKeyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        when (intent?.action) {
            ACTION_UP -> Volume.adjust(this, up = true)
            ACTION_DOWN -> Volume.adjust(this, up = false)
        }
        VolumeWidget.refreshAll(this)
        finish()
    }

    companion object {
        const val ACTION_UP = "com.easyvolume.app.VOLUME_UP"
        const val ACTION_DOWN = "com.easyvolume.app.VOLUME_DOWN"
    }
}
