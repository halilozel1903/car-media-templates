package io.github.halilozel1903.carmedia.sample

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import io.github.halilozel1903.carmedia.Catalog
import io.github.halilozel1903.carmedia.CatalogBadge
import io.github.halilozel1903.carmedia.CatalogItem
import io.github.halilozel1903.carmedia.CatalogPage
import io.github.halilozel1903.carmedia.CatalogSection
import io.github.halilozel1903.carmedia.GridSize

private val Accent = Color(0xFF8AB4F8)

/** Shows a [Catalog] on the phone, roughly as a car arranges it. It is a preview, not a car screen. */
@Composable
fun CatalogPreview(catalog: Catalog, startTab: String, onPlay: (CatalogItem) -> Unit) {
    var tabId by rememberSaveable { mutableStateOf(startTab) }
    var page by remember { mutableStateOf<CatalogPage?>(null) }
    val open: (CatalogItem) -> Unit = { item -> item.page?.let { page = it } ?: onPlay(item) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF101216)).safeDrawingPadding()) {
            Text(
                "Phone preview of the catalog. The car draws its own templates.",
                Modifier.fillMaxWidth().background(Color(0xFF1F232B)).padding(horizontal = 24.dp, vertical = 6.dp),
                color = Color(0xFFB6BDC9),
                style = MaterialTheme.typography.labelLarge,
            )
            val opened = page
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (opened != null) {
                    TextButton(onClick = { page = null }) { Text("Back") }
                    Text(opened.title, color = Color.White, style = MaterialTheme.typography.titleLarge)
                } else {
                    catalog.tabs.forEach { tab ->
                        val selected = tab.id == tabId
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(if (selected) Accent.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable { tabId = tab.id }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CatalogImage(tab.icon, Modifier.size(22.dp), tint = if (selected) Accent else Color.White)
                            Text(tab.title, color = if (selected) Accent else Color.White)
                        }
                    }
                }
            }
            val sections = opened?.sections ?: catalog.tabs.first { it.id == tabId }.sections
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sections.forEach { section ->
                    section.title?.let { title ->
                        item {
                            Text(
                                title,
                                Modifier.padding(top = 8.dp),
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    }
                    when (section) {
                        is CatalogSection.Grid -> item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                items(section.items) { GridCell(it, section, open) }
                            }
                        }
                        is CatalogSection.Rows -> items(section.items) { RowCell(it, open) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GridCell(item: CatalogItem, section: CatalogSection.Grid, onClick: (CatalogItem) -> Unit) {
    val width = when (section.size) {
        GridSize.Small -> 96.dp
        GridSize.Medium -> 128.dp
        GridSize.Large -> 168.dp
        GridSize.ExtraLarge -> 220.dp
    }
    Column(Modifier.width(width).clickable { onClick(item) }) {
        Box {
            CatalogImage(
                item.artwork,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(if (section.circular) CircleShape else RoundedCornerShape(18.dp)),
            )
            if (item.badge == CatalogBadge.New) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(18.dp).background(Accent, CircleShape),
                )
            }
        }
        Text(
            item.title,
            Modifier.padding(top = 8.dp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        item.subtitle?.let { Text(it, color = Color(0xFFB6BDC9), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun RowCell(item: CatalogItem, onClick: (CatalogItem) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF1B1F26))
            .clickable { onClick(item) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CatalogImage(item.artwork, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title + if (item.badge == CatalogBadge.New) " \u2022" else "", color = Color.White)
            item.subtitle?.let { Text(it, color = Color(0xFFB6BDC9)) }
            item.progress?.let { progress ->
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.padding(top = 6.dp).width(260.dp).height(4.dp),
                )
            }
        }
    }
}

@Composable
private fun CatalogImage(icon: IconCompat?, modifier: Modifier, tint: Color? = null) {
    val context = LocalContext.current
    val bitmap = remember(icon) { icon?.loadDrawable(context)?.toBitmap()?.asImageBitmap() } ?: return
    Image(
        bitmap,
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        colorFilter = tint?.let(ColorFilter::tint),
    )
}
