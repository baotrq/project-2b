package com.maxrave.simpmusic.ui.component.namecard

import simpmusic.composeapp.generated.resources.name_card_hint_click
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.Platform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.maxrave.domain.extension.now
import com.maxrave.simpmusic.expect.ui.PlatformBackHandler
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.WrappedDestination
import com.maxrave.simpmusic.ui.screen.home.wrapped.formatCount
import com.maxrave.simpmusic.ui.screen.home.wrapped.title
import com.maxrave.simpmusic.ui.theme.ForceDarkContent
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.NameCardHolder
import com.maxrave.simpmusic.viewModel.NameCardRecap
import com.maxrave.simpmusic.viewModel.NameCardViewModel
import com.maxrave.simpmusic.viewModel.WrappedPeriod
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.name_card_close
import simpmusic.composeapp.generated.resources.name_card_hint
import simpmusic.composeapp.generated.resources.name_card_no_tracking
import simpmusic.composeapp.generated.resources.name_card_not_enough
import simpmusic.composeapp.generated.resources.name_card_open
import simpmusic.composeapp.generated.resources.name_card_scratch
import simpmusic.composeapp.generated.resources.name_card_scratch_skip

/**
 * The name card at the top of Settings, after Mochy Music's (GPL-3.0, github.com/realidkroo/Mochy-Music).
 * Pulled down or tapped, it comes to the middle of the screen, turns over, and shows a silver strip
 * to scratch: last month's recap is under it, or the year's Wrapped in December and January.
 *
 * Two pieces share this object: [NameCardEntry], the card as it lies in the list, and [NameCardHost],
 * which draws it over the whole app from the moment it is lifted, bars included.
 */
@Stable
object NameCard {
    internal enum class Stage { RESTING, PULLED, OPEN, CLOSING, LEAVING }

    internal var stage by mutableStateOf(Stage.RESTING)
        private set

    val isOpen: Boolean get() = stage != Stage.RESTING

    /** Set to have the card open by itself once Settings is on screen. */
    var openRequested by mutableStateOf(false)

    /** Where the card lies in the list, in the root's coordinates. */
    internal var anchor by mutableStateOf(Rect.Zero)
    internal var holder by mutableStateOf(NameCardHolder())

    /** How far the finger has it, 0 (in the list) to 1 (in the middle of the screen). */
    internal var pull by mutableFloatStateOf(0f)
        private set

    /** The speed it was let go at, in [pull] per second. */
    internal var velocity = 0f
        private set

    private var pulledPx = 0f

    internal fun open(velocity: Float = 0f) {
        this.velocity = velocity
        stage = Stage.OPEN
    }

    internal fun close() {
        if (stage == Stage.OPEN) stage = Stage.CLOSING
    }

    /** The recap has been opened: the card fades away over it. */
    internal fun leave() {
        stage = Stage.LEAVING
    }

    internal fun rest() {
        stage = Stage.RESTING
        pull = 0f
        pulledPx = 0f
        velocity = 0f
    }

    /** Returns how much of [delta] the card took. */
    internal fun pullBy(
        delta: Float,
        range: Float,
    ): Float {
        val before = pulledPx
        pulledPx = (pulledPx + delta).coerceAtLeast(0f)
        pull = (pulledPx / range).coerceAtMost(MAX_PULL)
        stage = if (pulledPx > 0f) Stage.PULLED else Stage.RESTING
        return pulledPx - before
    }

    internal fun release(
        speed: Float,
        range: Float,
    ) {
        // Where it was heading counts as well as where it was let go.
        if (pull + speed / range * 0.3f > OPENS_PAST) open(speed / range) else stage = Stage.CLOSING
    }

    private const val MAX_PULL = 0.8f
    private const val OPENS_PAST = 0.12f
}

/** Whether a finger is on the card in the list: only then does pulling the list down lift the card. */
private var fingerOnCard = false

/** Goes on the list the card lies in, outside its scroll. */
@Composable
internal fun rememberNameCardPull(): NestedScrollConnection {
    // How far the finger would have to go to bring the card all the way up; it comes along at about half its speed.
    val range = LocalWindowInfo.current.containerSize.height.coerceAtLeast(1) * 0.75f
    return remember(range) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (NameCard.stage != NameCard.Stage.PULLED || available.y >= 0f) return Offset.Zero
                return Offset(0f, NameCard.pullBy(available.y, range))
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val pullable = NameCard.stage == NameCard.Stage.RESTING || NameCard.stage == NameCard.Stage.PULLED
                if (!pullable || !fingerOnCard || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                return Offset(0f, NameCard.pullBy(available.y, range))
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (NameCard.stage != NameCard.Stage.PULLED) return Velocity.Zero
                NameCard.release(available.y, range)
                return available
            }
        }
    }
}

