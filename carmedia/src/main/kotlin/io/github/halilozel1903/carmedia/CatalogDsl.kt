package io.github.halilozel1903.carmedia

import androidx.core.graphics.drawable.IconCompat

@DslMarker
internal annotation class CatalogDsl

/** Builds a [Catalog]. */
public fun catalog(build: CatalogBuilder.() -> Unit): Catalog = CatalogBuilder().apply(build).build()

/** Builds the [CatalogPage] that an item opens. */
public fun catalogPage(title: String, build: SectionsBuilder.() -> Unit): CatalogPage =
    CatalogPage(title, SectionsBuilder().apply(build).build())

/** Collects the tabs of a [catalog]. */
@CatalogDsl
public class CatalogBuilder internal constructor() {
    private val tabs = mutableListOf<CatalogTab>()

    /** Adds a tab. The [id] must stay the same when the catalog is rebuilt, so the selected tab is kept. */
    public fun tab(title: String, icon: IconCompat, id: String = title, build: SectionsBuilder.() -> Unit) {
        tabs += CatalogTab(id, title, icon, SectionsBuilder().apply(build).build())
    }

    internal fun build() = Catalog(tabs.toList())
}

/** Collects the sections of a tab or page. */
@CatalogDsl
public class SectionsBuilder internal constructor() {
    private val sections = mutableListOf<CatalogSection>()

    /** Adds a section that shows artwork first. */
    public fun grid(
        title: String? = null,
        size: GridSize = GridSize.Medium,
        circular: Boolean = false,
        build: ItemsBuilder.() -> Unit,
    ) {
        sections += CatalogSection.Grid(title, ItemsBuilder().apply(build).build(), size, circular)
    }

    /** Adds a section that shows text first. */
    public fun rows(title: String? = null, build: ItemsBuilder.() -> Unit) {
        sections += CatalogSection.Rows(title, ItemsBuilder().apply(build).build())
    }

    internal fun build() = sections.toList()
}

/** Collects the items of a section. */
@CatalogDsl
public class ItemsBuilder internal constructor() {
    private val items = mutableListOf<CatalogItem>()

    /** Adds an item. With a [page] it opens that page, otherwise it plays. See [CatalogItem]. */
    public fun item(
        id: String,
        title: String,
        subtitle: String? = null,
        artwork: IconCompat? = null,
        progress: Float? = null,
        badge: CatalogBadge? = null,
        page: CatalogPage? = null,
    ) {
        items += CatalogItem(id, title, subtitle, artwork, progress, badge, page)
    }

    /** Adds an item that already exists. */
    public fun item(item: CatalogItem) {
        items += item
    }

    internal fun build() = items.toList()
}
