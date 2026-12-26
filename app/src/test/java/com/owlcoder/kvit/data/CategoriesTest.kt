package com.owlcoder.kvit.data

import com.owlcoder.kvit.R
import org.junit.Assert.assertEquals
import org.junit.Test

/** Characterization tests for [Categories]. */
class CategoriesTest {

    @Test
    fun keys_areStableAndEndWithOther() {
        assertEquals(
            listOf("entertainment", "music", "work", "health", "software", "other"),
            Categories.KEYS,
        )
        assertEquals(Categories.OTHER, Categories.KEYS.last())
    }

    @Test
    fun normalize_knownKeys_areUnchanged() {
        Categories.KEYS.forEach { assertEquals(it, Categories.normalize(it)) }
    }

    @Test
    fun normalize_trimsAndLowercases() {
        assertEquals("music", Categories.normalize("  Music "))
        assertEquals("software", Categories.normalize("SOFTWARE"))
    }

    @Test
    fun normalize_legacySerbianLabels() {
        assertEquals("entertainment", Categories.normalize("zabava"))
        assertEquals("music", Categories.normalize("Muzika"))
        assertEquals("work", Categories.normalize("posao"))
        assertEquals("health", Categories.normalize("zdravlje"))
        assertEquals("software", Categories.normalize("softver"))
    }

    @Test
    fun normalize_unknownOrEmpty_isOther() {
        assertEquals(Categories.OTHER, Categories.normalize("gaming"))
        assertEquals(Categories.OTHER, Categories.normalize(""))
        assertEquals(Categories.OTHER, Categories.normalize("   "))
    }

    @Test
    fun labelRes_followsNormalize() {
        assertEquals(R.string.cat_entertainment, Categories.labelRes("zabava"))
        assertEquals(R.string.cat_music, Categories.labelRes("music"))
        assertEquals(R.string.cat_other, Categories.labelRes("unknown"))
    }

    @Test
    fun colorFor_followsNormalize() {
        assertEquals(Categories.colorFor("entertainment"), Categories.colorFor("Zabava"))
        assertEquals(Categories.colorFor(Categories.OTHER), Categories.colorFor("unknown"))
    }
}
