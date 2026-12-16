package com.quicksilver.launcher

import com.quicksilver.launcher.data.FuzzyMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzyMatcherTest {

    @Test
    fun exactAndPrefixMatchesOutrankSubsequences() {
        val apps = listOf("Spotify", "Settings", "System UI", "Snapseed", "Super Notes")
        val ranked = FuzzyMatcher.filterAndRank(apps, "sp") { it }

        assertEquals("Spotify", ranked.first())
        assertTrue(ranked.contains("Snapseed"))
    }

    @Test
    fun acronymSubsequenceMatchesWordBoundaries() {
        val score = FuzzyMatcher.score("gm", "Google Maps")
        assertNotNull(score)
        assertTrue(score!! > 500)
    }

    @Test
    fun camelCaseAcronymMatches() {
        val apps = listOf("YouTube", "Yelp", "Yahoo Mail")
        val ranked = FuzzyMatcher.filterAndRank(apps, "yt") { it }

        assertEquals(listOf("YouTube"), ranked)
    }

    @Test
    fun nonMatchingQueryReturnsNull() {
        assertNull(FuzzyMatcher.score("zzz", "Calculator"))
    }

    @Test
    fun blankQueryPreservesOrder() {
        val apps = listOf("Calendar", "Camera", "Clock")
        assertEquals(apps, FuzzyMatcher.filterAndRank(apps, "   ") { it })
    }
}
