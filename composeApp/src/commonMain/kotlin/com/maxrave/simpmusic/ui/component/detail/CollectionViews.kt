package com.maxrave.simpmusic.ui.component.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.ui.icon.FormatListBulleted
import com.maxrave.simpmusic.ui.icon.GridView
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.view_as_grid
import simpmusic.composeapp.generated.resources.view_as_list

/** Whether the page under [key] shows covers in a grid; remembered on this device. */
@Composable
fun rememberGridChoice(key: String): Pair<Boolean, (Boolean) -> Unit> {
    val dataStore = koinInject<DataStoreManager>()
    val scope = rememberCoroutineScope()
    val grid by remember(key) { dataStore.getString(key).map { it == "1" } }.collectAsState(false)
    return grid to { chosen -> scope.launch { dataStore.putString(key, if (chosen) "1" else "0") } }
}

/** Grid or list, at the end of a page's button row. */
@Composable
fun ViewSwitch(
    grid: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.clip(CircleShape).background(ink.copy(alpha = 0.1f)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        SwitchHalf(SimpIcons.GridView, stringResource(Res.string.view_as_grid), selected = grid) { onChange(true) }
        SwitchHalf(SimpIcons.FormatListBulleted, stringResource(Res.string.view_as_list), selected = !grid) { onChange(false) }
    }
}

@Composable
private fun SwitchHalf(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(ink.copy(alpha = if (selected) 0.2f else 0f))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = ink.copy(alpha = if (selected) 1f else 0.55f), modifier = Modifier.size(18.dp))
    }
}

/** How many covers fit side by side: three on a phone, more on a wide window. */
@Composable
fun gridColumns(): Int = (getScreenSizeInfo().wDP / 150).coerceIn(3, 7)

/** [items] as rows of tiles, for a page that is one list from top to bottom. */
fun <T> LazyListScope.tileRows(
    items: List<T>,
    columns: Int,
    key: (T) -> Any,
    tile: @Composable (T, Modifier) -> Unit,
) {
    items(items.chunked(columns), key = { row -> "tiles_${key(row.first())}" }) { row ->
        Row(
            Modifier.fillMaxWidth().padding(start = DetailInset, end = DetailInset, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            row.forEach { tile(it, Modifier.weight(1f)) }
            // The last row's tiles keep a full row's size.
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** A cover with its name under it. */
@Composable
fun CollectionTile(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cover: @Composable (Modifier) -> Unit,
) {
    // Rounded at the top only: rounded below, it would cut into the text.
    Column(modifier.clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)).clickable(onClick = onClick)) {
        cover(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        Text(
            text = title,
            style = typo().titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = typo().bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val TileShape = RoundedCornerShape(14.dp)
