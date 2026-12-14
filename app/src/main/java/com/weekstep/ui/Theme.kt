package com.weekstep.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Dark = darkColorScheme(
    primary = Color(0xFFFF790A), onPrimary = Color(0xFF201005),
    background = Color(0xFF080D10), onBackground = Color(0xFFF4F6F8),
    surface = Color(0xFF080D10), onSurface = Color(0xFFF4F6F8),
    surfaceVariant = Color(0xFF1B242C), onSurfaceVariant = Color(0xFFAFBAC8),
    surfaceContainer = Color(0xFF131B21), surfaceContainerLowest = Color(0xFF10171C),
    secondaryContainer = Color(0xFF392515), onSecondaryContainer = Color(0xFFFFB77B),
    outline = Color(0xFF65717E), outlineVariant = Color(0xFF29333D))

@Composable fun WeekStepTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Dark, shapes = Shapes(medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp), extraLarge = RoundedCornerShape(28.dp)), content = content)
}
