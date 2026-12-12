package com.example.pocketbudget.ui.screen.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Custom progress bar: grey track, filled part = spent / budget,
 * and a vertical line where the spending "should" be today (dayOfMonth / daysInMonth).
 */
@Composable
fun PaceBar(
    spentFraction: Float,
    paceFraction: Float,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainer
    val markerColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier.fillMaxWidth().height(22.dp)) {
        val barHeight = 14.dp.toPx()
        val top = (size.height - barHeight) / 2
        val radius = CornerRadius(barHeight / 2, barHeight / 2)

        // track
        drawRoundRect(trackColor, Offset(0f, top), Size(size.width, barHeight), radius)

        // fill (max 100%)
        val fillWidth = size.width * spentFraction.coerceIn(0f, 1f)
        if (fillWidth > 0f) {
            drawRoundRect(fillColor, Offset(0f, top), Size(fillWidth, barHeight), radius)
        }

        // pace marker: full height of the canvas, so it sticks out of the bar
        val x = size.width * paceFraction.coerceIn(0f, 1f)
        drawLine(
            color = markerColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 2.dp.toPx()
        )
    }
}
