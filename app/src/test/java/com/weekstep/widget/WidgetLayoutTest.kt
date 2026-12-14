package com.weekstep.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLayoutTest {
    @Test fun bothDimensionsControlInformationHierarchy() {
        assertEquals(WidgetLayout.COMPACT, WidgetLayout.choose(140f, 72f))
        assertEquals(WidgetLayout.COMPACT, WidgetLayout.choose(400f, 80f))
        assertEquals(WidgetLayout.COMPACT, WidgetLayout.choose(150f, 500f))
        assertEquals(WidgetLayout.STANDARD, WidgetLayout.choose(240f, 180f))
        assertEquals(WidgetLayout.STANDARD, WidgetLayout.choose(500f, 200f))
        assertEquals(WidgetLayout.LARGE, WidgetLayout.choose(320f, 400f))
    }
    @Test fun enlargedFontsReduceInformationBeforeItClips() {
        assertEquals(WidgetLayout.STANDARD, WidgetLayout.choose(400f, 400f, 1.5f))
        assertEquals(WidgetLayout.COMPACT, WidgetLayout.choose(240f, 180f, 1.5f))
    }
}
