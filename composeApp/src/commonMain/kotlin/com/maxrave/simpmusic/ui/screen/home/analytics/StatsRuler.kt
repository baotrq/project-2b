package com.maxrave.simpmusic.ui.screen.home.analytics

// The month ruler under Stats, after Mochy Music's StatsRuler (GPL-3.0,
// github.com/realidkroo/Mochy-Music): one tick a day with each month's name over its first day. The
// chosen one rests at the left with its name large; dragging lifts the highlight to the middle and
// slides the ruler under it, and letting go settles what is under it back at the left. A period with
// nothing to show is grey, and landing on one goes back to where it started.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.StatsPeriod
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val ItemWidth = 160.dp
private val RulerHeight = 88.dp
private val LabelBottom = 40.dp
private val TicksCentre = 66.dp
private val MajorTick = 34.dp
private val MinorTick = 22.dp
private val HighlightTick = 44.dp
private val EdgeFade = 40.dp

/** The other names are the same text drawn at this share of the size. */
private const val SMALL_LABEL_SCALE = 0.48f

internal val StatsEmphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * [items] oldest first, named by [labels]; only those in [available] can be landed on. [labelStart]
 * is the page's left inset, which the chosen name lines up with.
 */
@Composable
internal fun StatsRuler(
    items: List<StatsPeriod>,
    labels: List<String>,
    selected: StatsPeriod,
    available: Set<StatsPeriod>,
    onSelect: (StatsPeriod) -> Unit,
    labelStart: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val labelStyle = typo().titleLarge.copy(fontSize = scaledSp(30), fontWeight = FontWeight.Bold)
    val measured = remember(labels, measurer, labelStyle) { labels.map { measurer.measure(it, labelStyle) } }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val grey = muted.copy(alpha = 0.35f)
    val greyLit = muted.copy(alpha = 0.55f)

    // The first tick of the chosen period, at rest: far enough in that its large name fits over it.
    val restAnchor = labelStart + 44.dp
    val committed = items.indexOf(selected).coerceAtLeast(0)
    val currentCommitted by rememberUpdatedState(committed)
    val currentAvailable by rememberUpdatedState(available)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // The fractional period under the highlight, and how far the highlight has lifted to the middle.
    val position = remember(items) { Animatable(committed.toFloat()) }
    val lift = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var lastTick by remember(items) { mutableIntStateOf(committed) }

    LaunchedEffect(committed, items) {
        if (!dragging && position.targetValue != committed.toFloat()) {
            position.animateTo(committed.toFloat(), spring(dampingRatio = 0.85f, stiffness = 240f))
        }
    }

    val itemPx = with(density) { ItemWidth.toPx() }

    fun settle(velocity: Float) {
        dragging = false
        val projected = position.value - velocity / itemPx * 0.18f
        var target = projected.roundToInt().coerceIn(0, items.lastIndex)
        if (items[target] !in currentAvailable) target = currentCommitted
        scope.launch { lift.animateTo(0f, tween(460, easing = StatsEmphasized)) }
        scope.launch { position.animateTo(target.toFloat(), spring(dampingRatio = 0.82f, stiffness = 260f)) }
        if (target != currentCommitted) currentOnSelect(items[target])
    }

    val description = labels.getOrNull(committed).orEmpty()
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(RulerHeight)
                .semantics { contentDescription = description }
                .pointerInput(items) {
                    val tracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = {
                            tracker.resetTracking()
                            dragging = true
                            scope.launch { position.stop() }
                            scope.launch { lift.animateTo(1f, tween(340, easing = StatsEmphasized)) }
                        },
                        onDragEnd = { settle(tracker.calculateVelocity().x) },
                        onDragCancel = { settle(0f) },
                    ) { change, dx ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch {
                            position.snapTo((position.value - dx / itemPx).coerceIn(-0.45f, items.lastIndex + 0.45f))
                            val under = position.value.roundToInt().coerceIn(0, items.lastIndex)
                            if (under != lastTick) {
                                lastTick = under
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            }
                        }
                    }
                }.pointerInput(items) {
                    detectTapGestures { at ->
                        val anchor = restAnchor.toPx()
                        val index = (position.value + (at.x - anchor) / itemPx).roundToInt()
                        if (index !in items.indices || items[index] !in currentAvailable) return@detectTapGestures
                        lastTick = index
                        scope.launch { position.animateTo(index.toFloat(), spring(dampingRatio = 0.82f, stiffness = 260f)) }
                        if (index != currentCommitted) currentOnSelect(items[index])
                    }
                },
    ) {
        val at = position.value
        val anchor = lerpFloat(restAnchor.toPx(), size.width / 2f, lift.value)
        val fade = EdgeFade.toPx()
        val centre = TicksCentre.toPx()
        val labelBottom = LabelBottom.toPx()
        fun edge(x: Float) = smooth(x / fade) * smooth((size.width - x) / fade)

        items.forEachIndexed { i, period ->
            val x0 = anchor + (i - at) * itemPx
            if (x0 > size.width + itemPx || x0 + itemPx < -itemPx) return@forEachIndexed
            val open = period in available

            // A tick a day (a month, for years); the first one taller, the period's own mark.
            val ticks = if (period.kind == StatsPeriod.Kind.MONTH) period.end.day else 12
            val step = itemPx / ticks
            for (k in 0 until ticks) {
                val x = x0 + k * step
                if (x < -2f || x > size.width + 2f) continue
                val major = k == 0
                val height = (if (major) MajorTick else MinorTick).toPx()
                val alpha = (if (open) (if (major) 0.9f else 0.58f) else (if (major) 0.3f else 0.18f)) * edge(x)
                if (alpha <= 0.01f) continue
                drawLine(
                    ink.copy(alpha = alpha),
                    Offset(x, centre - height / 2f),
                    Offset(x, centre + height / 2f),
                    strokeWidth = (if (major) 2.dp else 1.3.dp).toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Its name over its first tick; the chosen one grows and, at rest, lines up with the page.
            val near = (1f - abs(i - at)).coerceIn(0f, 1f)
            val layout = measured[i]
            val scale = lerpFloat(SMALL_LABEL_SCALE, 1f, near)
            val width = layout.size.width * scale
            val height = layout.size.height * scale
            val aligned = x0 - (restAnchor.toPx() - labelStart.toPx())
            val left = max(lerpFloat(x0 - width / 2f, aligned, near * (1f - lift.value)), 6.dp.toPx())
            val color = if (open) lerp(muted, ink, near) else lerp(grey, greyLit, near)
            val alpha = max(edge(x0), near)
            if (alpha > 0.01f) {
                translate(left, labelBottom - height) {
                    scale(scale, scale, pivot = Offset.Zero) {
                        drawText(layout, color = color, alpha = alpha)
                    }
                }
            }
        }

        // The highlight itself: grey when there is nothing under it.
        val under = at.roundToInt().coerceIn(0, items.lastIndex)
        val tall = HighlightTick.toPx()
        drawLine(
            if (items[under] in available) ink else greyLit,
            Offset(anchor, centre - tall / 2f),
            Offset(anchor, centre + tall / 2f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun lerpFloat(
    from: Float,
    to: Float,
    fraction: Float,
): Float = from + (to - from) * fraction

private fun smooth(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
