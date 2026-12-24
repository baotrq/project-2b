package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maxrave.domain.data.model.importdata.ImportService
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.ui.component.taste.libraryCardColor
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import kotlin.math.ceil
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.import_banner_dismiss
import simpmusic.composeapp.generated.resources.import_banner_subtitle
import simpmusic.composeapp.generated.resources.import_banner_title

/** DataStore key: "1" once the user closed the import banner on this device. */
const val IMPORT_BANNER_DISMISSED_KEY = "import_banner_dismissed"

/**
 * The invitation in Your library to bring playlists in, with the services they can come
 * from sliding past forever. Closing it is remembered. The idea and the timing are Mochy Music's
 * (GPL-3.0, github.com/realidkroo/Mochy-Music).
 *
 * [visible] stays false until the stored choice has been read, so a banner closed earlier never
 * flashes up at launch.
 */
@Composable
fun ImportBanner(
    visible: Boolean,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = libraryCardColor()),
        ) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 20.dp)) {
                    ServiceMarquee()
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(Res.string.import_banner_title),
                        style = typo().titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Text(
                        text = stringResource(Res.string.import_banner_subtitle),
                        style = typo().bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 2.dp),
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                            .clickable(role = Role.Button, onClick = onDismiss),
                ) {
                    Icon(
                        SimpIcons.Close,
                        contentDescription = stringResource(Res.string.import_banner_dismiss),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * The services' icons in a row running past both edges of the card. The row slides by exactly one
 * set of them and starts over, which looks endless, and it moves in a graphics layer, so a frame
 * costs a redraw and no recomposition.
 */
@Composable
private fun ServiceMarquee() {
    val setWidth = (TILE + TILE_GAP) * MarqueeService.entries.size
    val setPx = with(LocalDensity.current) { setWidth.toPx() }
    val travel by rememberInfiniteTransition(label = "importBanner").animateFloat(
        initialValue = 0f,
        targetValue = setPx,
        animationSpec = infiniteRepeatable(tween(MS_PER_ICON * MarqueeService.entries.size, easing = LinearEasing)),
        label = "importBannerTravel",
    )
    // The row always runs left, so it is laid out from the left in every language.
    LeftToRight {
        BoxWithConstraints(Modifier.fillMaxWidth().height(TILE).clipToBounds()) {
            // Enough sets to fill the card, plus the one sliding out of view.
            val sets = ceil(maxWidth / setWidth).toInt() + 1
            Row(
                modifier =
                    Modifier
                        .wrapContentWidth(align = Alignment.Start, unbounded = true)
                        .graphicsLayer { translationX = -travel },
                horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
            ) {
                repeat(sets) {
                    MarqueeService.entries.forEach { ServiceTile(it, TILE) }
                }
            }
        }
    }
}

/** A service drawn like its app icon. */
@Composable
fun ServiceIcon(
    service: ImportService,
    size: Dp,
) {
    ServiceTile(
        when (service) {
            ImportService.SPOTIFY -> MarqueeService.SPOTIFY
            ImportService.APPLE_MUSIC -> MarqueeService.APPLE_MUSIC
            ImportService.YOUTUBE -> MarqueeService.YOUTUBE_MUSIC
        },
        size,
    )
}

@Composable
private fun ServiceTile(
    service: MarqueeService,
    size: Dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(service.tile),
    ) {
        Icon(
            imageVector = service.mark,
            // The banner's own text names them.
            contentDescription = null,
            tint = service.ink,
            modifier = if (service.glyph == TILE) Modifier.fillMaxSize() else Modifier.size(service.glyph * (size / TILE)),
        )
    }
}

/**
 * The services an account or a link can be imported from, drawn like their app icons: [mark] in
 * [ink] on [tile]. The marks have holes in them, which is where the tile shows through.
 */
private enum class MarqueeService(
    val tile: Color,
    val ink: Color,
    val glyph: Dp,
    path: String,
) {
    SPOTIFY(Color(0xFF121212), Color(0xFF1ED760), 36.dp, SPOTIFY_MARK),

    // Apple's mark is the whole rounded tile with the note cut out of it.
    APPLE_MUSIC(Color.White, Color(0xFFFA2D48), TILE, APPLE_MUSIC_MARK),
    YOUTUBE_MUSIC(Color.White, Color(0xFFFF0000), 38.dp, YOUTUBE_MUSIC_MARK),
    ;

    val mark: ImageVector by lazy {
        ImageVector
            .Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
            .build()
    }
}

private val TILE = 56.dp
private val TILE_GAP = 14.dp

/** How long one icon takes to go past. */
private const val MS_PER_ICON = 2_600

// Simple Icons (simpleicons.org, CC0), with the arc flags written apart so every path parser reads them.
private const val SPOTIFY_MARK =
    "M12 0 C5.4 0 0 5.4 0 12 s5.4 12 12 12 s12 -5.4 12 -12 S18.66 0 12 0 Z m5.521 17.34 " +
        "c-.24 .359 -.66 .48 -1.021 .24 c-2.82 -1.74 -6.36 -2.101 -10.561 -1.141 " +
        "c-.418 .122 -.779 -.179 -.899 -.539 c-.12 -.421 .18 -.78 .54 -.9 c4.56 -1.021 8.52 -.6 11.64 1.32 " +
        "c.42 .18 .479 .659 .301 1.02 Z m1.44 -3.3 c-.301 .42 -.841 .6 -1.262 .3 " +
        "c-3.239 -1.98 -8.159 -2.58 -11.939 -1.38 c-.479 .12 -1.02 -.12 -1.14 -.6 " +
        "c-.12 -.48 .12 -1.021 .6 -1.141 C9.6 9.9 15 10.561 18.72 12.84 c.361 .181 .54 .78 .241 1.2 Z " +
        "m.12 -3.36 C15.24 8.4 8.82 8.16 5.16 9.301 c-.6 .179 -1.2 -.181 -1.38 -.721 " +
        "c-.18 -.601 .18 -1.2 .72 -1.381 c4.26 -1.26 11.28 -1.02 15.721 1.621 c.539 .3 .719 1.02 .419 1.56 " +
        "c-.299 .421 -1.02 .599 -1.559 .3 Z"

private const val APPLE_MUSIC_MARK =
    "M23.994 6.124 a9.23 9.23 0 0 0 -.24 -2.19 c-.317 -1.31 -1.062 -2.31 -2.18 -3.043 " +
        "a5.022 5.022 0 0 0 -1.877 -.726 a10.496 10.496 0 0 0 -1.564 -.15 c-.04 -.003 -.083 -.01 -.124 -.013 " +
        "H5.986 c-.152 .01 -.303 .017 -.455 .026 c-.747 .043 -1.49 .123 -2.193 .4 " +
        "c-1.336 .53 -2.3 1.452 -2.865 2.78 c-.192 .448 -.292 .925 -.363 1.408 " +
        "c-.056 .392 -.088 .785 -.1 1.18 c0 .032 -.007 .062 -.01 .093 v12.223 c.01 .14 .017 .283 .027 .424 " +
        "c.05 .815 .154 1.624 .497 2.373 c.65 1.42 1.738 2.353 3.234 2.801 c.42 .127 .856 .187 1.293 .228 " +
        "c.555 .053 1.11 .06 1.667 .06 h11.03 a12.5 12.5 0 0 0 1.57 -.1 c.822 -.106 1.596 -.35 2.295 -.81 " +
        "a5.046 5.046 0 0 0 1.88 -2.207 c.186 -.42 .293 -.87 .37 -1.324 c.113 -.675 .138 -1.358 .137 -2.04 " +
        "c-.002 -3.8 0 -7.595 -.003 -11.393 Z m-6.423 3.99 v5.712 c0 .417 -.058 .827 -.244 1.206 " +
        "c-.29 .59 -.76 .962 -1.388 1.14 c-.35 .1 -.706 .157 -1.07 .173 c-.95 .045 -1.773 -.6 -1.943 -1.536 " +
        "a1.88 1.88 0 0 1 1.038 -2.022 c.323 -.16 .67 -.25 1.018 -.324 c.378 -.082 .758 -.153 1.134 -.24 " +
        "c.274 -.063 .457 -.23 .51 -.516 a.904 .904 0 0 0 .02 -.193 c0 -1.815 0 -3.63 -.002 -5.443 " +
        "a.725 .725 0 0 0 -.026 -.185 c-.04 -.15 -.15 -.243 -.304 -.234 c-.16 .01 -.318 .035 -.475 .066 " +
        "c-.76 .15 -1.52 .303 -2.28 .456 l-2.325 .47 l-1.374 .278 c-.016 .003 -.032 .01 -.048 .013 " +
        "c-.277 .077 -.377 .203 -.39 .49 c-.002 .042 0 .086 0 .13 c-.002 2.602 0 5.204 -.003 7.805 " +
        "c0 .42 -.047 .836 -.215 1.227 c-.278 .64 -.77 1.04 -1.434 1.233 c-.35 .1 -.71 .16 -1.075 .172 " +
        "c-.96 .036 -1.755 -.6 -1.92 -1.544 c-.14 -.812 .23 -1.685 1.154 -2.075 " +
        "c.357 -.15 .73 -.232 1.108 -.31 c.287 -.06 .575 -.116 .86 -.177 c.383 -.083 .583 -.323 .6 -.714 " +
        "v-.15 c0 -2.96 0 -5.922 .002 -8.882 c0 -.123 .013 -.25 .042 -.37 c.07 -.285 .273 -.448 .546 -.518 " +
        "c.255 -.066 .515 -.112 .774 -.165 c.733 -.15 1.466 -.296 2.2 -.444 l2.27 -.46 " +
        "c.67 -.134 1.34 -.27 2.01 -.403 c.22 -.043 .442 -.088 .663 -.106 c.31 -.025 .523 .17 .554 .482 " +
        "c.008 .073 .012 .148 .012 .223 c.002 1.91 .002 3.822 0 5.732 Z"

private const val YOUTUBE_MUSIC_MARK =
    "M12 0 C5.376 0 0 5.376 0 12 s5.376 12 12 12 s12 -5.376 12 -12 S18.624 0 12 0 Z m0 19.104 " +
        "c-3.924 0 -7.104 -3.18 -7.104 -7.104 S8.076 4.896 12 4.896 s7.104 3.18 7.104 7.104 " +
        "s-3.18 7.104 -7.104 7.104 Z m0 -13.332 c-3.432 0 -6.228 2.796 -6.228 6.228 S8.568 18.228 12 18.228 " +
        "s6.228 -2.796 6.228 -6.228 S15.432 5.772 12 5.772 Z M9.684 15.54 V8.46 L15.816 12 l-6.132 3.54 Z"
