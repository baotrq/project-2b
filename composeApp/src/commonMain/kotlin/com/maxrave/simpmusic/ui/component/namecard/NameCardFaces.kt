package com.maxrave.simpmusic.ui.component.namecard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.ui.screen.home.AccountAvatar
import com.maxrave.simpmusic.ui.screen.home.analytics.formatChartDay
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.NameCardHolder
import com.maxrave.simpmusic.viewModel.WrappedPeriod
import kotlinx.coroutines.flow.first
import kotlinx.datetime.number
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.guest
import simpmusic.composeapp.generated.resources.name_card_invalid
import simpmusic.composeapp.generated.resources.name_card_since
import simpmusic.composeapp.generated.resources.space_mono_regular
import kotlin.math.abs
import kotlin.math.min

/*
 * The name card's two faces, after Mochy Music's id card (GPL-3.0, github.com/realidkroo/Mochy-Music).
 *
 * It is a printed object, so it looks the same in both themes: near-black card, light print. Every
 * size on it is a share of its own width ([CARD_UNITS] across), so it reads the same at any size.
 */

/** Width to height. */
internal const val CARD_ASPECT = 1.89f

/** The card is drawn on a grid this many units wide, [STRIP_UNITS] of them the side strip. */
private const val CARD_UNITS = 332f
private const val STRIP_UNITS = 42f

internal val CardShape = RoundedCornerShape(24.dp)
private val CardSurface = Color(0xFF1C1C1C)
private val StripSurface = Color(0xFF292929)
private val CardInk = Color(0xFFEDEDED)
private val CardMutedInk = Color(0xFF9A9A9A)
private val ScanGreen = Color(0xFF4ADE80)
private val ScanRed = Color(0xFFFF5449)

/** The name that runs along the side strip and is printed on the silver. */
internal const val CARD_MARK = "NHẠC NHẼO"

// Space Mono, because it has every Vietnamese letter and Poppins does not.
@Composable
internal fun cardMono(): FontFamily = FontFamily(Font(Res.font.space_mono_regular))

@Composable
private fun CardBody(
    modifier: Modifier,
    markColor: Color,
    running: () -> Boolean,
    content: @Composable (unit: Dp) -> Unit,
) = LeftToRight {
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(CARD_ASPECT).clip(CardShape).background(CardSurface)) {
        val unit = maxWidth / CARD_UNITS
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) { content(unit) }
            MarkStrip(markColor, unit.text(16f), running, Modifier.width(unit * STRIP_UNITS).fillMaxHeight())
        }
    }
}

/** [units] of the card as a text size that ignores the system's font scale, since print does not grow with it. */
@Composable
private fun Dp.text(units: Float): TextUnit = with(LocalDensity.current) { (this@text * units).toSp() }

