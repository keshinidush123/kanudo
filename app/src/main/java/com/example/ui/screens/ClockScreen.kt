package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChronoSettings
import com.example.data.CityZoneOption
import com.example.data.ClockStyle
import com.example.data.OfflineTimeZones
import com.example.data.WorldCityEntity
import com.example.ui.LocalChronoStrings
import com.example.ui.TimeFormatters
import com.example.ui.components.AnalogClockDial
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun ClockScreen(
    nowMillis: Long,
    settings: ChronoSettings,
    worldCities: List<WorldCityEntity>,
    onStyleChange: (ClockStyle) -> Unit,
    onAddCity: (CityZoneOption) -> Unit,
    onDeleteCity: (WorldCityEntity) -> Unit,
    onOpenBedside: () -> Unit,
    onOpenStudio: () -> Unit = {},
    contentPadding: PaddingValues,
    showAddCitySheet: Boolean,
    onDismissAddCitySheet: () -> Unit,
    onOpenAddCitySheet: () -> Unit
) {
    val strings = LocalChronoStrings.current
    val localCal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val localHour = localCal.get(Calendar.HOUR_OF_DAY)
    val localMin = localCal.get(Calendar.MINUTE)
    val localSec = localCal.get(Calendar.SECOND)
    val (formattedTime, amPm) = TimeFormatters.formatHourMinute(localHour, localMin, settings.is24Hour)
    val tzShort = remember(nowMillis) { TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero clock section
        item(key = "hero_clock") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.width(196.dp)
                    ) {
                        SegmentedButton(
                            selected = settings.clockStyle == ClockStyle.ANALOG,
                            onClick = { onStyleChange(ClockStyle.ANALOG) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("clock_style_analog_button")
                        ) {
                            Text(strings.clockStyleAnalog, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        SegmentedButton(
                            selected = settings.clockStyle == ClockStyle.DIGITAL,
                            onClick = { onStyleChange(ClockStyle.DIGITAL) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("clock_style_digital_button")
                        ) {
                            Text(strings.clockStyleDigital, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }

                    Surface(
                        onClick = onOpenBedside,
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.testTag("open_bedside_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bedtime,
                                contentDescription = strings.bedsideMode,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.bedsideMode,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedContent(
                    targetState = settings.clockStyle,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "clock_style_transition"
                ) { style ->
                    if (style == ClockStyle.ANALOG) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnalogClockDial(
                                nowMillis = nowMillis,
                                showSeconds = settings.showSeconds,
                                modifier = Modifier
                                    .widthIn(max = 264.dp)
                                    .padding(horizontal = 8.dp)
                                    .clickable { onStyleChange(ClockStyle.DIGITAL) }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (settings.showSeconds) {
                                    Text(
                                        text = String.format(Locale.US, ":%02d", localSec),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 4.dp, bottom = 5.dp)
                                    )
                                }
                                if (amPm.isNotEmpty()) {
                                    Text(
                                        text = amPm,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 8.dp, bottom = 7.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(32.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStyleChange(ClockStyle.ANALOG) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 42.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontSize = 68.sp,
                                            lineHeight = 72.sp,
                                            letterSpacing = (-2.5).sp
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Column(
                                        modifier = Modifier.padding(start = 8.dp, bottom = 10.dp),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        if (amPm.isNotEmpty()) {
                                            Text(
                                                text = amPm,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (settings.showSeconds) {
                                            Text(
                                                text = String.format(Locale.US, "%02d", localSec),
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Text(
                        text = "${TimeFormatters.formatFullDate(nowMillis)}  ·  $tzShort",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    onClick = onOpenStudio,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_studio_banner_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.studioTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${strings.depthEffectLabel} · ${strings.addToHomeWidget} · ${strings.setLockHomeWallpaper}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // World cities header
        item(key = "world_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.worldCities,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    onClick = onOpenAddCitySheet,
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("add_city_chip_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.addCity,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.addCity,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        if (worldCities.isEmpty()) {
            item(key = "empty_cities") {
                EmptyStateCard(
                    icon = Icons.Outlined.Public,
                    title = strings.noCitiesTitle,
                    subtitle = strings.noCitiesSubtitle
                )
            }
        } else {
            items(worldCities, key = { it.id }) { city ->
                WorldCityCard(
                    city = city,
                    nowMillis = nowMillis,
                    is24Hour = settings.is24Hour,
                    onDelete = { onDeleteCity(city) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showAddCitySheet) {
        AddCityBottomSheet(
            existingCities = worldCities,
            onSelect = {
                onAddCity(it)
                onDismissAddCitySheet()
            },
            onDismiss = onDismissAddCitySheet
        )
    }
}

@Composable
private fun WorldCityCard(
    city: WorldCityEntity,
    nowMillis: Long,
    is24Hour: Boolean,
    onDelete: () -> Unit
) {
    val strings = LocalChronoStrings.current
    val tz = remember(city.timeZoneId) { TimeZone.getTimeZone(city.timeZoneId) }
    val cal = remember(nowMillis, city.timeZoneId) { Calendar.getInstance(tz).apply { timeInMillis = nowMillis } }
    val (timeText, amPm) = TimeFormatters.formatHourMinute(
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE),
        is24Hour
    )
    val dayText = TimeFormatters.formatRelativeDay(city.timeZoneId, nowMillis, strings)
    val diffText = TimeFormatters.formatZoneOffsetDiff(city.timeZoneId, nowMillis, strings)
    val isDay = TimeFormatters.isDaytimeInZone(city.timeZoneId, nowMillis)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .testTag("world_city_card_${city.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDay) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDay) Icons.Outlined.LightMode else Icons.Outlined.NightsStay,
                    contentDescription = if (isDay) "Daytime" else "Nighttime",
                    tint = if (isDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = city.cityName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dayText · $diffText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (amPm.isNotEmpty()) {
                    Text(
                        text = amPm,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .testTag("delete_city_button_${city.id}")
                    .semantics { contentDescription = "Remove ${city.cityName}" }
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = strings.delete,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCityBottomSheet(
    existingCities: List<WorldCityEntity>,
    onSelect: (CityZoneOption) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalChronoStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val existingKeys = remember(existingCities) {
        existingCities.map { "${it.cityName}|${it.timeZoneId}" }.toSet()
    }
    val filtered = remember(query, existingKeys) {
        val q = query.trim().lowercase()
        OfflineTimeZones.cities.filter { opt ->
            "${opt.city}|${opt.timeZoneId}" !in existingKeys &&
                (q.isEmpty() || opt.city.lowercase().contains(q) ||
                    opt.country.lowercase().contains(q) ||
                    opt.timeZoneId.lowercase().contains(q))
        }
    }
    val now = System.currentTimeMillis()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = strings.addCity,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchCitiesHint) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("city_search_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { "${it.city}|${it.timeZoneId}" }) { option ->
                    val tz = TimeZone.getTimeZone(option.timeZoneId)
                    val offsetLabel = TimeFormatters.formatZoneOffsetDiff(option.timeZoneId, now, strings)
                    val shortTz = tz.getDisplayName(false, TimeZone.SHORT)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.city,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${option.country} · $shortTz",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = offsetLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BedsideClockOverlay(
    nowMillis: Long,
    settings: ChronoSettings,
    onBrightnessChange: (Float) -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }
    val strings = LocalChronoStrings.current
    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val (timeText, amPm) = TimeFormatters.formatHourMinute(
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE),
        settings.is24Hour
    )
    val sec = cal.get(Calendar.SECOND)
    val ambientAmber = Color(0xFFFF9F1C)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onExit() }
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 24.dp)
                .testTag("close_bedside_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = strings.close,
                tint = ambientAmber.copy(alpha = 0.7f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(settings.bedsideBrightness)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 86.sp,
                    lineHeight = 92.sp,
                    letterSpacing = (-3).sp
                ),
                color = ambientAmber
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (amPm.isNotEmpty()) {
                    Text(
                        text = amPm,
                        style = MaterialTheme.typography.titleLarge,
                        color = ambientAmber.copy(alpha = 0.78f)
                    )
                }
                if (settings.showSeconds) {
                    Text(
                        text = String.format(Locale.US, "%02d", sec),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = ambientAmber.copy(alpha = 0.65f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = TimeFormatters.formatFullDate(nowMillis),
                style = MaterialTheme.typography.titleMedium,
                color = ambientAmber.copy(alpha = 0.65f)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 320.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${strings.brightness}  ${(settings.bedsideBrightness * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = ambientAmber.copy(alpha = 0.55f)
            )
            Slider(
                value = settings.bedsideBrightness,
                onValueChange = onBrightnessChange,
                valueRange = 0.15f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = ambientAmber,
                    activeTrackColor = ambientAmber.copy(alpha = 0.7f),
                    inactiveTrackColor = ambientAmber.copy(alpha = 0.2f)
                )
            )
            Text(
                text = strings.tapToExitBedside,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.35f)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
