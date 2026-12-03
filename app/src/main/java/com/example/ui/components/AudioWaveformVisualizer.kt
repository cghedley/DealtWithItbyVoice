package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun AudioWaveformVisualizer(
    amplitudes: List<Float>,
    isRecording: Boolean,
    waveColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val width = size.width
            val height = size.height
            val barCount = 36
            val barWidth = 4.dp.toPx()
            val spacing = (width - (barCount * barWidth)) / (barCount + 1)

            val displayAmps = if (amplitudes.isEmpty()) {
                List(barCount) { 0.15f }
            } else {
                val padded = amplitudes.takeLast(barCount)
                if (padded.size < barCount) {
                    List(barCount - padded.size) { 0.15f } + padded
                } else {
                    padded
                }
            }

            for (i in 0 until barCount) {
                val amp = displayAmps.getOrElse(i) { 0.15f }
                val barHeight = (amp * (height - 12.dp.toPx())).coerceAtLeast(4.dp.toPx())
                val x = spacing + i * (barWidth + spacing)
                val y = (height - barHeight) / 2

                drawRoundRect(
                    color = if (isRecording) waveColor else waveColor.copy(alpha = 0.6f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}
