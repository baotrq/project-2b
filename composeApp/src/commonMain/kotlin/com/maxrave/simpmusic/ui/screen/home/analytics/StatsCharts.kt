package com.maxrave.simpmusic.ui.screen.home.analytics

// The Stats page's charts, after Mochy Music's StatsCharts (GPL-3.0,
// github.com/realidkroo/Mochy-Music): one series each, so the card's title names it instead of a
// legend; thin marks on a quiet grid, one green accent for the peak, press and drag to read a point.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.typo
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Mochy's green, the one accent on the page: the peak day, bar, hour and first place. */
internal val StatsAccent = Color(0xFF88FF76)

/** Genre slices in order, then [GenreOther] for the rest. */
internal val GenreColors =
    listOf(Color(0xFF3987E5), Color(0xFFD95926), Color(0xFF199E70), Color(0xFFC98500), Color(0xFFD55181))
internal val GenreOther = Color(0xFF5A5A5A)

private class ChartInk(
    val axis: TextStyle,
    val tip: TextStyle,
    val grid: Color,
    val rest: Color,
    val muted: Color,
    val tipBackground: Color,
    val dotRing: Color,
)

@Composable
private fun chartInk(): ChartInk {
    val scheme = MaterialTheme.colorScheme
    return ChartInk(
        axis = typo().bodySmall.copy(color = scheme.onSurfaceVariant),
        tip = typo().bodySmall.copy(color = scheme.onSurface, fontWeight = FontWeight.SemiBold),
        grid = scheme.onSurface.copy(alpha = 0.1f),
        rest = scheme.onSurface.copy(alpha = 0.18f),
        muted = scheme.onSurfaceVariant,
        tipBackground = scheme.surfaceContainerHighest,
        dotRing = scheme.surfaceContainer,
    )
}

/** Grows in once, the first time the chart is shown. */
@Composable
private fun rememberGrowIn(key: Any?): Animatable<Float, *> {
    val grow = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { grow.animateTo(1f, tween(900, easing = StatsEmphasized)) }
    return grow
}

/**
 * [values] as a line with a soft area under it. [shown] are the same values written out, [names]
 * what each point is called in the tooltip, and [labels] the ticks under the axis, by index.
 */