@Composable
internal fun NameCardFront(
    holder: NameCardHolder,
    running: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val mono = cardMono()
    CardBody(modifier, CardInk, running) { unit ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = unit * 20f, top = unit * 16f, end = unit * 10f, bottom = unit * 14f),
        ) {
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccountAvatar(
                    signedIn = holder.name != null,
                    thumbnailUrl = holder.thumbnailUrl,
                    size = unit * 84f,
                    contentDescription = null,
                )
                Spacer(Modifier.width(unit * 16f))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = holder.name ?: stringResource(Res.string.guest),
                        style = typo().titleLarge.copy(fontSize = unit.text(24f), lineHeight = unit.text(29f)),
                        color = CardInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    holder.listeningSince?.let { day ->
                        Spacer(Modifier.height(unit * 2f))
                        Text(
                            text = stringResource(Res.string.name_card_since, formatChartDay(day)),
                            style = typo().bodySmall.copy(fontSize = unit.text(11f), lineHeight = unit.text(15f)),
                            color = CardMutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "USR #${holder.number}",
                style = TextStyle(color = CardMutedInk, fontFamily = mono, fontSize = unit.text(10f)),
                maxLines = 1,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

/**
 * The back: a barcode, and whatever [coating] lies over it.
 *
 * [scan] runs 0 to 1 when there is no recap to open: a laser reads the code twice, then the card is
 * stamped invalid.
 */
@Composable
internal fun NameCardBack(
    holder: NameCardHolder,
    period: WrappedPeriod,
    scan: () -> Float,
    running: () -> Boolean,
    modifier: Modifier = Modifier,
    coating: @Composable () -> Unit,
) {
    val mono = cardMono()
    val payload = barcodePayload(period)
    val bars = remember(payload) { Code128.encode(payload) }
    val caption = payload.toList().joinToString(" ") + "  " + holder.number.takeLast(8).chunked(4).joinToString(" ")
    val stamp = stringResource(Res.string.name_card_invalid)
    val measurer = rememberTextMeasurer()
    CardBody(modifier, CardMutedInk, running) { unit ->
        val captionStyle = TextStyle(color = CardInk, fontFamily = mono, fontSize = unit.text(8.6f))
        val stampStyle = TextStyle(color = ScanRed, fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = unit.text(22f))
        val captionLayout = remember(caption, captionStyle) { measurer.measure(caption, captionStyle, softWrap = false, maxLines = 1) }
        val stampLayout = remember(stamp, stampStyle) { measurer.measure(stamp, stampStyle, softWrap = false, maxLines = 1) }
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / (CARD_UNITS - STRIP_UNITS)
            val area = Rect(30f * u, 46f * u, size.width - 30f * u, 118f * u)
            drawBars(bars, area, CardInk)
            drawText(captionLayout, topLeft = Offset((size.width - captionLayout.size.width) / 2f, area.bottom + 6f * u))
            val s = scan()
            if (s > 0f) drawScanner(bars, area, s, u)
            val stamped = ((s - STAMP_AT) / (1f - STAMP_AT)).coerceIn(0f, 1f)
            if (stamped > 0f) {
                val text = Size(stampLayout.size.width.toFloat(), stampLayout.size.height.toFloat())
                val textAt = Offset(area.center.x - text.width / 2f, area.center.y - text.height / 2f)
                val boxAt = textAt - Offset(10f * u, 4f * u)
                val box = Size(text.width + 20f * u, text.height + 8f * u)
                withTransform({
                    rotate(-8f, area.center)
                    scale(lerp(1.6f, 1f, stamped), lerp(1.6f, 1f, stamped), area.center)
                }) {
                    val corner = CornerRadius(8f * u)
                    drawRoundRect(CardSurface, boxAt, box, corner, alpha = 0.92f * stamped)
                    drawRoundRect(ScanRed, boxAt, box, corner, style = Stroke(2f * u), alpha = stamped)
                    drawText(stampLayout, topLeft = textAt, alpha = stamped)
                }
            }
        }
        coating()
    }
}

/** Readable by any barcode scanner: `NHACNHEO-2026-11` for a month, `NHACNHEO-2026` for a year. */
private fun barcodePayload(period: WrappedPeriod): String =
    listOfNotNull("NHACNHEO", period.year, period.month?.number?.toString()?.padStart(2, '0')).joinToString("-")

/** Where the silver lies on the back's body (the card without its strip): over the bars and the line under them. */
internal fun silverArea(size: Size): Rect {
    val u = size.width / (CARD_UNITS - STRIP_UNITS)
    return Rect(18f * u, 36f * u, size.width - 18f * u, min(size.height - 14f * u, 142f * u))
}

/** The side strip: [CARD_MARK] reading upwards and gliding, on a wavy-edged band. Drawn, never recomposed. */
@Composable
private fun MarkStrip(
    color: Color,
    fontSize: TextUnit,
    running: () -> Boolean,
    modifier: Modifier,
) {
    val style = TextStyle(color = color, fontFamily = cardMono(), fontWeight = FontWeight.Bold, fontSize = fontSize)
    val measurer = rememberTextMeasurer()
    val text = remember(style) { measurer.measure("$CARD_MARK   ", style, softWrap = false, maxLines = 1) }
    var progress by remember { mutableFloatStateOf(0f) }
    val isRunning by rememberUpdatedState(running)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            if (!isRunning()) {
                snapshotFlow { isRunning() }.first { it }
                last = 0L
            }
            withInfiniteAnimationFrameNanos { now ->
                if (last != 0L) progress = (progress + (now - last) / STRIP_PERIOD_NANOS) % 1f
                last = now
            }
        }
    }
    Canvas(
        modifier.clipToBounds().drawWithCache {
            val wave = wavyEdge(size)
            onDrawBehind { drawPath(wave, StripSurface) }
        },
    ) {
        val step = text.size.width.toFloat().coerceAtLeast(1f)
        val inset = size.width * 0.14f
        val top = inset + (size.width - inset - text.size.height) / 2f
        rotate(-90f, pivot = Offset.Zero) {
            var x = -size.height - step + progress * step
            while (x < 0f) {
                drawText(text, topLeft = Offset(x, top))
                x += step
            }
        }
    }
}

/** The strip's shape: straight on the right, six soft scallops down its left edge. */
private fun wavyEdge(size: Size): Path =
    Path().apply {
        val depth = size.width * 0.16f
        val wave = size.height / WAVES
        val ease = wave * 0.18f
        moveTo(depth, 0f)
        repeat(WAVES) { i ->
            val top = i * wave
            val middle = top + wave / 2f
            val bottom = top + wave
            cubicTo(depth, top + ease, 0f, middle - ease, 0f, middle)
            cubicTo(0f, middle + ease, depth, bottom - ease, depth, bottom)
        }
        lineTo(size.width, size.height)
        lineTo(size.width, 0f)
        close()
    }

