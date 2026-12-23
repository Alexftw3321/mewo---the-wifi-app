package com.example

import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.BackgroundStyle
import com.example.ui.theme.DialRingStyle
import com.example.widget.MewoWidgetActions
import com.example.widget.MewoWidgetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MewoWidgetTest {

    @Test
    fun widgetKindsHaveValidDefaultSizes() {
        assertTrue(MewoWidgetKind.Dial.defaultWidthDp >= 110)
        assertTrue(MewoWidgetKind.Dial.defaultHeightDp >= 110)
        assertTrue(MewoWidgetKind.StatusBar.defaultWidthDp >= 250)
        assertTrue(MewoWidgetKind.StatusBar.defaultHeightDp >= 48)
        assertTrue(MewoWidgetKind.Counter.defaultWidthDp >= 110)
        assertTrue(MewoWidgetKind.Counter.defaultHeightDp >= 48)
        assertTrue(MewoWidgetKind.TreatBowl.defaultWidthDp >= 180)
        assertTrue(MewoWidgetKind.TreatBowl.defaultHeightDp >= 64)
    }

    @Test
    fun widgetActionsAreDistinct() {
        assertNotEquals(MewoWidgetActions.ACTION_MEWO_TAP, MewoWidgetActions.ACTION_PING_OR_START)
        assertNotEquals(MewoWidgetActions.ACTION_MEWO_TAP, MewoWidgetActions.ACTION_FEED_TREAT)
        assertNotEquals(MewoWidgetActions.ACTION_PING_OR_START, MewoWidgetActions.ACTION_FEED_TREAT)
        assertTrue(MewoWidgetActions.ACTION_MEWO_TAP.startsWith("com.example.widget."))
        assertTrue(MewoWidgetActions.ACTION_PING_OR_START.startsWith("com.example.widget."))
        assertTrue(MewoWidgetActions.ACTION_FEED_TREAT.startsWith("com.example.widget."))
    }

    @Test
    fun themeOptionsAvailableForWidgets() {
        assertEquals(22, AccentColorPreset.entries.size)
        assertEquals(3, BackgroundStyle.entries.size)
        assertEquals(15, DialRingStyle.entries.size)
    }

    @Test
    fun widgetKindsHaveDistinctIdOffsets() {
        val offsets = listOf(
            MewoWidgetKind.Dial.idOffset,
            MewoWidgetKind.StatusBar.idOffset,
            MewoWidgetKind.Counter.idOffset,
            MewoWidgetKind.TreatBowl.idOffset
        )
        assertEquals(offsets.size, offsets.distinct().size)
    }
}
