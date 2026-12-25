package io.github.halilozel1903.carmedia

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
class CatalogTest {
    private fun rows(title: String, count: Int) =
        CatalogSection.Rows(title, List(count) { CatalogItem("$title $it", "$title $it") })

    @Test
    fun `trimming shares the limit between sections`() {
        val trimmed = listOf(rows("a", 20), rows("b", 2), rows("c", 20)).trimToLimit(10)
        assertEquals(listOf(4, 2, 4), trimmed.map { it.items.size })
        assertEquals("a 0", trimmed.first().items.first().title)
    }

    @Test
    fun `sections that fit are untouched and empty ones are dropped`() {
        val sections = listOf(rows("a", 3), rows("empty", 0), rows("b", 1))
        assertEquals(listOf(sections[0], sections[2]), sections.trimToLimit(100))
        assertEquals(emptyList(), sections.trimToLimit(0))
    }

    @Test
    fun `the dsl keeps the order of tabs, sections and items`() {
        val catalog = catalog {
            tab("Home", testIcon()) {
                grid("Albums", size = GridSize.Large) { item("1", "One") }
                rows("Songs") {
                    item("2", "Two", progress = 0.5f)
                    item("3", "Three")
                }
            }
            tab("Library", testIcon(), id = "lib") { rows { item("4", "Four") } }
        }
        assertEquals(listOf("Home", "lib"), catalog.tabs.map { it.id })
        assertEquals(GridSize.Large, assertIs<CatalogSection.Grid>(catalog.tabs[0].sections[0]).size)
        assertEquals(listOf("Two", "Three"), catalog.tabs[0].sections[1].items.map { it.title })
    }

    @Test
    fun `mistakes fail early`() {
        assertFailsWith<IllegalArgumentException> { catalog { } }
        assertFailsWith<IllegalArgumentException> { catalog { repeat(5) { tab("$it", testIcon()) {} } } }
        assertFailsWith<IllegalArgumentException> { catalog { repeat(2) { tab("same", testIcon()) {} } } }
        assertFailsWith<IllegalArgumentException> { CatalogItem("1", "One", progress = 2f) }
        assertFailsWith<IllegalArgumentException> { CatalogItem("1", " ") }
    }
}
