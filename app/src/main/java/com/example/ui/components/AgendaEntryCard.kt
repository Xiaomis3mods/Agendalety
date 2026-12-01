package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AgendaDate
import com.example.model.AgendaEntry
import com.example.model.EntryCategory
import com.example.model.EntryType
import com.example.model.formatReminderLabel
import com.example.model.formatTimeMinutes
import com.example.ui.theme.DeadlineAmber
import com.example.ui.theme.HearingAlertRed

@Composable
fun AgendaEntryCard(
    entry: AgendaEntry,
    onToggleCompleted: (AgendaEntry) -> Unit,
    onClick: (AgendaEntry) -> Unit,
    onDelete: (AgendaEntry) -> Unit,
    showDateBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val today = remember { AgendaDate.today() }
    var menuExpanded by remember { mutableStateOf(false) }

    val cardAlpha by animateFloatAsState(
        targetValue = if (entry.completed) 0.72f else 1f,
        animationSpec = tween(220),
        label = "EntryAlpha"
    )

    val isHearing = entry.entryType == EntryType.AUDIENCIA
    val isDeadline = entry.entryType == EntryType.PLAZO_LEGAL

    val borderColor by animateColorAsState(
        targetValue = when {
            entry.completed -> MaterialTheme.colorScheme.outlineVariant
            isHearing || entry.urgent -> HearingAlertRed.copy(alpha = 0.45f)
            isDeadline -> DeadlineAmber.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(200),
        label = "CardBorder"
    )

    val trailingCategoryIcon: ImageVector = when {
        entry.category == EntryCategory.PERSONAL -> Icons.Outlined.Person
        entry.entryType == EntryType.AUDIENCIA -> Icons.Outlined.Gavel
        entry.entryType == EntryType.PLAZO_LEGAL -> Icons.Outlined.Schedule
        entry.entryType == EntryType.EXPEDIENTE -> Icons.Outlined.FolderOpen
        entry.entryType == EntryType.REUNION -> Icons.Outlined.Groups
        else -> Icons.Outlined.Work
    }

    val iconTint: Color = when {
        isHearing || entry.urgent -> HearingAlertRed
        isDeadline -> DeadlineAmber
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick(entry) }
            .testTag("entry_card_${entry.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular Checkmark matching Image 1
            val checkBg by animateColorAsState(
                targetValue = if (entry.completed) MaterialTheme.colorScheme.primary else Color.Transparent,
                animationSpec = tween(180),
                label = "CheckBg"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(checkBg)
                    .border(
                        width = 1.6.dp,
                        color = if (entry.completed) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        shape = CircleShape
                    )
                    .clickable { onToggleCompleted(entry) }
                    .testTag("entry_checkbox_${entry.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (entry.completed) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Marcar como pendiente",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (entry.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                val dateLabel = when {
                    entry.date == today -> "Hoy"
                    showDateBadge || entry.date != today -> entry.date.formatSpanishShort()
                    else -> ""
                }
                val categoryShort = if (entry.category == EntryCategory.PERSONAL) "Personal" else "Trabajo"
                val timePart = if (entry.timeMinutes >= 0) formatTimeMinutes(entry.timeMinutes) else null
                val subtitle = buildList {
                    if (dateLabel.isNotBlank()) add(dateLabel)
                    add(if (entry.category == EntryCategory.TRABAJO && entry.entryType != EntryType.TAREA) entry.entryType.label else categoryShort)
                    if (timePart != null) add(timePart)
                    if (entry.caseNumber.isNotBlank()) add("Exp. ${entry.caseNumber}")
                    if (entry.legalSubject.isNotBlank()) add(entry.legalSubject)
                }.joinToString(" • ")

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (entry.clientName.isNotBlank() || entry.clientPhone.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    val clientText = buildString {
                        append("Cliente: ")
                        append(entry.clientName.ifBlank { "Sin nombre" })
                        if (entry.clientPhone.isNotBlank()) append(" • ${entry.clientPhone}")
                    }
                    Text(
                        text = clientText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!entry.completed && (entry.reminderMinutesBefore >= 0 || entry.courtOrLocation.isNotBlank())) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (entry.reminderMinutesBefore >= 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formatReminderLabel(entry.reminderMinutesBefore),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = iconTint,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        if (entry.courtOrLocation.isNotBlank()) {
                            Text(
                                text = entry.courtOrLocation,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (entry.completed) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = "Completada",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = trailingCategoryIcon,
                    contentDescription = entry.entryType.label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("entry_menu_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Opciones del registro",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onClick(entry)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (entry.completed) "Marcar pendiente" else "Marcar completada") },
                            leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onToggleCompleted(entry)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar") },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDelete(entry)
                            },
                            modifier = Modifier.testTag("entry_delete_${entry.id}")
                        )
                    }
                }
            }
        }
    }
}
