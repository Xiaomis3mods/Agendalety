package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.data.repository.CloudSyncStatus
import com.example.model.AgendaEntry
import com.example.model.DrawerFilter
import com.example.model.EntryCategory
import com.example.model.EntryType
import com.example.model.ThemeMode
import com.example.model.formatReminderLabel
import com.example.ui.theme.LegalHeaderNavyDark
import com.example.ui.theme.LegalHeaderNavyLight
import com.example.ui.theme.LegalNavyPrimary
import com.example.ui.theme.PersonalTealBlue
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgendaDrawerContent(
    user: FirebaseUser?,
    allEntries: List<AgendaEntry>,
    activeFilter: DrawerFilter,
    preferences: UserPreferences,
    syncStatus: CloudSyncStatus,
    isManualSyncing: Boolean,
    hasNotificationPermission: Boolean,
    onSelectFilter: (DrawerFilter) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSetDefaultHearingAlert: (Int) -> Unit,
    onSetDefaultWorkAlert: (Int) -> Unit,
    onSetDefaultPersonalAlert: (Int) -> Unit,
    onSyncNow: () -> Unit,
    onSwitchAccount: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBusinessDaysCalculator: () -> Unit,
    onSignOut: () -> Unit
) {
    var categoriesExpanded by remember { mutableStateOf(false) }
    var themeExpanded by remember { mutableStateOf(false) }
    var alertsExpanded by remember { mutableStateOf(false) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }

    ModalDrawerSheet(
        // Adapt the drawer to narrow phones while keeping a comfortable maximum
        // width on tablets and large-screen devices.
        modifier = Modifier
            .fillMaxWidth(0.88f)
            .widthIn(max = 360.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Centered Circular Navy Scales Emblem + Agenda + Msc. Leticia Blanco Borroto
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(LegalHeaderNavyDark, LegalHeaderNavyLight)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Balance,
                        contentDescription = "Balanza de la justicia",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(id = R.string.header_agenda),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(id = R.string.header_lawyer_name),
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }

            // Inicio & Calendario
            NavigationDrawerItem(
                label = { Text("Inicio y Calendario") },
                selected = activeFilter == DrawerFilter.SELECTED_DAY,
                onClick = { onSelectFilter(DrawerFilter.SELECTED_DAY) },
                icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("drawer_filter_SELECTED_DAY")
            )

            NavigationDrawerItem(
                label = { Text("Todas las pendientes") },
                selected = activeFilter == DrawerFilter.ALL_PENDING,
                onClick = { onSelectFilter(DrawerFilter.ALL_PENDING) },
                icon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                badge = {
                    Text(
                        text = allEntries.count { !it.completed }.toString(),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("drawer_filter_ALL_PENDING")
            )

            // Expandable Categorías (Eventos Personales / Eventos de Trabajo + Legal Types)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { categoriesExpanded = !categoriesExpanded }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Categorías",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (categoriesExpanded) {
                        Icons.Rounded.KeyboardArrowDown
                    } else {
                        Icons.Rounded.KeyboardArrowRight
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = categoriesExpanded) {
                Column(
                    modifier = Modifier.padding(start = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DrawerDotCategoryItem(
                        dotColor = PersonalTealBlue,
                        label = "Eventos Personales",
                        count = allEntries.count { !it.completed && it.category == EntryCategory.PERSONAL },
                        selected = activeFilter == DrawerFilter.PERSONAL,
                        onClick = { onSelectFilter(DrawerFilter.PERSONAL) },
                        modifier = Modifier.testTag("drawer_filter_PERSONAL")
                    )
                    DrawerDotCategoryItem(
                        dotColor = LegalHeaderNavyDark,
                        label = "Eventos de Trabajo",
                        count = allEntries.count { !it.completed && it.category == EntryCategory.TRABAJO },
                        selected = activeFilter == DrawerFilter.WORK,
                        onClick = { onSelectFilter(DrawerFilter.WORK) },
                        modifier = Modifier.testTag("drawer_filter_WORK")
                    )
                    DrawerIconSubItem(
                        icon = Icons.Outlined.Gavel,
                        label = "Audiencias Judiciales",
                        count = allEntries.count { !it.completed && it.entryType == EntryType.AUDIENCIA },
                        selected = activeFilter == DrawerFilter.HEARINGS,
                        onClick = { onSelectFilter(DrawerFilter.HEARINGS) },
                        modifier = Modifier.testTag("drawer_filter_HEARINGS")
                    )
                    DrawerIconSubItem(
                        icon = Icons.Outlined.Schedule,
                        label = "Plazos Legales",
                        count = allEntries.count { !it.completed && it.entryType == EntryType.PLAZO_LEGAL },
                        selected = activeFilter == DrawerFilter.DEADLINES,
                        onClick = { onSelectFilter(DrawerFilter.DEADLINES) },
                        modifier = Modifier.testTag("drawer_filter_DEADLINES")
                    )
                    DrawerIconSubItem(
                        icon = Icons.Outlined.FolderOpen,
                        label = "Expedientes",
                        count = allEntries.count { !it.completed && it.entryType == EntryType.EXPEDIENTE },
                        selected = activeFilter == DrawerFilter.CASE_FILES,
                        onClick = { onSelectFilter(DrawerFilter.CASE_FILES) },
                        modifier = Modifier.testTag("drawer_filter_CASE_FILES")
                    )
                    DrawerIconSubItem(
                        icon = Icons.Outlined.Groups,
                        label = "Reuniones",
                        count = allEntries.count { !it.completed && it.entryType == EntryType.REUNION },
                        selected = activeFilter == DrawerFilter.MEETINGS,
                        onClick = { onSelectFilter(DrawerFilter.MEETINGS) },
                        modifier = Modifier.testTag("drawer_filter_MEETINGS")
                    )
                    DrawerIconSubItem(
                        icon = Icons.Outlined.CheckCircleOutline,
                        label = "Completadas",
                        count = allEntries.count { it.completed },
                        selected = activeFilter == DrawerFilter.COMPLETED,
                        onClick = { onSelectFilter(DrawerFilter.COMPLETED) },
                        modifier = Modifier.testTag("drawer_filter_COMPLETED")
                    )
                }
            }

            // Búsqueda avanzada & Calculadora de días hábiles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenSearch)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("drawer_search_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Búsqueda avanzada",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenBusinessDaysCalculator)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("drawer_business_days_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Calculadora de días hábiles",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Calcular términos (Vie–Dom inhábiles)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Configuración (Notifications & Alert Timing)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { alertsExpanded = !alertsExpanded }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Configuración y Alertas",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (alertsExpanded) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = alertsExpanded) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Recordatorios", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (hasNotificationPermission) "Activos" else "Permiso requerido",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasNotificationPermission) onRequestNotificationPermission()
                                onToggleNotifications(enabled)
                            },
                            modifier = Modifier.testTag("drawer_notifications_switch")
                        )
                    }

                    if (!hasNotificationPermission) {
                        OutlinedButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Conceder permiso")
                        }
                    }

                    AlertDefaultSelector(
                        label = "Audiencias y plazos: ${formatReminderLabel(preferences.defaultHearingAlertMinutes)}",
                        selectedMinutes = preferences.defaultHearingAlertMinutes,
                        options = listOf(60 to "1 h", 180 to "3 h", 1440 to "1 día", 2880 to "2 días", 4320 to "3 días"),
                        onSelect = onSetDefaultHearingAlert
                    )
                    AlertDefaultSelector(
                        label = "Trabajo: ${formatReminderLabel(preferences.defaultWorkAlertMinutes)}",
                        selectedMinutes = preferences.defaultWorkAlertMinutes,
                        options = listOf(15 to "15 m", 60 to "1 h", 1440 to "1 día", 2880 to "2 días"),
                        onSelect = onSetDefaultWorkAlert
                    )
                    AlertDefaultSelector(
                        label = "Personal: ${formatReminderLabel(preferences.defaultPersonalAlertMinutes)}",
                        selectedMinutes = preferences.defaultPersonalAlertMinutes,
                        options = listOf(15 to "15 m", 60 to "1 h", 1440 to "1 día"),
                        onSelect = onSetDefaultPersonalAlert
                    )
                }
            }

            // Modo de pantalla (Claro / Oscuro / Automático) matching Image 1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { themeExpanded = !themeExpanded }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.WbSunny,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Modo de pantalla",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (themeExpanded) {
                        Icons.Rounded.KeyboardArrowDown
                    } else {
                        Icons.Rounded.KeyboardArrowRight
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = themeExpanded) {
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    val modes = listOf(
                        ThemeMode.LIGHT to Icons.Outlined.LightMode,
                        ThemeMode.DARK to Icons.Outlined.DarkMode,
                        ThemeMode.AUTO to Icons.Outlined.BrightnessAuto
                    )
                    modes.forEach { (mode, icon) ->
                        val selected = preferences.themeMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectThemeMode(mode) }
                                .padding(horizontal = 8.dp)
                                .testTag("theme_mode_${mode.name}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectThemeMode(mode) }
                            )
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Widgets de pantalla de inicio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenWidgets)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("drawer_widgets_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Widgets personalizables",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Crear o ajustar widget de pantalla de inicio",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Sincronizar con Google
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !isManualSyncing, onClick = onSyncNow)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("drawer_sync_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (isManualSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = "G",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sincronizar con Google",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(user?.email ?: "Cuenta conectada")
                            append(" • ")
                            append(
                                when (syncStatus) {
                                    is CloudSyncStatus.Syncing -> "Sincronizando"
                                    is CloudSyncStatus.Synced -> "Al día"
                                    is CloudSyncStatus.Error -> "Room local"
                                }
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Cambiar cuenta de Google
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSwitchAccount)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("drawer_switch_account_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwitchAccount,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cambiar cuenta de Google",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Elegir o añadir otra cuenta para sincronizar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { infoDialogTitle = "Ayuda" }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Ayuda", style = MaterialTheme.typography.labelLarge)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { infoDialogTitle = "Acerca de" }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Acerca de", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Cerrar sesión pill button matching bottom of drawer in Image 1
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("drawer_sign_out_button"),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.sign_out))
            }
        }
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(infoDialogTitle.orEmpty()) },
            text = {
                Text(
                    if (infoDialogTitle == "Ayuda") {
                        "Toca cualquier día del calendario para consultar tus compromisos. Usa el botón + para registrar audiencias, plazos legales, expedientes o eventos personales con alertas personalizables y respaldo automático en Room y Google."
                    } else {
                        "Agenda — Msc. Leticia Blanco Borroto\nGestión jurídica profesional con calendario interactivo, persistencia local en Room y sincronización en la nube con tu cuenta de Google."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) {
                    Text("Entendido")
                }
            }
        )
    }
}

@Composable
private fun DrawerDotCategoryItem(
    dotColor: Color,
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DrawerIconSubItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlertDefaultSelector(
    label: String,
    selectedMinutes: Int,
    options: List<Pair<Int, String>>,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (mins, text) ->
                ResponsivePillChip(
                    label = text,
                    selected = selectedMinutes == mins,
                    onClick = { onSelect(mins) }
                )
            }
        }
    }
}
