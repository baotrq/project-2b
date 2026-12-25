package com.maxrave.simpmusic.ui.component

import com.maxrave.simpmusic.ui.component.namecard.NameCard
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation.NavController
import com.maxrave.domain.extension.now
import com.maxrave.simpmusic.expect.ui.PlatformBackHandler
import com.maxrave.simpmusic.ui.icon.AutoGraph
import com.maxrave.simpmusic.ui.icon.Groups
import com.maxrave.simpmusic.ui.icon.Person
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.AnalyticsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.ListenTogetherDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.SettingsDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LoginDestination
import com.maxrave.simpmusic.ui.screen.home.AccountAvatar
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.analytics
import simpmusic.composeapp.generated.resources.good_afternoon
import simpmusic.composeapp.generated.resources.good_evening
import simpmusic.composeapp.generated.resources.good_morning
import simpmusic.composeapp.generated.resources.good_night
import simpmusic.composeapp.generated.resources.guest
import simpmusic.composeapp.generated.resources.listen_together
import simpmusic.composeapp.generated.resources.log_in_to_YouTube
import simpmusic.composeapp.generated.resources.name_card_open
import kotlin.math.roundToInt

/**
 * The popup that grows out of the avatar on Home, after Mochy Music's (GPL-3.0,
 * github.com/realidkroo/Mochy-Music). The avatar lifts off the bar and lands in the middle of the
 * card while the card opens around it, and all of it runs back on close.
 *
 * It is drawn by [AccountPopupHost] at the root of the app rather than in a window of its own, so it
 * covers the bars and starts moving on the tap instead of a frame or two later.
 */
@Stable
object AccountPopup {
    var isOpen by mutableStateOf(false)
        private set

    internal var closing by mutableStateOf(false)
        private set

    /** The avatar's place in the window, which the popup grows out of. */
    internal var anchor by mutableStateOf(Rect.Zero)
        private set
    internal var accountName by mutableStateOf<String?>(null)
        private set
    internal var thumbnailUrl by mutableStateOf<String?>(null)
        private set

    fun open(
        anchor: Rect,
        accountName: String?,
        thumbnailUrl: String?,
    ) {
        this.anchor = anchor
        this.accountName = accountName
        this.thumbnailUrl = thumbnailUrl
        closing = false
        isOpen = true
    }

    fun dismiss() {
        if (isOpen) closing = true
    }

    internal fun closed() {
        isOpen = false
        closing = false
    }
}

@Composable
fun AccountPopupHost(
    navController: NavController,
    showAnalytics: Boolean,
) {
    if (!AccountPopup.isOpen) return

    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    val closing = AccountPopup.closing
    LaunchedEffect(closing) {
        if (closing) {
            progress.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 520f))
            AccountPopup.closed()
        } else {
            progress.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 420f))
        }
    }
    PlatformBackHandler(enabled = !closing) { AccountPopup.dismiss() }

    // The card's own avatar takes over from the travelling one once it has landed.
    val landed by remember { derivedStateOf { progress.value >= LANDED && !AccountPopup.closing } }
    var hostOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardHeight by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.getTop(density)
    val navBottom = WindowInsets.navigationBars.getBottom(density)

    BoxWithConstraints(
        Modifier.fillMaxSize().onGloballyPositioned { hostOrigin = it.positionInRoot() },
    ) {
        val windowWidth = constraints.maxWidth.toFloat()
        val windowHeight = constraints.maxHeight.toFloat()
        val margin = with(density) { 14.dp.toPx() }
        val from = AccountPopup.anchor.translate(-hostOrigin)
        val width = with(density) { POPUP_WIDTH.toPx() }.coerceAtMost(windowWidth - margin * 2)
        val maxHeight = (windowHeight - statusTop - navBottom - margin * 2).coerceAtLeast(margin)
        val height = (if (cardHeight > 0) cardHeight.toFloat() else with(density) { ESTIMATED_HEIGHT.toPx() }).coerceAtMost(maxHeight)
        // Opens towards the middle of the window from whichever side the avatar sits on, which in a
        // right-to-left language is the other one.
        val fromRight = from.center.x > windowWidth / 2
        val overhang = with(density) { 6.dp.toPx() }
        val left =
            (if (fromRight) from.right + overhang - width else from.left - overhang)
                .coerceIn(margin, (windowWidth - margin - width).coerceAtLeast(margin))
        val top =
            (from.top - overhang)
                .coerceIn(statusTop + margin / 2, (windowHeight - navBottom - margin - height).coerceAtLeast(statusTop + margin / 2))
        val target = Rect(Offset(left, top), Size(width, height))
        val avatarSize = with(density) { HERO_AVATAR.toPx() }
        val avatarTarget =
            Rect(
                Offset(left + (width - avatarSize) / 2f, top + with(density) { (CARD_PADDING + HERO_TOP).toPx() }),
                Size(avatarSize, avatarSize),
            )

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.54f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = AccountPopup::dismiss,
                ),
        )

        val surface = MaterialTheme.colorScheme.surfaceContainerLow
        val corner = with(density) { POPUP_CORNER.toPx() }
        Box(
            Modifier
                .placeAt { lerp(from, target, progress.value.coerceIn(0f, 1f)) }
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    shape = RoundedCornerShape(lerp(from.minDimension / 2f, corner, p))
                    clip = true
                    // Unseen at the very start, so it is the avatar that lifts off rather than a disc behind it.
                    alpha = (p * 3.5f).coerceAtMost(1f)
                }.background(surface)
                // A tap on the card itself must not reach the scrim.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
        ) {
            Box(
                Modifier
                    // Laid out at its final width from the first frame, so no text wraps differently on the way.
                    .layout { measurable, _ ->
                        val placeable =
                            measurable.measure(
                                Constraints(
                                    minWidth = width.roundToInt(),
                                    maxWidth = width.roundToInt(),
                                    maxHeight = maxHeight.roundToInt(),
                                ),
                            )
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    }.onSizeChanged { cardHeight = it.height }
                    .graphicsLayer {
                        val reveal = ((progress.value - 0.16f) / 0.56f).coerceIn(0f, 1f)
                        alpha = reveal
                        scaleX = lerp(0.92f, 1f, reveal)
                        scaleY = scaleX
                        transformOrigin = TransformOrigin(if (fromRight) 1f else 0f, 0f)
                    },
            ) {
                PopupContent(
                    accountName = AccountPopup.accountName,
                    thumbnailUrl = AccountPopup.thumbnailUrl,
                    showAvatar = landed,
                    enabled = !closing,
                    showAnalytics = showAnalytics,
                    onNavigate = { destination ->
                        AccountPopup.dismiss()
                        navController.navigate(destination)
                    },
                )
            }
        }

        if (!landed) {
            Box(Modifier.placeAt { lerp(from, avatarTarget, progress.value.coerceIn(0f, 1f)) }) {
                AccountAvatar(
                    signedIn = !AccountPopup.accountName.isNullOrBlank(),
                    thumbnailUrl = AccountPopup.thumbnailUrl,
                    size = null,
                    contentDescription = null,
                )
            }
        }
    }
}

