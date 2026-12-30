package com.bahoz.voyager.presentation.components
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerPalette
import com.bahoz.voyager.core.theme.VoyagerTokens
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * ──────────────────────────────────────────────────────────────
 * VoyagerDatePickerDialog
 * Chic, luxury travel-grade calendar modal following Grand Vitesse.
 * Features European Monday-indexed grid, quick transit shortcuts,
 * relative day subtitles, and high-visibility Signal Orange accents.
 * ──────────────────────────────────────────────────────────────
 */
@Composable
fun VoyagerDatePickerDialog(
    initialDate: LocalDate = LocalDate.now(),
    minDate: LocalDate? = LocalDate.now(),
    onDateSelected: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit
) {
    val palette = LocalVoyagerPalette.current
    var selectedDate by remember { mutableStateOf(initialDate) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }

    val today = remember { LocalDate.now() }

    // Quick relative descriptor
    val daysFromToday = ChronoUnit.DAYS.between(today, selectedDate)
    val relativeDescriptor = when {
        daysFromToday == 0L -> stringResource(R.string.date_shortcut_today)
        daysFromToday == 1L -> stringResource(R.string.date_shortcut_tomorrow)
        daysFromToday == -1L -> stringResource(R.string.date_relative_yesterday)
        daysFromToday > 1L -> stringResource(R.string.date_relative_in_days, daysFromToday)
        else -> stringResource(R.string.date_relative_days_ago, kotlin.math.abs(daysFromToday))
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 380.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            color = palette.bg.elevated,
            border = BorderStroke(1.dp, palette.border.subtle),
            tonalElevation = 8.dp,
            shadowElevation = palette.shadow.cardElevation
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Eyebrow badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = palette.brand.c500,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.date_picker_header),
                        style = VoyagerTokens.Type.micro,
                        color = palette.brand.c500,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Hero Date Headline with Relative Subtitle
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault())),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.text.primary
                )
                Text(
                    text = relativeDescriptor,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.brand.c500,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Shortcut Chips Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickDateChip(
                        label = stringResource(R.string.date_shortcut_today),
                        isSelected = selectedDate == today,
                        onClick = {
                            selectedDate = today
                            currentMonth = YearMonth.from(today)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickDateChip(
                        label = stringResource(R.string.date_shortcut_tomorrow),
                        isSelected = selectedDate == today.plusDays(1),
                        onClick = {
                            val target = today.plusDays(1)
                            selectedDate = target
                            currentMonth = YearMonth.from(target)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickDateChip(
                        label = stringResource(R.string.date_shortcut_plus_2),
                        isSelected = selectedDate == today.plusDays(2),
                        onClick = {
                            val target = today.plusDays(2)
                            selectedDate = target
                            currentMonth = YearMonth.from(target)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickDateChip(
                        label = stringResource(R.string.date_shortcut_next_week),
                        isSelected = selectedDate == today.plusWeeks(1),
                        onClick = {
                            val target = today.plusWeeks(1)
                            selectedDate = target
                            currentMonth = YearMonth.from(target)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Month Navigation Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = palette.bg.base.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canGoBack = minDate == null || currentMonth.isAfter(YearMonth.from(minDate))
                    IconButton(
                        onClick = { currentMonth = currentMonth.minusMonths(1) },
                        enabled = canGoBack,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.date_prev_month),
                            tint = if (canGoBack) palette.text.primary else palette.text.tertiary.copy(alpha = 0.3f)
                        )
                    }

                    Text(
                        text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.text.primary
                    )

                    IconButton(
                        onClick = { currentMonth = currentMonth.plusMonths(1) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.date_next_month),
                            tint = palette.text.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Weekday Headers (Mon - Sun, European standard)
                Row(modifier = Modifier.fillMaxWidth()) {
                    val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
                    weekdays.forEach { day ->
                        Text(
                            text = day,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.text.tertiary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Calendar Grid
                val firstOfMonth = currentMonth.atDay(1)
                val dayOfWeekOffset = (firstOfMonth.dayOfWeek.value - 1) // Monday = 0, Sunday = 6
                val daysInMonth = currentMonth.lengthOfMonth()
                val totalSlots = dayOfWeekOffset + daysInMonth
                val totalRows = (totalSlots + 6) / 7

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (row in 0 until totalRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (col in 0..6) {
                                val slotIndex = row * 7 + col
                                val dayNum = slotIndex - dayOfWeekOffset + 1

                                if (dayNum in 1..daysInMonth) {
                                    val date = currentMonth.atDay(dayNum)
                                    val isSelected = date == selectedDate
                                    val isCurrentDay = date == today
                                    val isPast = minDate != null && date.isBefore(minDate)

                                    val bgColor = when {
                                        isSelected -> palette.brand.c500
                                        isCurrentDay -> palette.brand.c500.copy(alpha = 0.12f)
                                        else -> Color.Transparent
                                    }
                                    val textColor = when {
                                        isSelected -> Color.White
                                        isPast -> palette.text.tertiary.copy(alpha = 0.3f)
                                        isCurrentDay -> palette.brand.c500
                                        else -> palette.text.primary
                                    }
                                    val borderStroke = when {
                                        isCurrentDay && !isSelected -> BorderStroke(1.dp, palette.brand.c500.copy(alpha = 0.6f))
                                        else -> null
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(bgColor)
                                            .then(if (borderStroke != null) Modifier.border(borderStroke, CircleShape) else Modifier)
                                            .clickable(enabled = !isPast) {
                                                selectedDate = date
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected || isCurrentDay) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = textColor
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = palette.text.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    VoyagerButton(
                        label = stringResource(R.string.date_picker_confirm),
                        variant = VoyagerButtonVariant.COMPACT,
                        modifier = Modifier.weight(1.5f),
                        onClick = {
                            onDateSelected(selectedDate)
                            onDismissRequest()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVoyagerPalette.current
    val bgColor = if (isSelected) palette.brand.c500.copy(alpha = 0.16f) else palette.bg.base.copy(alpha = 0.6f)
    val borderColor = if (isSelected) palette.brand.c500 else palette.border.subtle
    val textColor = if (isSelected) palette.brand.c500 else palette.text.secondary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1
        )
    }
}
