package com.maxrave.simpmusic.ui.component.namecard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.random.Random

/** What has been scratched off the card's silver. After Mochy Music's (GPL-3.0). */
@Stable
internal class ScratchState {
    /** The finger's trail, rubbed out of the silver as it is drawn. */
    val trail = Path()

    /** Read while drawing: [trail] is changed in place, which Compose cannot see. */
    var strokes by mutableIntStateOf(0)
        private set

    /** 0 to 1 as what is left of the silver fades away. */
    val gone = Animatable(0f)

    val flakes = ArrayDeque<Flake>()

    private val cleared = BooleanArray(COLUMNS * ROWS)
    private var clearedCount = 0
    private var last: Offset? = null

    /** How much of the silver is gone, 0 to 1, counted on a coarse grid. */
    val revealed: Float get() = clearedCount.toFloat() / cleared.size

    class Flake(
        val at: Offset,
        val velocity: Offset,
        val size: Float,
        val born: Float,
    )

    /** [point] and [area] are in the silver's own coordinates; [brush] is how wide a finger scratches. */
    fun scratchTo(
        point: Offset,
        area: Size,
        brush: Float,
        now: Float,
    ) {
        val from = last
        if (from == null) {
            trail.moveTo(point.x, point.y)
            trail.lineTo(point.x + 0.1f, point.y)
            clear(point, area, brush)
        } else {
            trail.lineTo(point.x, point.y)
            // The whole way there, or a fast stroke would only count where the pointer was sampled.
            val steps = ((point - from).getDistance() / (brush * 0.4f)).toInt().coerceIn(1, 40)
            for (step in 1..steps) clear(from + (point - from) * (step.toFloat() / steps), area, brush)
        }
        repeat(if (from == null) 3 else 1) {
            flakes +=
                Flake(
                    at = point,
                    velocity = Offset((Random.nextFloat() - 0.5f) * 10f * brush, -Random.nextFloat() * 6f * brush),
                    size = brush * (0.1f + Random.nextFloat() * 0.15f),
                    born = now,
                )
        }
        while (flakes.size > MAX_FLAKES) flakes.removeFirst()
        last = point
        strokes++
    }

    fun lift() {
        last = null
    }

    suspend fun dissolve() = gone.animateTo(1f, tween(DISSOLVE_MS, easing = FastOutSlowInEasing))

    private fun clear(
        point: Offset,
        area: Size,
        brush: Float,
    ) {
        val cellWidth = area.width / COLUMNS
        val cellHeight = area.height / ROWS
        for (row in 0 until ROWS) {
            for (column in 0 until COLUMNS) {
                val i = row * COLUMNS + column
                if (cleared[i]) continue
                if (hypot((column + 0.5f) * cellWidth - point.x, (row + 0.5f) * cellHeight - point.y) <= brush * 0.6f) {
                    cleared[i] = true
                    clearedCount++
                }
            }
        }
    }

    private companion object {
        const val COLUMNS = 28
        const val ROWS = 8
        const val MAX_FLAKES = 60
        const val DISSOLVE_MS = 480
    }
}

/**
 * The silver over the barcode, filling the back's body. [onScratched] is called once enough of it is
 * gone, or at once by a screen reader's own action ([actionLabel]), which has no finger to scratch with.
 */