private fun DrawScope.drawBars(
    bars: BooleanArray,
    area: Rect,
    color: Color,
) {
    val width = area.width / bars.size
    var from = 0
    while (from < bars.size) {
        if (!bars[from]) {
            from++
            continue
        }
        var to = from
        while (to < bars.size && bars[to]) to++
        drawRect(color, Offset(area.left + from * width, area.top), Size((to - from) * width, area.height))
        from = to
    }
}

/** Corner brackets close in, a green laser goes down and back up lighting the bars it has passed, then the code turns red. */
private fun DrawScope.drawScanner(
    bars: BooleanArray,
    area: Rect,
    s: Float,
    u: Float,
) {
    val tint = if (s > LASER_END) ScanRed else ScanGreen
    val frame = Rect(area.left - 10f * u, area.top - 10f * u, area.right + 10f * u, area.bottom + 22f * u)
    val arrived = (s / LASER_START).coerceIn(0f, 1f)
    val corners = frame.inflate((1f - arrived) * 14f * u)
    val arm = 16f * u
    listOf(
        corners.topLeft to Offset(arm, arm),
        corners.topRight to Offset(-arm, arm),
        corners.bottomLeft to Offset(arm, -arm),
        corners.bottomRight to Offset(-arm, -arm),
    ).forEach { (corner, inward) ->
        drawLine(tint, corner, Offset(corner.x + inward.x, corner.y), 3f * u, StrokeCap.Round, alpha = arrived)
        drawLine(tint, corner, Offset(corner.x, corner.y + inward.y), 3f * u, StrokeCap.Round, alpha = arrived)
    }
    if (s in LASER_START..LASER_END) {
        val t = (s - LASER_START) / (LASER_END - LASER_START)
        val goingDown = t < 0.5f
        // 0 at the top, 1 at the bottom, back to 0.
        val y = lerp(frame.top, frame.bottom, 1f - abs(t * 2f - 1f))
        val litTo = if (goingDown) y.coerceIn(area.top, area.bottom) else area.bottom
        clipRect(area.left, area.top, area.right, litTo) { drawBars(bars, area, tint) }
        val trail = 26f * u * if (goingDown) -1f else 1f
        drawRect(
            Brush.verticalGradient(listOf(tint.copy(alpha = 0f), tint.copy(alpha = 0.35f)), startY = y + trail, endY = y),
            Offset(frame.left, min(y, y + trail)),
            Size(frame.width, abs(trail)),
        )
        drawLine(tint, Offset(frame.left - 6f * u, y), Offset(frame.right + 6f * u, y), 2.5f * u, StrokeCap.Round)
    } else if (s > LASER_END) {
        drawBars(bars, area, tint)
    }
}

/** Code 128, code set B: printable ASCII as a run of modules, true for a bar. */
internal object Code128 {
    fun encode(text: String): BooleanArray {
        val values = text.filter { it.code in 32..126 }.map { it.code - 32 }
        val checksum = values.foldIndexed(START_B) { i, sum, value -> sum + (i + 1) * value } % 103
        val symbols = (listOf(START_B) + values + checksum).map { WIDTHS[it] } + STOP
        // Each digit is how many modules wide the next stripe is, starting with a bar.
        return symbols
            .flatMap { widths -> widths.flatMapIndexed { i, width -> List(width.digitToInt()) { i % 2 == 0 } } }
            .toBooleanArray()
    }

    private const val START_B = 104
    private const val STOP = "2331112"

    /** The standard's table, one symbol per value 0..105, as the widths of its three bars and three spaces. */
    private val WIDTHS =
        (
            "212222 222122 222221 121223 121322 131222 122213 122312 132212 221213 221312 231212 112232 122132 122231 " +
                "113222 123122 123221 223211 221132 221231 213212 223112 312131 311222 321122 321221 312212 322112 322211 " +
                "212123 212321 232121 111323 131123 131321 112313 132113 132311 211313 231113 231311 112133 112331 132131 " +
                "113123 113321 133121 313121 211331 231131 213113 213311 213131 311123 311321 331121 312113 312311 332111 " +
                "314111 221411 431111 111224 111422 121124 121421 141122 141221 112214 112412 122114 122411 142112 142211 " +
                "241211 221114 413111 241112 134111 111242 121142 121241 114212 124112 124211 411212 421112 421211 212141 " +
                "214121 412121 111143 111341 131141 114113 114311 411113 411311 113141 114131 311141 411131 211412 211214 " +
                "211232"
        ).split(" ")
}

private const val WAVES = 6
private const val STRIP_PERIOD_NANOS = 5_200_000_000f

/** Where in the scan the laser starts and stops, and the stamp lands. */
private const val LASER_START = 0.15f
private const val LASER_END = 0.76f
private const val STAMP_AT = 0.86f
