package com.maxrave.simpmusic.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.kmpalette.palette.graphics.Palette
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.MainActivity
import com.maxrave.simpmusic.R
import com.maxrave.simpmusic.extension.getColorFromPalette
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import com.maxrave.simpmusic.widget.WidgetNowPlayingTracker
import com.maxrave.simpmusic.widget.WidgetPlayback
import com.maxrave.simpmusic.widget.WidgetSong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Draws the 2x2 cover widget and the 2x4 now playing widget.
 *
 * Plain RemoteViews: the launcher keeps its views from one update to the next, so a new song simply
 * replaces the old one.
 */
object NowPlayingWidgets : KoinComponent {
    private const val TAG = "Widget"
    private const val PREFIX = "com.maxrave.simpmusic.widget."
    private const val ACTION_PREVIOUS = PREFIX + "PREVIOUS"
    private const val ACTION_PLAY_PAUSE = PREFIX + "PLAY_PAUSE"
    private const val ACTION_NEXT = PREFIX + "NEXT"

    /** Every bitmap is copied into the update, and the system caps an update's total. */
    private const val COVER_PX = 512

    /** An update waits this long for its cover, then goes out without it. */
    private const val COVER_WAIT_MS = 5_000L

    private val handler: MediaPlayerHandler by inject()
    private val sharedViewModel: SharedViewModel by inject()

    private val tracker by lazy { WidgetNowPlayingTracker(handler) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val redraws = MutableStateFlow(0)
    private lateinit var appContext: Context

    /** The last cover drawn, so a pause needs no second decode. */
    private var cover: Bitmap? = null
    private var coverUrl: String? = null

    fun start(context: Context) {
        appContext = context.applicationContext
        tracker.start(scope)
        scope.launch {
            combine(tracker.state, redraws) { playback, redraw -> playback to redraw }
                .collectLatest { (playback, redraw) ->
                    // No song yet: a process just started. The widget still shows the last one, which
                    // beats blanking it, unless the launcher itself asked for a first drawing.
                    if (playback.song == null && redraw == 0) return@collectLatest
                    try {
                        draw(playback)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Logger.w(TAG, "Drawing the widgets failed: ${e.message}")
                    }
                }
        }
    }

    /** The launcher asked for a drawing: a widget was just placed, or the app was updated. */
    fun redraw() = redraws.update { it + 1 }

    /** Handles a tap on one of the buttons; false when [action] is not one of ours. */
    fun onButton(action: String?): Boolean {
        val event =
            when (action) {
                ACTION_PREVIOUS -> UIEvent.Previous
                ACTION_PLAY_PAUSE -> UIEvent.PlayPause
                ACTION_NEXT -> UIEvent.Next
                else -> return false
            }
        sharedViewModel.onUIEvent(event)
        // Shows the pause button at once, not when the song has loaded. A pause is left as it is.
        tracker.expectPlaying()
        return true
    }

    private suspend fun draw(playback: WidgetPlayback) {
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val small = ComponentName(appContext, TurntableWidgetReceiver::class.java)
        val wide = ComponentName(appContext, NowPlayingWidgetReceiver::class.java)
        val hasSmall = manager.getAppWidgetIds(small).isNotEmpty()
        val hasWide = manager.getAppWidgetIds(wide).isNotEmpty()
        if (!hasSmall && !hasWide) return

        loadCover(playback.song?.coverUrl)
        if (hasSmall) manager.updateAppWidget(small, coverViews(playback))
        if (hasWide) manager.updateAppWidget(wide, nowPlayingViews(playback))
    }

    private suspend fun loadCover(url: String?) {
        if (url == coverUrl && cover != null) return
        val loaded =
            url?.let {
                withTimeoutOrNull(COVER_WAIT_MS) {
                    // The player's own cache key, so the cover is usually on the device.
                    appContext.loadBitmap(url, url + "BIGGER", COVER_PX)?.squared()
                }
            }
        // Together, after loading: a skip cancels it half way, and must not leave the old cover
        // under the new song's address.
        cover = loaded
        coverUrl = url
    }

    // ---- The two widgets ----

    private fun coverViews(playback: WidgetPlayback): RemoteViews =
        views(R.layout.widget_cover).apply {
            setCover(playback.song)
            setNames(playback.song)
            setControls(playback, TurntableWidgetReceiver::class.java)
        }

    private suspend fun nowPlayingViews(playback: WidgetPlayback): RemoteViews =
        views(R.layout.widget_now_playing).apply {
            val song = playback.song
            setCover(song, corner = COVER_PX / 12f)
            setTint()
            setNames(song)
            setControls(playback, NowPlayingWidgetReceiver::class.java)
        }

    // ---- Pieces ----

    private fun views(layout: Int): RemoteViews =
        RemoteViews(appContext.packageName, layout).apply {
            setOnClickPendingIntent(
                android.R.id.background,
                PendingIntent.getActivity(
                    appContext,
                    0,
                    Intent(appContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        }

    private fun RemoteViews.setCover(
        song: WidgetSong?,
        corner: Float = 0f,
    ) {
        val bitmap = cover
        when {
            bitmap == null -> setImageViewResource(R.id.widget_cover, R.drawable.widget_preview_art)
            corner > 0f -> setImageViewBitmap(R.id.widget_cover, bitmap.rounded(corner))
            else -> setImageViewBitmap(R.id.widget_cover, bitmap)
        }
        setContentDescription(R.id.widget_cover, song?.title ?: appContext.getString(R.string.widget_empty_title))
    }

    private fun RemoteViews.setNames(song: WidgetSong?) {
        setTextViewText(R.id.widget_title, song?.title ?: appContext.getString(R.string.widget_empty_title))
        setTextViewText(R.id.widget_artist, song?.artist ?: appContext.getString(R.string.widget_empty_hint))
    }

    /** The cover's own colour behind it, picked as the other widgets pick theirs. */
    private suspend fun RemoteViews.setTint() {
        val bitmap = cover ?: return
        val color = Palette.from(bitmap.asImageBitmap()).generate().getColorFromPalette()
        setInt(R.id.widget_tint, "setColorFilter", color.toArgb())
    }

    private fun RemoteViews.setControls(
        playback: WidgetPlayback,
        receiver: Class<*>,
    ) {
        fun button(action: String) =
            PendingIntent.getBroadcast(
                appContext,
                0,
                Intent(appContext, receiver).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        // The 2x2 has no such button; the launcher skips an id it does not find.
        setOnClickPendingIntent(R.id.widget_previous, button(ACTION_PREVIOUS))
        setOnClickPendingIntent(R.id.widget_play_pause, button(ACTION_PLAY_PAUSE))
        setOnClickPendingIntent(R.id.widget_next, button(ACTION_NEXT))
        setImageViewResource(
            R.id.widget_play_pause,
            if (playback.isPlaying) R.drawable.rounded_pause_24 else R.drawable.rounded_play_arrow_24,
        )
        setContentDescription(
            R.id.widget_play_pause,
            appContext.getString(if (playback.isPlaying) R.string.widget_pause else R.string.widget_play),
        )
    }

    // ---- Bitmaps ----

    /** The middle square: a video's thumbnail is wide, and every shape here is square. */
    private fun Bitmap.squared(): Bitmap {
        val side = minOf(width, height)
        return if (width == height) this else Bitmap.createBitmap(this, (width - side) / 2, (height - side) / 2, side, side)
    }

    private fun Bitmap.rounded(corner: Float): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(this@rounded, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
        Canvas(out).drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), corner, corner, paint)
        return out
    }
}
