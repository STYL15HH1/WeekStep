package com.weekstep.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable fun SportPanel(modifier: Modifier = Modifier, padding: androidx.compose.ui.unit.Dp = 18.dp, spacing: androidx.compose.ui.unit.Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFF182128), Color(0xFF0F161B))))
            .padding(padding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}
