package io.github.halilozel1903.carmedia

import androidx.car.app.CarContext
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.Badge
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.CarProgressBar
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridSection
import androidx.car.app.model.Header
import androidx.car.app.model.Row
import androidx.car.app.model.RowSection
import androidx.car.app.model.Section
import androidx.car.app.model.SectionedItemTemplate
import androidx.car.app.model.Tab
import androidx.car.app.model.TabContents
import androidx.car.app.model.TabTemplate
import androidx.car.app.model.Template

/** Turns the catalog into car templates. Use it when you write your own [androidx.car.app.Screen]. */
public class CatalogTemplates(
    private val carContext: CarContext,
    private val onItemClick: (CatalogItem) -> Unit,
) {
    /** The top level of the app. A catalog with a single tab is shown without a tab bar. */
    public fun catalog(catalog: Catalog, activeTab: String?, onTabSelected: (String) -> Unit): Template {
        val active = catalog.tab(activeTab)
        if (catalog.tabs.size == 1) return browse(active.sections, header(active.title, Action.APP_ICON))
        return TabTemplate.Builder(
            object : TabTemplate.TabCallback {
                override fun onTabSelected(tabContentId: String) = onTabSelected.invoke(tabContentId)
            },
        )
            .setHeaderAction(Action.APP_ICON)
            .apply {
                catalog.tabs.forEach { tab ->
                    addTab(
                        Tab.Builder()
                            .setContentId(tab.id)
                            .setTitle(tab.title)
                            .setIcon(CarIcon.Builder(tab.icon).build())
                            .build(),
                    )
                }
            }
            .setActiveTabContentId(active.id)
            .setTabContents(TabContents.Builder(browse(active.sections, header = null)).build())
            .build()
    }

    /** A page that was opened from an item, with a back button. */
    public fun page(page: CatalogPage): Template = browse(page.sections, header(page.title, Action.BACK))

    private fun header(title: String, start: Action) =
        Header.Builder().setTitle(title).setStartHeaderAction(start).build()

    private fun browse(sections: List<CatalogSection>, header: Header?): SectionedItemTemplate {
        val limit = carContext.getCarService(ConstraintManager::class.java)
            .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        return SectionedItemTemplate.Builder()
            .apply { if (header != null) setHeader(header) }
            .apply { sections.trimToLimit(limit).forEach { addSection(it.toCarSection()) } }
            // Every browsing screen needs a way back to what is playing.
            .addAction(Action.MEDIA_PLAYBACK)
            .build()
    }

    private fun CatalogSection.toCarSection(): Section<*> = when (this) {
        is CatalogSection.Grid -> {
            val builder = GridSection.Builder().setItemSize(size.toCarSize())
            if (circular) builder.setItemImageShape(GridSection.ITEM_IMAGE_SHAPE_CIRCLE)
            title?.let { builder.setTitle(it) }
            items.forEach { builder.addItem(it.toGridItem()) }
            builder.build()
        }
        is CatalogSection.Rows -> {
            val builder = RowSection.Builder()
            title?.let { builder.setTitle(it) }
            items.forEach { builder.addItem(it.toRow()) }
            builder.build()
        }
    }

    private fun CatalogItem.toGridItem(): GridItem {
        val image = artwork?.let { CarIcon.Builder(it).build() } ?: CarIcon.APP_ICON
        val mark = badge
        return GridItem.Builder()
            .setTitle(title)
            .apply { subtitle?.let(::setText) }
            .apply {
                if (mark == null) {
                    setImage(image, GridItem.IMAGE_TYPE_LARGE)
                } else {
                    setImage(image, GridItem.IMAGE_TYPE_LARGE, mark.toCarBadge())
                }
            }
            .apply { progress?.let { setProgressBar(CarProgressBar.Builder(it).build()) } }
            .setOnClickListener { onItemClick(this) }
            .build()
    }

    private fun CatalogItem.toRow(): Row = Row.Builder()
        // Rows have no badge, so say it in the text.
        .setTitle(if (badge == CatalogBadge.New) "$title \u2022" else title)
        .apply { subtitle?.let(::addText) }
        .apply { artwork?.let { setImage(CarIcon.Builder(it).build(), Row.IMAGE_TYPE_LARGE) } }
        .apply { progress?.let { setProgressBar(CarProgressBar.Builder(it).build()) } }
        .setBrowsable(page != null)
        .setOnClickListener { onItemClick(this) }
        .build()

    private fun CatalogBadge.toCarBadge(): Badge = when (this) {
        CatalogBadge.New -> Badge.Builder().setHasDot(true).setDotColor(CarColor.BLUE).build()
    }

    private fun GridSize.toCarSize(): Int = when (this) {
        GridSize.Small -> GridSection.ITEM_SIZE_SMALL
        GridSize.Medium -> GridSection.ITEM_SIZE_MEDIUM
        GridSize.Large -> GridSection.ITEM_SIZE_LARGE
        GridSize.ExtraLarge -> GridSection.ITEM_SIZE_EXTRA_LARGE
    }
}
