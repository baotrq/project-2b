package com.maxrave.simpmusic.ui.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

/** The cover and now playing widgets, drawn by [NowPlayingWidgets]. */
abstract class PlayerWidgetReceiver : AppWidgetProvider() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (!NowPlayingWidgets.onButton(intent.action)) super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) = NowPlayingWidgets.redraw()
}

/** The 2x2 cover widget. Keeps the name it had as a Glance widget, so the ones already placed stay. */
class TurntableWidgetReceiver : PlayerWidgetReceiver()

/** The 2x4 now playing widget. */
class NowPlayingWidgetReceiver : PlayerWidgetReceiver()
