package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.WidgetLaunchAction
import com.example.auth.signOutGoogle
import com.example.auth.switchGoogleAccount
import com.example.model.AgendaDate
import com.example.model.AgendaEntry
import com.example.model.DrawerFilter
import com.example.model.EntryCategory
import com.example.model.EntryType
import com.example.model.formatTimeMinutes
import com.example.ui.components.AdvancedSearchSheet
import com.example.ui.components.AgendaDrawerContent
import com.example.ui.components.AgendaEntryCard
import com.example.ui.components.BusinessDaysCalculatorDialog
import com.example.ui.components.HyperOsCalendar
import com.example.ui.components.QuickEntrySheet
import com.example.ui.components.ResponsivePillChip
import com.example.ui.theme.DeadlineAmber
import com.example.ui.theme.HearingAlertRed
import com.example.ui.theme.HearingAlertRedBgDark
import com.example.ui.theme.HearingAlertRedBgLight
import com.example.ui.theme.LegalHeaderNavyDark
import com.example.ui.theme.LegalHeaderNavyLight
import com.example.ui.theme.LegalHeaderNavyMid
import com.example.ui.viewmodel.AgendaViewModel
import com.example.ui.viewmodel.ThemePreferencesViewModel
import com.example.widget.WidgetConfigActivity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgendaHomeScreen(
    currentUser: FirebaseUser?,
    agendaViewModel: AgendaViewModel,
    themeViewModel: ThemePreferencesViewModel,
    widgetLaunchAction: WidgetLaunchAction? = null,
    onWidgetActionConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val selectedDate by agendaViewModel.selectedDate.collectAsStateWithLifecycle()
    val visibleMonth by agendaViewModel.visibleMonth.collectAsStateWithLifecycle()
    val isMonthExpanded by agendaViewModel.isMonthExpanded.collectAsStateWithLifecycle()
    val drawerFilter by agendaViewModel.drawerFilter.collectAsStateWithLifecycle()
    val categoryChip by agendaViewModel.categoryChip.collectAsStateWithLifecycle()
    val allEntries by agendaViewModel.allEntries.collectAsStateWithLifecycle()
    val visibleEntries by agendaViewModel.mainVisibleEntries.collectAsStateWithLifecycle()
    val upcomingAlerts by agendaViewModel.upcomingJudicialAlerts.collectAsStateWithLifecycle()
    val dayIndicators by agendaViewModel.dayIndicators.collectAsStateWithLifecycle()
    val syncStatus by agendaViewModel.syncStatus.collectAsStateWithLifecycle()
    val isManualSyncing by agendaViewModel.isManualSyncing.collectAsStateWithLifecycle()
    val preferences by themeViewModel.preferences.collectAsStateWithLifecycle()
    val searchFilter by agendaViewModel.searchFilter.collectAsStateWithLifecycle()
    val searchResults by agendaViewModel.searchResults.collectAsStateWithLifecycle()

    var showQuickEntrySheet by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<AgendaEntry?>(null) }
    var defaultTypeHint by remember { mutableStateOf<EntryType?>(null) }
    var defaultTitleHint by remember { mutableStateOf<String?>(null) }
    var prefilledDate by remember { mutableStateOf<AgendaDate?>(null) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showBusinessDaysCalculator by remember { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Permiso de notificaciones denegado; puedes activarlo en el menú lateral.")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(agendaViewModel) {
        agendaViewModel.uiMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(widgetLaunchAction?.token) {
        val action = widgetLaunchAction ?: return@LaunchedEffect
        if (action.selectEpochDay != null) {
            agendaViewModel.selectDate(AgendaDate.fromEpochDay(action.selectEpochDay))
        }
        if (action.openQuickAdd) {
            editingEntry = null
            defaultTypeHint = null
            defaultTitleHint = null
            prefilledDate = null
            showQuickEntrySheet = true
        }
        onWidgetActionConsumed()
    }

    BackHandler(enabled = drawerState.isOpen || drawerFilter != DrawerFilter.SELECTED_DAY) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (drawerFilter != DrawerFilter.SELECTED_DAY) {
            agendaViewModel.setDrawerFilter(DrawerFilter.SELECTED_DAY)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AgendaDrawerContent(
                user = currentUser,
                allEntries = allEntries,
                activeFilter = drawerFilter,
                preferences = preferences,
                syncStatus = syncStatus,
                isManualSyncing = isManualSyncing,
                hasNotificationPermission = hasNotificationPermission,
                onSelectFilter = { filter ->
                    agendaViewModel.setDrawerFilter(filter)
                    scope.launch { drawerState.close() }
                },
                onSelectThemeMode = themeViewModel::setThemeMode,
                onToggleNotifications = themeViewModel::setNotificationsEnabled,
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onSetDefaultHearingAlert = themeViewModel::setDefaultHearingAlertMinutes,
                onSetDefaultWorkAlert = themeViewModel::setDefaultWorkAlertMinutes,
                onSetDefaultPersonalAlert = themeViewModel::setDefaultPersonalAlertMinutes,
                onSyncNow = agendaViewModel::syncNow,
                onSwitchAccount = {
                    scope.launch { drawerState.close() }
                    switchGoogleAccount(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            val activeEmail = Firebase.auth.currentUser?.email ?: "cuenta seleccionada"
                            scope.launch {
                                snackbarHostState.showSnackbar("Sincronizando con $activeEmail")
                            }
                        },
                        onAuthError = { msg ->
                            scope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        scope = scope
                    )
                },
                onOpenWidgets = {
                    scope.launch { drawerState.close() }
                    context.startActivity(Intent(context, WidgetConfigActivity::class.java))
                },
                onOpenSearch = {
                    scope.launch { drawerState.close() }
                    showSearchSheet = true
                },
                onOpenBusinessDaysCalculator = {
                    scope.launch { drawerState.close() }
                    showBusinessDaysCalculator = true
                },
                onSignOut = {
                    scope.launch { drawerState.close() }
                    signOutGoogle(credentialManager, scope)
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        editingEntry = null
                        defaultTypeHint = null
                        defaultTitleHint = null
                        prefilledDate = null
                        showQuickEntrySheet = true
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("fab_new_entry")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(id = R.string.new_entry),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Deep Navy Curved Wave Header + Overlapping Calendar Card
                    item(key = "wave_header_and_calendar") {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            NavyWaveHeaderBackground(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp)
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                            ) {
                                // Top Bar: Scales Logo + Agenda / Msc. Leticia Blanco Borroto + Search & MoreVert
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .clickable { scope.launch { drawerState.open() } }
                                            .testTag("drawer_menu_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Balance,
                                            contentDescription = "Abrir menú lateral",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    val lawyerName = stringResource(id = R.string.header_lawyer_name)
                                    var lawyerFontSize by remember(lawyerName) { mutableStateOf(13.sp) }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(id = R.string.header_agenda),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = lawyerName,
                                            fontSize = lawyerFontSize,
                                            lineHeight = 16.sp,
                                            fontStyle = FontStyle.Italic,
                                            color = Color.White.copy(alpha = 0.94f),
                                            maxLines = 1,
                                            softWrap = false,
                                            onTextLayout = { layoutResult ->
                                                if (layoutResult.hasVisualOverflow && lawyerFontSize.value > 9.5f) {
                                                    lawyerFontSize = (lawyerFontSize.value - 0.5f).sp
                                                }
                                            },
                                            modifier = Modifier.testTag("header_lawyer_name")
                                        )
                                    }

                                    IconButton(
                                        onClick = { showSearchSheet = true },
                                        modifier = Modifier.testTag("open_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Búsqueda avanzada",
                                            tint = Color.White
                                        )
                                    }

                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("topbar_menu_more")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Abrir menú lateral",
                                            tint = Color.White
                                        )
                                    }
                                }

                                // Foreground Overlapping Calendar Card
                                AnimatedVisibility(
                                    visible = drawerFilter == DrawerFilter.SELECTED_DAY,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    HyperOsCalendar(
                                        selectedDate = selectedDate,
                                        visibleMonth = visibleMonth,
                                        isMonthExpanded = isMonthExpanded,
                                        dayIndicators = dayIndicators,
                                        onSelectDate = agendaViewModel::selectDate,
                                        onNavigateMonth = agendaViewModel::navigateMonth,
                                        onNavigateWeek = agendaViewModel::navigateWeek,
                                        onJumpToToday = agendaViewModel::jumpToToday,
                                        onToggleExpanded = agendaViewModel::toggleCalendarExpanded,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Pending Hearing / Legal Deadline Rose Alert Banner
                    val nextPriorityAlert = upcomingAlerts.firstOrNull()
                    if (nextPriorityAlert != null && drawerFilter == DrawerFilter.SELECTED_DAY) {
                        item(key = "pending_hearing_banner") {
                            PendingHearingBanner(
                                entry = nextPriorityAlert,
                                onClick = {
                                    editingEntry = nextPriorityAlert
                                    defaultTypeHint = null
                                    defaultTitleHint = null
                                    prefilledDate = null
                                    showQuickEntrySheet = true
                                },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    // Category Filter Pills when viewing filtered lists from the drawer
                    if (drawerFilter != DrawerFilter.SELECTED_DAY) {
                        item(key = "categories_filter_bar") {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ResponsivePillChip(
                                    label = "Pendientes",
                                    selected = drawerFilter == DrawerFilter.ALL_PENDING,
                                    onClick = { agendaViewModel.setDrawerFilter(DrawerFilter.ALL_PENDING) }
                                )
                                ResponsivePillChip(
                                    label = "Trabajo",
                                    icon = Icons.Outlined.WorkOutline,
                                    selected = drawerFilter == DrawerFilter.WORK,
                                    onClick = { agendaViewModel.setDrawerFilter(DrawerFilter.WORK) }
                                )
                                ResponsivePillChip(
                                    label = "Personal",
                                    icon = Icons.Outlined.PersonOutline,
                                    selected = drawerFilter == DrawerFilter.PERSONAL,
                                    onClick = { agendaViewModel.setDrawerFilter(DrawerFilter.PERSONAL) }
                                )
                            }
                        }
                    }

                    // "Mis Tareas" Section Header + "Ver todas >"
                    item(key = "mis_tareas_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (drawerFilter == DrawerFilter.SELECTED_DAY) {
                                        "Mis Tareas"
                                    } else {
                                        drawerFilter.label
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (drawerFilter == DrawerFilter.SELECTED_DAY) {
                                                agendaViewModel.setDrawerFilter(DrawerFilter.ALL_PENDING)
                                            } else {
                                                agendaViewModel.setDrawerFilter(DrawerFilter.SELECTED_DAY)
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (drawerFilter == DrawerFilter.SELECTED_DAY) "Ver todas" else "Ver día",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Responsive category filter pills
                            if (drawerFilter == DrawerFilter.SELECTED_DAY) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ResponsivePillChip(
                                        label = "Todas",
                                        selected = categoryChip == null,
                                        onClick = { agendaViewModel.setCategoryChip(null) }
                                    )
                                    ResponsivePillChip(
                                        label = "Trabajo",
                                        selected = categoryChip == EntryCategory.TRABAJO,
                                        onClick = {
                                            agendaViewModel.setCategoryChip(
                                                if (categoryChip == EntryCategory.TRABAJO) null else EntryCategory.TRABAJO
                                            )
                                        }
                                    )
                                    ResponsivePillChip(
                                        label = "Personal",
                                        selected = categoryChip == EntryCategory.PERSONAL,
                                        onClick = {
                                            agendaViewModel.setCategoryChip(
                                                if (categoryChip == EntryCategory.PERSONAL) null else EntryCategory.PERSONAL
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Tasks List or Empty State
                    if (visibleEntries.isEmpty()) {
                        item(key = "empty_state") {
                            EmptyAgendaCard(
                                isDayView = drawerFilter == DrawerFilter.SELECTED_DAY,
                                onAddClick = {
                                    editingEntry = null
                                    defaultTypeHint = null
                                    defaultTitleHint = null
                                    prefilledDate = null
                                    showQuickEntrySheet = true
                                },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(visibleEntries, key = { it.id }) { entry ->
                            AgendaEntryCard(
                                entry = entry,
                                onToggleCompleted = agendaViewModel::toggleCompleted,
                                onClick = {
                                    editingEntry = it
                                    defaultTypeHint = null
                                    defaultTitleHint = null
                                    prefilledDate = null
                                    showQuickEntrySheet = true
                                },
                                onDelete = agendaViewModel::deleteEntry,
                                showDateBadge = drawerFilter != DrawerFilter.SELECTED_DAY,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickEntrySheet) {
        QuickEntrySheet(
            initialDate = prefilledDate ?: selectedDate,
            existingEntry = editingEntry,
            defaultTypeHint = defaultTypeHint,
            defaultTitleHint = defaultTitleHint,
            preferences = preferences,
            onDismiss = {
                showQuickEntrySheet = false
                editingEntry = null
                defaultTypeHint = null
                defaultTitleHint = null
                prefilledDate = null
            },
            onSave = { existingId, title, desc, cat, type, caseNum, legalSubj, court, clientName, clientPhone, date, timeMins, reminderMins, urgent, completed, createdAt ->
                agendaViewModel.saveEntry(
                    existingId = existingId,
                    title = title,
                    description = desc,
                    category = cat,
                    entryType = type,
                    caseNumber = caseNum,
                    legalSubject = legalSubj,
                    courtOrLocation = court,
                    clientName = clientName,
                    clientPhone = clientPhone,
                    date = date,
                    timeMinutes = timeMins,
                    reminderMinutesBefore = reminderMins,
                    urgent = urgent,
                    completed = completed,
                    createdAtMillis = createdAt
                )
                showQuickEntrySheet = false
                editingEntry = null
                defaultTypeHint = null
                defaultTitleHint = null
                prefilledDate = null
            }
        )
    }

    if (showSearchSheet) {
        AdvancedSearchSheet(
            filter = searchFilter,
            results = searchResults,
            onUpdateFilter = agendaViewModel::updateSearchFilter,
            onToggleCompleted = agendaViewModel::toggleCompleted,
            onEditEntry = { entry ->
                editingEntry = entry
                defaultTypeHint = null
                defaultTitleHint = null
                prefilledDate = null
                showQuickEntrySheet = true
            },
            onDeleteEntry = agendaViewModel::deleteEntry,
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showBusinessDaysCalculator) {
        BusinessDaysCalculatorDialog(
            initialDate = selectedDate,
            onDismiss = { showBusinessDaysCalculator = false },
            onScheduleDeadline = { dueDate, businessDays ->
                showBusinessDaysCalculator = false
                agendaViewModel.selectDate(dueDate)
                editingEntry = null
                prefilledDate = dueDate
                defaultTypeHint = EntryType.PLAZO_LEGAL
                defaultTitleHint = "Vencimiento de término ($businessDays días hábiles)"
                showQuickEntrySheet = true
            }
        )
    }
}

@Composable
private fun NavyWaveHeaderBackground(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Deep Navy Gradient Base
        val navyPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.84f)
            cubicTo(
                w * 0.72f, h * 0.98f,
                w * 0.30f, h * 0.74f,
                0f, h * 0.90f
            )
            close()
        }
        drawPath(
            path = navyPath,
            brush = Brush.linearGradient(
                colors = listOf(LegalHeaderNavyDark, LegalHeaderNavyMid, LegalHeaderNavyLight)
            )
        )

        // Subtle Translucent Flowing Accent Wave
        val subtleWave = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(
                w * 0.35f, h * 0.65f,
                w * 0.68f, h * 0.96f,
                w, h * 0.76f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = subtleWave,
            color = bg.copy(alpha = 0.14f)
        )
    }
}

@Composable
private fun PendingHearingBanner(
    entry: AgendaEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isHearing = entry.entryType == EntryType.AUDIENCIA
    val accentColor = if (isHearing || entry.urgent) HearingAlertRed else DeadlineAmber
    val bgColor = if (isDark) HearingAlertRedBgDark else HearingAlertRedBgLight

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("pending_hearing_banner"),
        shape = RoundedCornerShape(16.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isHearing) Icons.Rounded.NotificationsActive else Icons.Outlined.Schedule,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHearing) "Audiencia pendiente" else entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (isHearing) append("${entry.title} • ")
                        append("${entry.date.formatSpanishShort()} ${entry.date.year} - ${formatTimeMinutes(entry.timeMinutes)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Ver detalle",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyAgendaCard(
    isDayView: Boolean,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.EventNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = if (isDayView) "Sin tareas para este día" else "No hay registros en esta vista",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Toca + para añadir audiencias, plazos legales, expedientes o eventos personales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onAddClick) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Agregar evento")
            }
        }
    }
}