@Composable
internal fun ListeningLine(
    values: List<Long>,
    shown: List<String>,
    names: List<String>,
    labels: Map<Int, String>,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val grow = rememberGrowIn(values)
    val ink = chartInk()
    var touched by remember(values) { mutableIntStateOf(-1) }
    val peak = values.indices.maxByOrNull { values[it] } ?: -1
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(150.dp)
                .scrub(values.size) { touched = it },
    ) {
        if (values.isEmpty()) return@Canvas
        val top = 26.dp.toPx()
        val bottom = size.height - 20.dp.toPx()
        val highest = max(values.max(), 60L).toFloat()
        val step = if (values.size > 1) size.width / (values.size - 1) else size.width

        fun point(i: Int) = Offset(i * step, bottom - (values[i] / highest) * (bottom - top))

        drawLine(ink.grid, Offset(0f, bottom), Offset(size.width, bottom), strokeWidth = 1.dp.toPx())
        drawLine(
            ink.grid,
            Offset(0f, (top + bottom) / 2f),
            Offset(size.width, (top + bottom) / 2f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
        )

        val line = Path()
        val area = Path()
        values.indices.forEach { i ->
            val p = point(i)
            if (i == 0) {
                line.moveTo(p.x, p.y)
                area.moveTo(p.x, bottom)
                area.lineTo(p.x, p.y)
            } else {
                // A gentle curve through the points that never overshoots them.
                val before = point(i - 1)
                val middle = (before.x + p.x) / 2f
                line.cubicTo(middle, before.y, middle, p.y, p.x, p.y)
                area.cubicTo(middle, before.y, middle, p.y, p.x, p.y)
            }
        }
        area.lineTo((values.size - 1) * step, bottom)
        area.close()

        clipRect(right = size.width * grow.value) {
            drawPath(area, Brush.verticalGradient(listOf(StatsAccent.copy(alpha = 0.22f), StatsAccent.copy(alpha = 0f)), top, bottom))
            drawPath(line, StatsAccent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        labels.forEach { (i, label) -> drawAxisText(measurer, label, ink.axis, Offset(i * step, bottom + 4.dp.toPx())) }

        val at = if (touched in values.indices) touched else peak
        if (at in values.indices && grow.value > 0.98f) {
            val p = point(at)
            if (touched >= 0) drawLine(ink.muted, Offset(p.x, top), Offset(p.x, bottom), strokeWidth = 1.dp.toPx())
            drawCircle(ink.dotRing, radius = 6.dp.toPx(), center = p)
            drawCircle(StatsAccent, radius = 4.dp.toPx(), center = p)
            drawTooltip(measurer, "${names[at]} · ${shown[at]}", ink, p)
        }
    }
}

/** Seven bars, Monday first; the busiest day in the accent, the rest neutral. */
@Composable
internal fun WeekdayBars(
    values: List<Long>,
    shown: List<String>,
    labels: List<String>,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val grow = rememberGrowIn(values)
    val ink = chartInk()
    var touched by remember(values) { mutableIntStateOf(-1) }
    val peak = values.indices.maxByOrNull { values[it] } ?: -1
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(150.dp)
                .scrub(values.size, discrete = true) { touched = it },
    ) {
        if (values.isEmpty()) return@Canvas
        val top = 28.dp.toPx()
        val bottom = size.height - 20.dp.toPx()
        val highest = max(values.max(), 60L).toFloat()
        val slot = size.width / values.size
        val width = min(slot * 0.46f, 22.dp.toPx())
        val corner = CornerRadius(4.dp.toPx())
        drawLine(ink.grid, Offset(0f, bottom), Offset(size.width, bottom), strokeWidth = 1.dp.toPx())
        values.forEachIndexed { i, value ->
            val height = (value / highest) * (bottom - top) * grow.value
            val x = slot * i + (slot - width) / 2f
            val color = if (i == peak) StatsAccent else ink.rest
            if (height > 0.5f) {
                // Rounded only at the data end; the base sits square on the baseline.
                drawRoundRect(color, Offset(x, bottom - height), Size(width, height), corner)
                val base = min(height, corner.y)
                drawRect(color, Offset(x, bottom - base), Size(width, base))
            }
            drawAxisText(measurer, labels.getOrElse(i) { "" }, ink.axis, Offset(slot * i + slot / 2f, bottom + 4.dp.toPx()))
        }
        val at = if (touched in values.indices) touched else peak
        if (at in values.indices && grow.value > 0.98f) {
            val height = (values[at] / highest) * (bottom - top)
            drawTooltip(measurer, shown[at], ink, Offset(slot * at + slot / 2f, bottom - height))
        }
    }
}

/** A ring of [slices] (share 0..1 and colour), with 2dp gaps between them. */
@Composable
internal fun GenreDonut(
    slices: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
) {
    val grow = rememberGrowIn(slices)
    Canvas(modifier = modifier.size(96.dp)) {
        val stroke = 13.dp.toPx()
        val gap = 2.dp.toPx()
        val radius = size.minDimension / 2f - stroke / 2f
        val gapDegrees = (gap / radius) * (180f / kotlin.math.PI.toFloat())
        var start = -90f
        slices.forEach { (share, color) ->
            val sweep = share * 360f * grow.value
            if (sweep > gapDegrees) {
                drawArc(
                    color = color,
                    startAngle = start + gapDegrees / 2f,
                    sweepAngle = sweep - gapDegrees,
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
            }
            start += sweep
        }
    }
}

internal class RankRow(
    val title: String,
    val detail: String,
    val value: Long,
    val image: String? = null,
    val swatch: Color? = null,
    val onClick: (() -> Unit)? = null,
    val onLongClick: (() -> Unit)? = null,
)

/** Ranked rows: number, picture or swatch, name, detail, and a bar against the first. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RankList(
    rows: List<RankRow>,
    circle: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val best = rows.maxOfOrNull { it.value }?.coerceAtLeast(1L) ?: 1L
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEachIndexed { i, row ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(ArtworkShape)
                        .then(
                            if (row.onClick != null) {
                                Modifier.combinedClickable(onClick = row.onClick, onLongClick = row.onLongClick)
                            } else {
                                Modifier
                            },
                        ).padding(vertical = 4.dp),
            ) {
                Text(
                    "${i + 1}".padStart(2, '0'),
                    style = typo().bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.width(28.dp),
                )
                if (row.swatch != null) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(row.swatch))
                    Spacer(Modifier.width(12.dp))
                } else {
                    AsyncImage(
                        model = row.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .size(40.dp)
                                .clip(if (circle) CircleShape else ArtworkShape)
                                .background(scheme.surfaceContainerHighest),
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        row.title,
                        style = typo().labelMedium,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(row.detail, style = typo().bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(scheme.onSurface.copy(alpha = 0.1f)),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth((row.value.toFloat() / best).coerceIn(0.02f, 1f))
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(if (i == 0) StatsAccent else scheme.onSurfaceVariant.copy(alpha = 0.55f)),
                        )
                    }
                }
            }
        }
    }
}

/** Text centred on [at], kept inside the canvas. */
private fun DrawScope.drawAxisText(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    at: Offset,
) {
    val layout = measurer.measure(text, style, softWrap = false, maxLines = 1)
    val furthest = (size.width - layout.size.width).coerceAtLeast(0f)
    drawText(layout, topLeft = Offset((at.x - layout.size.width / 2f).coerceIn(0f, furthest), at.y))
}

private fun DrawScope.drawTooltip(
    measurer: TextMeasurer,
    text: String,
    ink: ChartInk,
    anchor: Offset,
) {
    val layout = measurer.measure(text, ink.tip, softWrap = false, maxLines = 1)
    val horizontal = 8.dp.toPx()
    val vertical = 4.dp.toPx()
    val width = layout.size.width + horizontal * 2
    val height = layout.size.height + vertical * 2
    val x = (anchor.x - width / 2f).coerceIn(0f, (size.width - width).coerceAtLeast(0f))
    val y = (anchor.y - height - 8.dp.toPx()).coerceAtLeast(0f)
    drawRoundRect(ink.tipBackground, Offset(x, y), Size(width, height), CornerRadius(height / 2f))
    drawText(layout, topLeft = Offset(x + horizontal, y + vertical))
}

/** Press and drag to pick the nearest point or bar; lifting lets go of it. Nothing is consumed, so the page still scrolls. */
private fun Modifier.scrub(
    count: Int,
    discrete: Boolean = false,
    onIndex: (Int) -> Unit,
): Modifier =
    pointerInput(count) {
        if (count == 0) return@pointerInput

        fun indexAt(x: Float): Int =
            if (discrete) {
                (x / (size.width.toFloat() / count)).toInt().coerceIn(0, count - 1)
            } else {
                (x / (size.width.toFloat() / max(1, count - 1))).roundToInt().coerceIn(0, count - 1)
            }

        awaitEachGesture {
            val down = awaitFirstDown()
            onIndex(indexAt(down.position.x))
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                onIndex(indexAt(change.position.x))
            }
            onIndex(-1)
        }
    }