/** The card as it lies in the Settings list. */
@Composable
internal fun NameCardEntry(viewModel: NameCardViewModel = koinViewModel()) {
    val holder by viewModel.holder.collectAsStateWithLifecycle()
    var onScreen by remember { mutableStateOf(true) }
    LaunchedEffect(holder) { NameCard.holder = holder }
    LaunchedEffect(NameCard.openRequested) {
        if (NameCard.openRequested) {
            // Settings is still sliding in, and the card with it.
            delay(SETTLE_MS)
            NameCard.open()
            NameCard.openRequested = false
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            NameCard.openRequested = false
            fingerOnCard = false
            // The list went away under the finger, so nothing is left to let the card go.
            if (NameCard.stage == NameCard.Stage.PULLED) NameCard.rest()
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NameCardFront(
            holder = holder,
            running = { onScreen && !NameCard.isOpen },
            modifier =
                Modifier
                    .widthIn(max = MAX_RESTING_WIDTH)
                    .onGloballyPositioned {
                        NameCard.anchor = Rect(it.positionInRoot(), it.size.toSize())
                        onScreen = !it.boundsInRoot().isEmpty
                    }.graphicsLayer { alpha = if (NameCard.isOpen) 0f else 1f }
                    .clip(CardShape)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            fingerOnCard = true
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                            } while (event.changes.any { it.pressed })
                            fingerOnCard = false
                        }
                    }.clickable(onClickLabel = stringResource(Res.string.name_card_open), role = Role.Button) { NameCard.open() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text =
                stringResource(
                    if (getPlatform() == Platform.Desktop) Res.string.name_card_hint_click else Res.string.name_card_hint,
                ),
            style = typo().bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Draws the lifted card over the whole app. Goes above everything but the player. */
@Composable
fun NameCardHost(navController: NavController) {
    if (!NameCard.isOpen) return
    ForceDarkContent { LiftedCard(navController) }
}

@Composable
private fun LiftedCard(
    navController: NavController,
    viewModel: NameCardViewModel = koinViewModel(),
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val stage = NameCard.stage
    // 0 where the card lies in the list, 1 in the middle of the screen.
    val lift = remember { Animatable(0f) }
    // 0 the front, 1 the back.
    val turn = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val scan = remember { Animatable(0f) }
    val scratch = remember { ScratchState() }
    var scratched by remember { mutableStateOf(false) }
    var recap by remember { mutableStateOf<NameCardRecap?>(null) }
    // Said once the scanner has read the card and found nothing.
    var refused by remember { mutableStateOf<NameCardRecap?>(null) }
    LaunchedEffect(Unit) { recap = viewModel.recap() }

    LaunchedEffect(stage) {
        when (stage) {
            NameCard.Stage.PULLED -> snapshotFlow { NameCard.pull }.collect { lift.snapTo(it) }

            NameCard.Stage.OPEN -> {
                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                launch { lift.animateTo(1f, moving(), NameCard.velocity) }
                delay(TURN_DELAY_MS)
                turn.animateTo(1f, moving())
            }

            NameCard.Stage.CLOSING -> {
                joinAll(launch { lift.animateTo(0f, moving()) }, launch { turn.animateTo(0f, moving()) })
                NameCard.rest()
            }

            NameCard.Stage.LEAVING -> {
                fade.animateTo(0f, tween(LEAVE_MS))
                NameCard.rest()
            }

            NameCard.Stage.RESTING -> Unit
        }
    }
    PlatformBackHandler(enabled = stage != NameCard.Stage.LEAVING) { NameCard.close() }

    fun onScratched() {
        if (scratched || NameCard.stage != NameCard.Stage.OPEN) return
        scratched = true
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        scope.launch {
            scratch.dissolve()
            val found = snapshotFlow { recap }.filterNotNull().first()
            // Closed while the silver was dissolving.
            if (NameCard.stage != NameCard.Stage.OPEN) return@launch
            if (found is NameCardRecap.Ready) {
                navController.navigate(WrappedDestination(found.period))
                NameCard.leave()
            } else {
                scan.animateTo(1f, tween(SCAN_MS, easing = LinearEasing))
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                refused = found
            }
        }
    }

    val featured = remember { WrappedPeriod.featured(now().date) }
    val period = recap?.period ?: featured
    val showBack by remember { derivedStateOf { turn.value > 0.5f } }
    var origin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .graphicsLayer { alpha = fade.value },
    ) {
        val width = minOf(maxWidth - 40.dp, maxHeight * 0.5f * CARD_ASPECT, MAX_LIFTED_WIDTH)
        val height = width / CARD_ASPECT
        val left = (maxWidth - width) / 2
        val top = maxHeight * 0.49f - height / 2
        val target = with(density) { Rect(Offset(left.toPx(), top.toPx()), Size(width.toPx(), height.toPx())) }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = lift.value.coerceIn(0f, 1f) }
                .background(Backdrop)
                .drawBehind {
                    val step = 18.dp.toPx()
                    val radius = 1.dp.toPx()
                    for (row in 0..(size.height / step).toInt()) {
                        for (column in 0..(size.width / step).toInt()) {
                            drawCircle(BackdropDots, radius, Offset((column + 0.5f) * step, (row + 0.5f) * step))
                        }
                    }
                }.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = NameCard::close,
                ),
        )

        val card =
            Modifier
                .offset { target.topLeft.round() }
                .width(width)
                .graphicsLayer {
                    // Laid out at its final size and scaled down from there, so rising moves nothing inside it.
                    val at = lerp(NameCard.anchor.translate(-origin), target, lift.value)
                    scaleX = at.width / target.width
                    scaleY = at.height / target.height
                    translationX = at.center.x - target.center.x
                    translationY = at.center.y - target.center.y
                    rotationY = 180f * turn.value
                    cameraDistance = 14f * this.density
                }
        if (showBack) {
            NameCardBack(
                holder = NameCard.holder,
                period = period,
                scan = { scan.value },
                running = { true },
                // Turned once more, or the back would read mirrored.
                modifier = card.graphicsLayer { rotationY = 180f },
            ) {
                ScratchCoating(
                    state = scratch,
                    enabled = !scratched,
                    actionLabel = stringResource(Res.string.name_card_scratch_skip),
                    onScratched = ::onScratched,
                )
            }
        } else {
            NameCardFront(holder = NameCard.holder, running = { true }, modifier = card)
        }

        // The words around the card come in once it is nearly there.
        val words = Modifier.graphicsLayer { alpha = ((lift.value - 0.6f) / 0.4f).coerceIn(0f, 1f) }
        Column(
            modifier =
                words
                    .fillMaxWidth()
                    .height(top.coerceAtLeast(0.dp))
                    .padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(text = period.title(), style = typo().titleLarge, color = Color.White, textAlign = TextAlign.Center, maxLines = 2)
        }
        Text(
            text =
                when (val why = refused) {
                    is NameCardRecap.NoTracking -> stringResource(Res.string.name_card_no_tracking)

                    is NameCardRecap.NotEnough ->
                        stringResource(
                            Res.string.name_card_not_enough,
                            formatCount(why.activeDays),
                            formatCount(why.period.requiredActiveDays),
                        )

                    else -> stringResource(Res.string.name_card_scratch)
                },
            style = typo().bodyMedium,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier =
                words
                    .align(Alignment.TopCenter)
                    .offset(y = top + height + 28.dp)
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 24.dp),
        )
        IconButton(
            onClick = NameCard::close,
            modifier = words.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.systemBars).padding(8.dp),
        ) {
            Icon(SimpIcons.Close, contentDescription = stringResource(Res.string.name_card_close), tint = Color.White)
        }
    }
}

// The threshold is a turn's: at the default 0.01 the last 2 degrees would jump.
private fun moving() = spring(dampingRatio = 0.86f, stiffness = 250f, visibilityThreshold = 0.0005f)

private val Backdrop = Color(0xFF0A0A0A)
private val BackdropDots = Color(0xFF1E1E1E)
private val MAX_RESTING_WIDTH = 380.dp
private val MAX_LIFTED_WIDTH = 520.dp
private const val SETTLE_MS = 420L
private const val TURN_DELAY_MS = 110L
private const val SCAN_MS = 1_950
private const val LEAVE_MS = 350
