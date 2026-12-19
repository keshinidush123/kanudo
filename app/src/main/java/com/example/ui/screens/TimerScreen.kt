package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimerPresetEntity
import com.example.ui.LocalChronoStrings
import com.example.ui.RunningTimer
import com.example.ui.TimeFormatters
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    timers: List<RunningTimer>,
    presets: List<TimerPresetEntity>,
    onStartTimer: (durationSeconds: Int, label: String, savePreset: Boolean) -> Unit,
    onToggleTimer: (Int) -> Unit,
    onAddMinute: (Int) -> Unit,
    onResetTimer: (Int) -> Unit,
    onRemoveTimer: (Int) -> Unit,
    onDeletePreset: (TimerPresetEntity) -> Unit,
    showNewTimerSheet: Boolean,
    onDismissNewTimerSheet: () -> Unit,
    contentPadding: PaddingValues
) {
    val strings = LocalChronoStrings.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (timers.isNotEmpty()) {
            item(key = "active_timers_header") {
                Text(
                    text = strings.activeTimers,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                )
            }
            items(timers, key = { it.id }) { timer ->
                RunningTimerCard(
                    timer = timer,
                    onToggle = { onToggleTimer(timer.id) },
                    onAddMinute = { onAddMinute(timer.id) },
                    onReset = { onResetTimer(timer.id) },
                    onRemove = { onRemoveTimer(timer.id) }
                )
            }
        } else {
            item(key = "empty_timers") {
                EmptyStateCard(
                    icon = Icons.Outlined.HourglassEmpty,
                    title = strings.noActiveTimers,
                    subtitle = strings.noActiveTimersHint,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Quick Presets section
        if (presets.isNotEmpty()) {
            item(key = "presets_header") {
                Text(
                    text = strings.quickPresets,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(top = 12.dp)
                )
            }
            item(key = "presets_flow") {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    presets.forEach { preset ->
                        PresetChipCard(
                            preset = preset,
                            onStart = { onStartTimer(preset.durationSeconds, preset.label, false) },
                            onDelete = { onDeletePreset(preset) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }

    if (showNewTimerSheet) {
        NewTimerBottomSheet(
            onStart = { secs, label, savePreset ->
                onStartTimer(secs, label, savePreset)
                onDismissNewTimerSheet()
            },
            onDismiss = onDismissNewTimerSheet
        )
    }
}

@Composable
private fun RunningTimerCard(
    timer: RunningTimer,
    onToggle: () -> Unit,
    onAddMinute: () -> Unit,
    onReset: () -> Unit,
    onRemove: () -> Unit
) {
    val strings = LocalChronoStrings.current
    val targetProgress = if (timer.totalMillis > 0) {
        (timer.remainingMillis.toFloat() / timer.totalMillis.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(targetValue = targetProgress, label = "timer_progress")
    val ringColor = when {
        timer.isFinished -> MaterialTheme.colorScheme.error
        timer.isRunning -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (timer.isFinished) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .testTag("running_timer_card_${timer.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (timer.isFinished) "${timer.label} · ${strings.timerDone}" else timer.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (timer.isFinished) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 10.dp.toPx()
                    drawCircle(
                        color = trackColor,
                        style = Stroke(width = strokeWidth)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = TimeFormatters.formatTimerMillis(timer.remainingMillis),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (timer.isFinished) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = TimeFormatters.formatTimerMillis(timer.totalMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("timer_reset_${timer.id}")
                ) {
                    Icon(Icons.Outlined.Replay, contentDescription = strings.reset)
                }

                Button(
                    onClick = if (timer.isFinished) onReset else onToggle,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("timer_toggle_${timer.id}")
                ) {
                    Icon(
                        imageVector = when {
                            timer.isFinished -> Icons.Outlined.Replay
                            timer.isRunning -> Icons.Rounded.Pause
                            else -> Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            timer.isFinished -> strings.reset
                            timer.isRunning -> strings.pause
                            else -> strings.resume
                        }
                    )
                }

                FilledTonalButton(
                    onClick = onAddMinute,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("timer_plus1_${timer.id}")
                ) {
                    Text(strings.plusOneMin)
                }
            }
        }
    }
}

@Composable
private fun PresetChipCard(
    preset: TimerPresetEntity,
    onStart: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalChronoStrings.current
    Surface(
        onClick = onStart,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("preset_chip_${preset.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = TimeFormatters.formatTimerDuration(preset.durationSeconds),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = strings.delete,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewTimerBottomSheet(
    onStart: (durationSeconds: Int, label: String, savePreset: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalChronoStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputDigits by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var saveAsPreset by remember { mutableStateOf(false) }

    val padded = inputDigits.padStart(6, '0')
    val hours = padded.substring(0, 2).toInt()
    val minutes = padded.substring(2, 4).toInt()
    val seconds = padded.substring(4, 6).toInt()
    val totalSeconds = hours * 3600 + minutes * 60 + seconds

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = strings.addTimer,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Formatted HH:MM:SS display
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimeSegmentText(padded.substring(0, 2), strings.hoursShort, hours > 0)
                TimeSegmentText(padded.substring(2, 4), strings.minsShort, hours > 0 || minutes > 0)
                TimeSegmentText(padded.substring(4, 6), strings.secsShort, totalSeconds > 0)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tactile NumPad
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("00", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .size(width = 82.dp, height = 56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable {
                                        inputDigits = when (key) {
                                            "DEL" -> inputDigits.dropLast(1)
                                            else -> {
                                                val next = (inputDigits + key).trimStart('0')
                                                if (next.length <= 6) next else inputDigits
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (key == "DEL") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                placeholder = { Text(strings.timerLabelHint) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { saveAsPreset = !saveAsPreset }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = saveAsPreset, onCheckedChange = { saveAsPreset = it })
                Text(strings.saveAsPreset, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { onStart(totalSeconds, label, saveAsPreset) },
                enabled = totalSeconds > 0,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_custom_timer_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.start, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TimeSegmentText(value: String, unit: String, active: Boolean) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontFeatureSettings = "tnum"
            ),
            color = if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )
    }
}
