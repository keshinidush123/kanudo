package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalChronoColors
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnalogClockDial(
    nowMillis: Long,
    modifier: Modifier = Modifier,
    timeZone: TimeZone = TimeZone.getDefault(),
    showSeconds: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val extended = LocalChronoColors.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceHighlight = MaterialTheme.colorScheme.surfaceContainer
    val handColor = MaterialTheme.colorScheme.onSurface
    val majorTickColor = extended.dialTickMajor
    val minorTickColor = extended.dialTickMinor
    val ringColor = extended.dialRing

    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
    val seconds = cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f
    val minutes = cal.get(Calendar.MINUTE) + seconds / 60f
    val hours = (cal.get(Calendar.HOUR) % 12) + minutes / 60f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Subtle radial face depth
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(surfaceHighlight, surfaceColor),
                center = Offset(center.x - radius * 0.18f, center.y - radius * 0.22f),
                radius = radius * 1.15f
            ),
            radius = radius * 0.96f,
            center = center
        )

        // Outer machined bezel ring
        drawCircle(
            color = ringColor,
            radius = radius * 0.96f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        // Inner subtle guide ring
        drawCircle(
            color = ringColor.copy(alpha = 0.35f),
            radius = radius * 0.72f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        // 60 precision tick marks
        for (i in 0 until 60) {
            val isHour = i % 5 == 0
            val isCardinal = i % 15 == 0
            val angleRad = (i * 6.0 - 90.0) * PI / 180.0
            val outerR = radius * 0.90f
            val innerR = when {
                isCardinal -> radius * 0.76f
                isHour -> radius * 0.80f
                else -> radius * 0.855f
            }
            val strokeW = when {
                isCardinal -> 3.6.dp.toPx()
                isHour -> 2.4.dp.toPx()
                else -> 1.1.dp.toPx()
            }
            val tickColor = if (isHour) majorTickColor else minorTickColor
            drawLine(
                color = tickColor,
                start = Offset(
                    x = center.x + (innerR * cos(angleRad)).toFloat(),
                    y = center.y + (innerR * sin(angleRad)).toFloat()
                ),
                end = Offset(
                    x = center.x + (outerR * cos(angleRad)).toFloat(),
                    y = center.y + (outerR * sin(angleRad)).toFloat()
                ),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }

        // Hour hand
        val hourAngle = (hours * 30.0 - 90.0) * PI / 180.0
        drawLine(
            color = handColor,
            start = Offset(
                x = center.x - (radius * 0.12f * cos(hourAngle)).toFloat(),
                y = center.y - (radius * 0.12f * sin(hourAngle)).toFloat()
            ),
            end = Offset(
                x = center.x + (radius * 0.48f * cos(hourAngle)).toFloat(),
                y = center.y + (radius * 0.48f * sin(hourAngle)).toFloat()
            ),
            strokeWidth = 6.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Minute hand
        val minuteAngle = (minutes * 6.0 - 90.0) * PI / 180.0
        drawLine(
            color = handColor,
            start = Offset(
                x = center.x - (radius * 0.15f * cos(minuteAngle)).toFloat(),
                y = center.y - (radius * 0.15f * sin(minuteAngle)).toFloat()
            ),
            end = Offset(
                x = center.x + (radius * 0.69f * cos(minuteAngle)).toFloat(),
                y = center.y + (radius * 0.69f * sin(minuteAngle)).toFloat()
            ),
            strokeWidth = 4.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Sweeping luminous second hand
        if (showSeconds) {
            val secAngle = (seconds * 6.0 - 90.0) * PI / 180.0
            drawLine(
                color = accentColor,
                start = Offset(
                    x = center.x - (radius * 0.20f * cos(secAngle)).toFloat(),
                    y = center.y - (radius * 0.20f * sin(secAngle)).toFloat()
                ),
                end = Offset(
                    x = center.x + (radius * 0.78f * cos(secAngle)).toFloat(),
                    y = center.y + (radius * 0.78f * sin(secAngle)).toFloat()
                ),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Counterweight ring dot near tail
            drawCircle(
                color = accentColor,
                radius = 3.5.dp.toPx(),
                center = Offset(
                    x = center.x - (radius * 0.16f * cos(secAngle)).toFloat(),
                    y = center.y - (radius * 0.16f * sin(secAngle)).toFloat()
                )
            )
        }

        // Center jewel pin
        drawCircle(
            color = accentColor,
            radius = 7.dp.toPx(),
            center = center
        )
        drawCircle(
            color = surfaceColor,
            radius = 2.8.dp.toPx(),
            center = center
        )
    }
}
