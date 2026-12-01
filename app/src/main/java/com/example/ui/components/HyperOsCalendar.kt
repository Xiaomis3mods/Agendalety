package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AgendaDate
import com.example.ui.theme.HearingAlertRed
import com.example.ui.theme.LegalHeaderNavyDark
import com.example.ui.viewmodel.DayIndicatorSummary

private val WEEKDAY_LABELS = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

@Composable
fun HyperOsCalendar(
    selectedDate: AgendaDate,
    visibleMonth: AgendaDate,
    isMonthExpanded: Boolean,
    dayIndicators: Map<Long, DayIndicatorSummary>,
    onSelectDate: (AgendaDate) -> Unit,
    onNavigateMonth: (Int) -> Unit,
    onNavigateWeek: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { AgendaDate.today() }
    var slideDirection by remember { mutableIntStateOf(1) }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .pointerInput(isMonthExpanded) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulated = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                        onDragEnd = {
                            if (dragAccumulated > 75f) {
                                slideDirection = -1
                                if (isMonthExpanded) onNavigateMonth(-1) else onNavigateWeek(-1)
                            } else if (dragAccumulated < -75f) {
                                slideDirection = 1
                                if (isMonthExpanded) onNavigateMonth(1) else onNavigateWeek(1)
                            }
                            dragAccumulated = 0f
                        }
                    )
                }
        ) {
            // Centered Month Header matching Reference UI (< Diciembre 2026 >) + compact Hoy & Mes/Sem
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        slideDirection = -1
                        if (isMonthExpanded) onNavigateMonth(-1) else onNavigateWeek(-1)
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("calendar_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Mes o semana anterior",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = visibleMonth.monthYearLabel(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    AnimatedVisibility(
                        visible = selectedDate != today ||
                            visibleMonth.year != today.year ||
                            visibleMonth.month != today.month,
                        enter = fadeIn() + scaleIn(initialScale = 0.85f),
                        exit = fadeOut() + scaleOut(targetScale = 0.85f)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onJumpToToday)
                                .testTag("calendar_today_pill"),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Hoy",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleExpanded)
                            .testTag("calendar_mode_toggle"),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Icon(
                            imageVector = if (isMonthExpanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = if (isMonthExpanded) "Contraer a semana" else "Expandir a mes",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            slideDirection = 1
                            if (isMonthExpanded) onNavigateMonth(1) else onNavigateWeek(1)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("calendar_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Mes o semana siguiente",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val nonWorkingColBg = if (isDarkSurface) {
                Color(0xFFF87171).copy(alpha = 0.11f)
            } else {
                HearingAlertRed.copy(alpha = 0.065f)
            }
            val nonWorkingHeaderText = if (isDarkSurface) {
                Color(0xFFFCA5A5).copy(alpha = 0.9f)
            } else {
                HearingAlertRed.copy(alpha = 0.78f)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Weekday Header Row (Lun Mar Mié Jue Vie Sáb Dom) with Vie-Dom marked inhábiles
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_LABELS.forEachIndexed { index, label ->
                    val isNonWorkingCol = index >= 4
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(if (isNonWorkingCol) nonWorkingColBg else Color.Transparent)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isNonWorkingCol) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isNonWorkingCol) nonWorkingHeaderText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val animationKey = if (isMonthExpanded) {
                "M-${visibleMonth.year}-${visibleMonth.month}"
            } else {
                val weekStart = selectedDate.plusDays(-(selectedDate.dayOfWeekMondayFirst() - 1).toLong())
                "W-${weekStart.epochDay}"
            }

            AnimatedContent(
                targetState = Pair(isMonthExpanded, animationKey),
                transitionSpec = {
                    val enter = slideInHorizontally(
                        animationSpec = tween(240),
                        initialOffsetX = { fullWidth -> slideDirection * (fullWidth / 4) }
                    ) + fadeIn(animationSpec = tween(200))
                    val exit = slideOutHorizontally(
                        animationSpec = tween(200),
                        targetOffsetX = { fullWidth -> -slideDirection * (fullWidth / 4) }
                    ) + fadeOut(animationSpec = tween(160))
                    enter togetherWith exit
                },
                label = "HyperOsCalendarGridTransition"
            ) { (monthMode, _) ->
                if (monthMode) {
                    val monthCells = remember(visibleMonth.year, visibleMonth.month) {
                        buildMonthGrid(visibleMonth)
                    }
                    val weeks = remember(monthCells) { monthCells.chunked(7) }
                    Column {
                        weeks.forEachIndexed { weekIndex, week ->
                            val isLastWeek = weekIndex == weeks.lastIndex
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                week.forEach { cell ->
                                    HyperOsDayCell(
                                        date = cell.date,
                                        isCurrentMonth = cell.isCurrentMonth,
                                        isSelected = cell.date == selectedDate,
                                        isToday = cell.date == today,
                                        isNonWorking = cell.date.isNonWorkingDay(fridayIsNonWorking = true),
                                        nonWorkingColBg = nonWorkingColBg,
                                        roundBottomColumn = isLastWeek,
                                        summary = dayIndicators[cell.date.epochDay],
                                        onClick = { onSelectDate(cell.date) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val weekDays = remember(selectedDate) {
                        val mondayOffset = (selectedDate.dayOfWeekMondayFirst() - 1).toLong()
                        val monday = selectedDate.plusDays(-mondayOffset)
                        (0L..6L).map { monday.plusDays(it) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { date ->
                            HyperOsDayCell(
                                date = date,
                                isCurrentMonth = true,
                                isSelected = date == selectedDate,
                                isToday = date == today,
                                isNonWorking = date.isNonWorkingDay(fridayIsNonWorking = true),
                                nonWorkingColBg = nonWorkingColBg,
                                roundBottomColumn = true,
                                summary = dayIndicators[date.epochDay],
                                onClick = { onSelectDate(date) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(nonWorkingColBg)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "Vie – Dom: días inhábiles (agendables)",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class MonthGridCell(
    val date: AgendaDate,
    val isCurrentMonth: Boolean
)

private fun buildMonthGrid(monthDate: AgendaDate): List<MonthGridCell> {
    val firstOfMonth = AgendaDate(monthDate.year, monthDate.month, 1)
    val leadingDays = firstOfMonth.dayOfWeekMondayFirst() - 1
    val daysInCurrent = AgendaDate.daysInMonth(monthDate.year, monthDate.month)
    val totalCells = if (leadingDays + daysInCurrent > 35) 42 else 35
    val gridStart = firstOfMonth.plusDays(-leadingDays.toLong())

    return (0 until totalCells).map { offset ->
        val d = gridStart.plusDays(offset.toLong())
        MonthGridCell(
            date = d,
            isCurrentMonth = d.year == monthDate.year && d.month == monthDate.month
        )
    }
}

@Composable
private fun HyperOsDayCell(
    date: AgendaDate,
    isCurrentMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    isNonWorking: Boolean,
    nonWorkingColBg: Color,
    roundBottomColumn: Boolean,
    summary: DayIndicatorSummary?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "DayCellScale"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.primaryContainer
            else -> Color.Transparent
        },
        animationSpec = tween(180),
        label = "DayCellBg"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onPrimary
            isToday -> MaterialTheme.colorScheme.primary
            isCurrentMonth -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
        animationSpec = tween(180),
        label = "DayCellText"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val columnShape = if (roundBottomColumn) {
        RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
    } else {
        RoundedCornerShape(0.dp)
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(columnShape)
            .background(if (isNonWorking) nonWorkingColBg else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 22.dp),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = when {
                    isSelected || isToday -> FontWeight.Bold
                    isCurrentMonth -> FontWeight.Medium
                    else -> FontWeight.Normal
                },
                color = textColor
            )
        }

        if (summary != null && summary.pendingCount > 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 1.dp)
            ) {
                if (summary.hasPriorityLegal) {
                    DayDot(
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else HearingAlertRed
                    )
                }
                if (summary.hasWork) {
                    DayDot(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                if (summary.hasPersonal) {
                    DayDot(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        } else {
                            LegalHeaderNavyDark
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DayDot(color: Color) {
    Box(
        modifier = Modifier
            .size(4.5.dp)
            .clip(CircleShape)
            .background(color)
    )
}