@Composable
internal fun ScratchCoating(
    state: ScratchState,
    enabled: Boolean,
    actionLabel: String,
    onScratched: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer()
    val printStyle = TextStyle(color = Print, fontFamily = cardMono(), fontWeight = FontWeight.Bold, fontSize = 9.sp, letterSpacing = 2.sp)
    val print = remember(printStyle) { measurer.measure("$CARD_MARK · ", printStyle, softWrap = false, maxLines = 1) }
    val scratched by rememberUpdatedState(onScratched)
    // Seconds since the card was turned over, for the shine and the falling flakes.
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (state.gone.value < 1f) {
            withInfiniteAnimationFrameNanos { now ->
                if (last != 0L) time += (now - last) / 1_000_000_000f
                last = now
            }
        }
    }
    Spacer(
        Modifier
            .fillMaxSize()
            .semantics {
                if (enabled) {
                    onClick(actionLabel) {
                        scratched()
                        true
                    }
                }
            }.pointerInput(state, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val silver = silverArea(Size(size.width.toFloat(), size.height.toFloat()))
                    val brush = BRUSH.toPx()
                    state.scratchTo(down.position - silver.topLeft, silver.size, brush, time)
                    down.consume()
                    var previous = down.position
                    var sinceTick = 0f
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        state.scratchTo(change.position - silver.topLeft, silver.size, brush, time)
                        sinceTick += (change.position - previous).getDistance()
                        previous = change.position
                        if (sinceTick > TICK_EVERY.toPx()) {
                            sinceTick = 0f
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        }
                        if (state.revealed >= ENOUGH) {
                            scratched()
                            break
                        }
                    }
                    state.lift()
                }
            }.graphicsLayer {
                // Rubbing out needs a buffer of its own, or it would rub out the card underneath too.
                compositingStrategy = CompositingStrategy.Offscreen
                val gone = state.gone.value
                alpha = 1f - gone
                scaleX = 1f + gone * 0.06f
                scaleY = scaleX
            }.drawWithCache {
                val silver = silverArea(size)
                val area = silver.size
                val corner = CornerRadius(area.height * 0.1f)
                val metal =
                    Brush.linearGradient(
                        0f to Color(0xFFB9BBC1),
                        0.35f to Color(0xFFE6E7EB),
                        0.55f to Color(0xFFA6A8AF),
                        0.8f to Color(0xFFD5D7DC),
                        1f to Color(0xFF9A9CA3),
                        start = Offset.Zero,
                        end = Offset(area.width, area.height),
                    )
                val shineWidth = area.width * 0.35f
                val shine =
                    Brush.linearGradient(
                        0f to Color.Transparent,
                        0.5f to Color.White.copy(alpha = 0.5f),
                        1f to Color.Transparent,
                        start = Offset.Zero,
                        end = Offset(shineWidth, area.height * 0.4f),
                    )
                val finger = Stroke(BRUSH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    state.strokes // Redraws on every stroke.
                    translate(silver.left, silver.top) {
                        drawRoundRect(metal, size = area, cornerRadius = corner)
                        clipRect(0f, 0f, area.width, area.height) {
                            translate(left = ((time * 0.45f) % 1.6f - 0.4f) * area.width) {
                                drawRect(shine, size = Size(shineWidth, area.height))
                            }
                            repeat(PRINT_ROWS) { row ->
                                val y = area.height * (row + 0.5f) / PRINT_ROWS - print.size.height / 2f
                                var x = -(row * 37f) % print.size.width
                                while (x < area.width) {
                                    drawText(print, topLeft = Offset(x, y), alpha = 0.55f)
                                    x += print.size.width
                                }
                            }
                        }
                        drawPath(state.trail, Color.Black, style = finger, blendMode = BlendMode.Clear)
                        state.flakes.forEach { flake ->
                            val age = time - flake.born
                            if (age in 0f..FLAKE_SECONDS) {
                                val fall = Offset(0f, 0.5f * GRAVITY.toPx() * age * age)
                                drawRect(
                                    Color(0xFFC9CBD0),
                                    topLeft = flake.at + flake.velocity * age + fall,
                                    size = Size(flake.size, flake.size * 0.7f),
                                    alpha = 1f - age / FLAKE_SECONDS,
                                )
                            }
                        }
                    }
                }
            },
    )
}

private val Print = Color(0xFF8E9096)
private val BRUSH = 26.dp
private val TICK_EVERY = 22.dp

/** Per second, per second. */
private val GRAVITY = 500.dp
private const val FLAKE_SECONDS = 0.7f
private const val PRINT_ROWS = 3

/** The share of the silver that has to go before the rest gives up by itself. */
private const val ENOUGH = 0.45f
