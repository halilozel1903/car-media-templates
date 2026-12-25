package io.github.halilozel1903.carmedia

import androidx.core.graphics.drawable.IconCompat

/** Everything a driver can browse: one to four tabs with sections of items. Build it with [catalog]. */
public data class Catalog(val tabs: List<CatalogTab>) {
    init {
        require(tabs.isNotEmpty()) { "A catalog needs at least one tab" }
        require(tabs.size <= MAX_TABS) { "Cars show up to $MAX_TABS tabs, got ${tabs.size}" }
        require(tabs.distinctBy { it.id }.size == tabs.size) { "Tab ids must be unique" }
    }

    internal fun tab(id: String?): CatalogTab = tabs.firstOrNull { it.id == id } ?: tabs.first()

    public companion object {
        /** The largest number of tabs that a car shows. */
        public const val MAX_TABS: Int = 4
    }
}

/**
 * A tab at the top level of the app.
 *
 * @property icon A single-color icon. The car tints it.
 */
public data class CatalogTab(
    val id: String,
    val title: String,
    val icon: IconCompat,
    val sections: List<CatalogSection>,
)

/** A screen that opens from an item, such as an album or a playlist. Build it with [catalogPage]. */
public data class CatalogPage(val title: String, val sections: List<CatalogSection>)

/** Items under a title. */
public sealed interface CatalogSection {
    /** The title above the items, or `null` for none. */
    public val title: String?

    /** The items, in order. */
    public val items: List<CatalogItem>

    /** Artwork first: albums, stations, artists. */
    public data class Grid(
        override val title: String?,
        override val items: List<CatalogItem>,
        val size: GridSize = GridSize.Medium,
        /** Cuts the artwork into circles, the usual look for artists. */
        val circular: Boolean = false,
    ) : CatalogSection

    /** Text first: songs, episodes, playlists. */
    public data class Rows(
        override val title: String?,
        override val items: List<CatalogItem>,
    ) : CatalogSection
}

/** How large the items of a [CatalogSection.Grid] are. */
public enum class GridSize { Small, Medium, Large, ExtraLarge }

/** A small mark on the artwork of an item. */
public enum class CatalogBadge {
    /** A dot, for something the listener hasn't heard yet. */
    New,
}

/**
 * Something to play, or something to open.
 *
 * @property id Identifies the item when it is played.
 * @property artwork Drawn as it is, in full color.
 * @property progress How much of it was played, from 0 to 1, or `null` to show no bar.
 * @property page Opens when the item is selected. An item without a page is played.
 */
public data class CatalogItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val artwork: IconCompat? = null,
    val progress: Float? = null,
    val badge: CatalogBadge? = null,
    val page: CatalogPage? = null,
) {
    init {
        require(title.isNotBlank()) { "Item $id needs a title" }
        require(progress == null || progress in 0f..1f) { "progress must be between 0 and 1, was $progress" }
    }
}

/**
 * Leaves out what a car wouldn't show, because a template with too many items is rejected.
 *
 * [limit] counts items over all sections. Every section keeps its first items: a long section gives up its rest
 * before a short one behind it loses anything. Sections without items are dropped.
 */
public fun List<CatalogSection>.trimToLimit(limit: Int): List<CatalogSection> {
    val keep = IntArray(size)
    var left = limit
    while (left > 0) {
        val open = indices.filter { keep[it] < this[it].items.size }
        if (open.isEmpty()) break
        for (index in open) {
            if (left == 0) break
            keep[index]++
            left--
        }
    }
    return mapIndexedNotNull { index, section ->
        val items = section.items.take(keep[index])
        when {
            items.isEmpty() -> null
            section is CatalogSection.Grid -> section.copy(items = items)
            section is CatalogSection.Rows -> section.copy(items = items)
            else -> null
        }
    }
}
