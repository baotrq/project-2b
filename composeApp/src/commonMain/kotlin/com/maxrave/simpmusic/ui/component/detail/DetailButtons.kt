package com.maxrave.simpmusic.ui.component.detail

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.simpmusic.ui.component.DownloadingIndicator
import com.maxrave.simpmusic.ui.icon.Check
import com.maxrave.simpmusic.ui.icon.Download
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FavoriteBorder
import com.maxrave.simpmusic.ui.icon.SimpIcons
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.download
import simpmusic.composeapp.generated.resources.downloaded
import simpmusic.composeapp.generated.resources.downloading
import simpmusic.composeapp.generated.resources.favorite

/** The whole list's download: an arrow, a running ring, then a tick. */
@Composable
fun DetailDownloadButton(
    state: Int,
    onDownload: () -> Unit,
    /** Told what the button already shows, for the toast the pages have always answered with. */
    onMessage: (String) -> Unit,
) {
    val downloaded = stringResource(Res.string.downloaded)
    val downloading = stringResource(Res.string.downloading)
    DetailCircle(
        onClick = {
            when (state) {
                DownloadState.STATE_DOWNLOADED -> onMessage(downloaded)
                DownloadState.STATE_DOWNLOADING -> onMessage(downloading)
                else -> onDownload()
            }
        },
    ) { tint ->
        Crossfade(state, label = "detailDownload") { shown ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when (shown) {
                    DownloadState.STATE_DOWNLOADED -> Icon(SimpIcons.Check, downloaded, tint = tint, modifier = Modifier.size(20.dp))
                    DownloadState.STATE_DOWNLOADING -> DownloadingIndicator(modifier = Modifier.size(24.dp), color = tint)
                    else -> Icon(SimpIcons.Download, stringResource(Res.string.download), tint = tint, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Keeps the album or playlist in the library. */
@Composable
fun DetailLikeButton(
    liked: Boolean,
    onClick: () -> Unit,
) {
    DetailCircleButton(
        icon = if (liked) SimpIcons.Favorite else SimpIcons.FavoriteBorder,
        contentDescription = stringResource(Res.string.favorite),
        onClick = onClick,
    )
}
