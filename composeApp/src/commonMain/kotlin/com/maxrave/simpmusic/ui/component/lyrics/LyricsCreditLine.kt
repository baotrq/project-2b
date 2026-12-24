package com.maxrave.simpmusic.ui.component.lyrics

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.maxrave.domain.data.model.metadata.LyricsCredit
import com.maxrave.simpmusic.expect.openUrl
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.lyrics_from_unison
import simpmusic.composeapp.generated.resources.lyrics_timed_by

/** "Lyrics from Unison · timed by someone", each part opening its own page, under the last line. */
@Composable
fun LyricsCreditLine(
    credit: LyricsCredit,
    modifier: Modifier = Modifier,
) {
    val source = stringResource(Res.string.lyrics_from_unison)
    val submitter = credit.submitter?.let { stringResource(Res.string.lyrics_timed_by, it) }
    Text(
        text =
            buildAnnotatedString {
                withLink(link(credit.songUrl)) { append(source) }
                if (submitter != null) {
                    append(" · ")
                    val page = credit.submitterUrl
                    if (page != null) withLink(link(page)) { append(submitter) } else append(submitter)
                }
            },
        style = typo().bodySmall,
        modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
    )
}

private fun link(url: String) =
    LinkAnnotation.Clickable(url, TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))) { openUrl(url) }
