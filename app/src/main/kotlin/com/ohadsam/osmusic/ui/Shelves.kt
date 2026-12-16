package com.ohadsam.osmusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** One card on a Home shelf: a title, a small line under it and what a tap does. */
class ShelfItem(val title: String, val sub: String, val onClick: () -> Unit)

/** A titled row of cards that scrolls sideways (like "Recently played" in Spotify): nothing is drawn when it has no cards. */
class Shelf(val title: String, val items: List<ShelfItem>)

@Composable
fun ShelfRow(shelf: Shelf) {
    if (shelf.items.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(shelf.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shelf.items) { it ->
                Column(Modifier.width(150.dp).heightIn(min = 72.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    .clickable(role = Role.Button, onClick = it.onClick).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(it.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (it.sub.isNotBlank()) Text(it.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
