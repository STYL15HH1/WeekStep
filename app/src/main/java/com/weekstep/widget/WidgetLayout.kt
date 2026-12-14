package com.weekstep.widget

enum class WidgetLayout { COMPACT, STANDARD, LARGE;
    companion object {
        fun choose(width: Float, height: Float, fontScale: Float = 1f): WidgetLayout {
            val scale = fontScale.coerceAtLeast(1f)
            return when {
                width >= 250 * scale && height >= 320 * scale -> LARGE
                width >= 200 * scale && height >= 180 * scale -> STANDARD
                else -> COMPACT
            }
        }
    }
}
