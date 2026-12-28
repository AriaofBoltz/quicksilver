package com.quicksilver.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.ui.components.AppGlyphCache
import com.quicksilver.launcher.ui.components.ChamferedShape
import com.quicksilver.launcher.ui.drawer.formatRowIndex
import com.quicksilver.launcher.ui.viewmodel.buildDrawerAppsState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerPerformanceHelpersTest {

    @Test
    fun chamferedShapeSupportsStructuralEquality() {
        val a = ChamferedShape(16.dp, 16.dp, 14.dp, 14.dp)
        val b = ChamferedShape(16.dp, 16.dp, 14.dp, 14.dp)
        val c = ChamferedShape(12.dp, 16.dp, 14.dp, 14.dp)

        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, c)
    }

    @Test
    fun formatRowIndexPadsTwoDigitsAndHandlesLargeIndices() {
        assertEquals("00.", formatRowIndex(0))
        assertEquals("01.", formatRowIndex(1))
        assertEquals("09.", formatRowIndex(9))
        assertEquals("10.", formatRowIndex(10))
        assertEquals("99.", formatRowIndex(99))
        assertEquals("100.", formatRowIndex(100))
        assertEquals("999.", formatRowIndex(999))
        assertEquals("1005.", formatRowIndex(1005))
    }

    @Test
    fun buildDrawerAppsStateHandlesEmptyInput() {
        val state = buildDrawerAppsState(emptyList())
        assertTrue(state.apps.isEmpty())
        assertTrue(state.availableLetters.isEmpty())
        assertTrue(state.letterIndexMap.isEmpty())
    }

    @Test
    fun themeSignatureDistinguishesModesAndThemeColors() {
        val accentA = Color(0xFF8AA8FF)
        val baseA = Color(0xFF131B4D)
        val accentB = Color(0xFFFFB838)

        val orig = AppGlyphCache.themeSignature(IconColorMode.ORIGINAL, accentA, baseA)
        val silver = AppGlyphCache.themeSignature(IconColorMode.SILVER, accentA, baseA)
        val themeA = AppGlyphCache.themeSignature(IconColorMode.THEME, accentA, baseA)
        val themeB = AppGlyphCache.themeSignature(IconColorMode.THEME, accentB, baseA)

        assertNotEquals(orig, silver)
        assertNotEquals(silver, themeA)
        assertNotEquals(themeA, themeB)
    }
}
