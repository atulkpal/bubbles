package com.ashwathai.bubbles

import com.ashwathai.bubbles.domain.model.Achievements
import com.ashwathai.bubbles.ui.text.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** V1.4_SPEC §2: every English string has a Hindi one, with the same placeholders. */
class StringsParityTest {

    private fun res(dir: String): File {
        val candidates = listOf("src/main/res/$dir/strings.xml", "app/src/main/res/$dir/strings.xml")
        return candidates.map(::File).first { it.exists() }
    }

    /** name -> list of texts (one for <string>, several for plurals/arrays). */
    private fun load(dir: String): Map<String, List<String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(res(dir))
        val out = mutableMapOf<String, List<String>>()
        val root = doc.documentElement.childNodes
        for (i in 0 until root.length) {
            val n = root.item(i) as? org.w3c.dom.Element ?: continue
            val items = n.getElementsByTagName("item")
            out[n.getAttribute("name")] = if (items.length == 0) listOf(n.textContent)
            else (0 until items.length).map { items.item(it).textContent }
        }
        return out
    }

    private fun placeholders(s: String) = Regex("%(\\d+\\$)?[ds]").findAll(s).map { it.value }.sorted().toList()

    @Test
    fun `Hindi has every English string`() {
        val en = load("values")
        val hi = load("values-hi")
        val missing = en.keys - hi.keys - setOf("app_name")
        assertTrue("missing in Hindi: $missing", missing.isEmpty())
        assertTrue("Hindi-only keys: ${hi.keys - en.keys}", (hi.keys - en.keys).isEmpty())
    }

    @Test
    fun `placeholders match between English and Hindi`() {
        val en = load("values")
        val hi = load("values-hi")
        for ((k, texts) in en) {
            val h = hi[k] ?: continue
            assertEquals("$k item count", texts.size, h.size)
            texts.zip(h).forEach { (e, x) -> assertEquals("$k placeholders", placeholders(e), placeholders(x)) }
        }
    }

    @Test
    fun `every achievement has a translation`() {
        val ids = Achievements.all.map { it.id }.toSet()
        assertEquals(ids, UiText.translatedAchievementIds)
    }
}
