package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.LocalChronoStrings
import com.example.ui.StopwatchState
import com.example.ui.TimeFormatters
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalChronoColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StopwatchScreen(
    state: StopwatchState,
    onToggle: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    contentPadding: PaddingValues
) {
    val strings = LocalChronoStrings.current
    val context = LocalContext.current
    val extendedColors = LocalChronoColors.current

    val fastestSplit = remember(state.laps) {
        if (state.laps.size >= 2) state.laps.minOfOrNull { it.splitMillis } else null
    }
    val slowestSplit = remember(state.laps) {
        if (state.laps.size >= 2) state.laps.maxOfOrNull { it.splitMillis } else null
    }

    val shareLaps = {
        val report = buildString {
            appendLine("Chrono Stopwatch")
            appendLine("Total: ${TimeFormatters.formatStopwatch(state.elapsedMillis)}")
            appendLine()
            state.laps.sortedBy { it.lapNumber }.forEach { lap ->
                appendLine(
                    "Lap ${lap.lapNumber}: ${TimeFormatters.formatStopwatch(lap.splitMillis)} " +
                        "(${TimeFormatters.formatStopwatch(lap.totalMillis)})"
                )
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, report)
        }
        context.startActivity(Intent.createChooser(intent, strings.shareLaps))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "stopwatch_dial") {
            val secProgress = ((state.elapsedMillis % 60_000L) / 60_000f)
            val accent = MaterialTheme.colorScheme.primary
            val ringColor = extendedColors.dialRing
            val tickMinor = extendedColors.dialTickMinor
            val tickMajor = extendedColors.dialTickMajor

            Box(
                modifier = Modifier
                    .widthIn(max = 264.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Base track
                    drawCircle(
                        color = ringColor.copy(alpha = 0.55f),
                        radius = radius * 0.92f,
                        center = center,
                        style = Stroke(width = 4.dp.toPx())
                    )

                    // Sweeping progress arc
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = secProgress * 360f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.92f),
                        size = androidx.compose.ui.geometry.Size(radius * 1.84f, radius * 1.84f),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Chronograph sub-ticks
                    for (i in 0 until 60) {
                        val isMajor = i % 5 == 0
                        val angleRad = (i * 6.0 - 90.0) * PI / 180.0
                        val outerR = radius * 0.84f
                        val innerR = if (isMajor) radius * 0.77f else radius * 0.81f
                        drawLine(
                            color = if (isMajor) tickMajor.copy(alpha = 0.7f) else tickMinor.copy(alpha = 0.5f),
                            start = Offset(
                                x = center.x + (innerR * cos(angleRad)).toFloat(),
                                y = center.y + (innerR * sin(angleRad)).toFloat()
                            ),
                            end = Offset(
                                x = center.x + (outerR * cos(angleRad)).toFloat(),
                                y = center.y + (outerR * sin(angleRad)).toFloat()
                            ),
                            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = TimeFormatters.formatStopwatch(state.elapsedMillis),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = if (state.elapsedMillis >= 3_600_000L) 29.sp else 36.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.elapsedMillis == 0L && !state.isRunning) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.stopwatchHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Control buttons
        item(key = "stopwatch_controls") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onReset,
                    enabled = state.elapsedMillis > 0L || state.laps.isNotEmpty(),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("stopwatch_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Replay,
                        contentDescription = strings.reset
                    )
                }

                Button(
                    onClick = onToggle,
                    shape = RoundedCornerShape(32.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRunning) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        contentColor = if (state.isRunning) MaterialTheme.colorScheme.onError
                        else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(64.dp)
                        .widthIn(min = 148.dp)
                        .testTag("stopwatch_toggle_button")
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isRunning) strings.pause else strings.start,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                FilledTonalIconButton(
                    onClick = onLap,
                    enabled = state.isRunning || state.elapsedMillis > 0L,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("stopwatch_lap_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = strings.lap
                    )
                }
            }
        }

        // Laps list
        if (state.laps.isNotEmpty()) {
            item(key = "laps_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.lapsTitle} (${state.laps.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(
                        onClick = shareLaps,
                        modifier = Modifier.testTag("share_laps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = strings.shareLaps,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item(key = "laps_table_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.lapCol, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(68.dp))
                            Text(strings.splitCol, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(strings.totalCol, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))
                        state.laps.forEachIndexed { idx, lap ->
                            val isFast = fastestSplit != null && lap.splitMillis == fastestSplit
                            val isSlow = slowestSplit != null && lap.splitMillis == slowestSplit && !isFast
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.width(92.dp)
                                ) {
                                    Text(
                                        text = "#${lap.lapNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isFast) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(extendedColors.fastestLap.copy(alpha = 0.16f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = strings.fastest,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extendedColors.fastestLap
                                            )
                                        }
                                    } else if (isSlow) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(extendedColors.slowestLap.copy(alpha = 0.16f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = strings.slowest,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extendedColors.slowestLap
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = TimeFormatters.formatStopwatch(lap.splitMillis),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 14.sp,
                                        color = when {
                                            isFast -> extendedColors.fastestLap
                                            isSlow -> extendedColors.slowestLap
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                )
                                Text(
                                    text = TimeFormatters.formatStopwatch(lap.totalMillis),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idx < state.laps.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(horizontal = 18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
