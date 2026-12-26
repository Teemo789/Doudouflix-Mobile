package com.doudouflix.mobile.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

@Composable
fun HotReloadProbeLabel() {
    Text(
        text = "Hot Reload LIVE ✓ — sauvegarde = mise à jour instantanée",
        color = Color(0xFF86EFAC),
        fontSize = 11.sp,
    )
}