/** Gives the content exactly the rectangle [rect] returns, read while laying out, so a frame of motion recomposes nothing. */
private fun Modifier.placeAt(rect: () -> Rect): Modifier =
    layout { measurable, constraints ->
        val at = rect()
        val placeable =
            measurable.measure(Constraints.fixed(at.width.roundToInt().coerceAtLeast(1), at.height.roundToInt().coerceAtLeast(1)))
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(at.left.roundToInt(), at.top.roundToInt())
        }
    }

@Composable
private fun PopupContent(
    accountName: String?,
    thumbnailUrl: String?,
    showAvatar: Boolean,
    enabled: Boolean,
    showAnalytics: Boolean,
    onNavigate: (Any) -> Unit,
) {
    val signedIn = !accountName.isNullOrBlank()
    val hour = remember { now().time.hour }
    val greeting =
        when (hour) {
            in 6..12 -> Res.string.good_morning
            in 13..17 -> Res.string.good_afternoon
            in 18..23 -> Res.string.good_evening
            else -> Res.string.good_night
        }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CARD_PADDING),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val dot = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .drawBehind {
                        val step = 14.dp.toPx()
                        val radius = 1.dp.toPx()
                        var y = step * 0.6f
                        while (y < size.height) {
                            var x = step * 0.6f
                            while (x < size.width) {
                                drawCircle(dot, radius, Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }.padding(start = 14.dp, top = HERO_TOP, end = 14.dp, bottom = 18.dp),
        ) {
            Box(Modifier.size(HERO_AVATAR).graphicsLayer { alpha = if (showAvatar) 1f else 0f }) {
                AccountAvatar(signedIn = signedIn, thumbnailUrl = thumbnailUrl, size = HERO_AVATAR, contentDescription = null)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (signedIn) accountName.orEmpty() else stringResource(Res.string.guest),
                style = typo().titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(greeting),
                style = typo().bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .heightIn(min = 32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
                        .clickable(enabled = enabled, role = Role.Button) {
                            NameCard.openRequested = true
                            onNavigate(SettingsDestination)
                        }.padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(Res.string.name_card_open),
                    style = typo().labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
        if (!signedIn) {
            PopupRow(SimpIcons.Person, Res.string.log_in_to_YouTube, enabled) { onNavigate(LoginDestination) }
        }
        if (showAnalytics) {
            PopupRow(SimpIcons.AutoGraph, Res.string.analytics, enabled) { onNavigate(AnalyticsDestination) }
        }
        PopupRow(SimpIcons.Groups, Res.string.listen_together, enabled) { onNavigate(ListenTogetherDestination) }
    }
}

@Composable
private fun PopupRow(
    icon: ImageVector,
    label: StringResource,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(0.75.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(label),
            style = typo().labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val LANDED = 0.996f
private val POPUP_WIDTH = 260.dp
private val POPUP_CORNER = 26.dp
private val CARD_PADDING = 10.dp
private val HERO_TOP = 20.dp
private val HERO_AVATAR = 68.dp

/** Used for the first frame only, before the card has been measured. */
private val ESTIMATED_HEIGHT = 300.dp
