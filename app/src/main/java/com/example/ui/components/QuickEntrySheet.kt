package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.preferences.UserPreferences
import com.example.model.AgendaDate
import com.example.model.AgendaEntry
import com.example.model.EntryCategory
import com.example.model.EntryType
import com.example.model.formatReminderLabel
import com.example.model.formatTimeMinutes
import java.util.Calendar
import java.util.TimeZone

private enum class CustomReminderUnit(val label: String, val multiplierMinutes: Int) {
    MINUTES("Minutos", 1),
    HOURS("Horas", 60),
    DAYS("Días", 1440)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickEntrySheet(
    initialDate: AgendaDate,
    existingEntry: AgendaEntry?,
    defaultTypeHint: EntryType?,
    defaultTitleHint: String? = null,
    preferences: UserPreferences,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        description: String,
        category: EntryCategory,
        entryType: EntryType,
        caseNumber: String,
        legalSubject: String,
        courtOrLocation: String,
        clientName: String,
        clientPhone: String,
        date: AgendaDate,
        timeMinutes: Int,
        reminderMinutesBefore: Int,
        urgent: Boolean,
        completed: Boolean,
        createdAtMillis: Long?
    ) -> Unit
) {
    val context = LocalContext.current
    val today = remember { AgendaDate.today() }

    var title by remember { mutableStateOf(existingEntry?.title ?: defaultTitleHint.orEmpty()) }
    var description by remember { mutableStateOf(existingEntry?.description ?: "") }
    var category by remember { mutableStateOf(existingEntry?.category ?: EntryCategory.TRABAJO) }
    var entryType by remember {
        mutableStateOf(existingEntry?.entryType ?: defaultTypeHint ?: EntryType.TAREA)
    }
    var caseNumber by remember { mutableStateOf(existingEntry?.caseNumber ?: "") }
    var legalSubject by remember { mutableStateOf(existingEntry?.legalSubject ?: "") }
    var courtOrLocation by remember { mutableStateOf(existingEntry?.courtOrLocation ?: "") }
    var clientName by remember { mutableStateOf(existingEntry?.clientName ?: "") }
    var clientPhone by remember { mutableStateOf(existingEntry?.clientPhone ?: "") }
    var selectedDate by remember { mutableStateOf(existingEntry?.date ?: initialDate) }
    var timeMinutes by remember { mutableIntStateOf(existingEntry?.timeMinutes ?: 570) }
    var reminderMinutes by remember {
        mutableIntStateOf(
            existingEntry?.reminderMinutesBefore ?: when (defaultTypeHint) {
                EntryType.AUDIENCIA, EntryType.PLAZO_LEGAL -> preferences.defaultHearingAlertMinutes
                else -> 60
            }
        )
    }
    var urgent by remember {
        mutableStateOf(
            existingEntry?.urgent ?: (defaultTypeHint == EntryType.AUDIENCIA || defaultTypeHint == EntryType.PLAZO_LEGAL)
        )
    }

    var expandDateAndTime by remember { mutableStateOf(false) }
    var expandCategory by remember { mutableStateOf(defaultTypeHint != null) }
    var expandReminder by remember { mutableStateOf(false) }
    var expandClient by remember {
        mutableStateOf(
            (existingEntry?.clientName?.isNotBlank() == true) ||
                (existingEntry?.clientPhone?.isNotBlank() == true)
        )
    }
    var expandLegalDetails by remember {
        mutableStateOf(
            existingEntry != null ||
                entryType == EntryType.AUDIENCIA ||
                entryType == EntryType.PLAZO_LEGAL ||
                entryType == EntryType.EXPEDIENTE ||
                entryType == EntryType.REUNION
        )
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showCustomAlertDialog by remember { mutableStateOf(false) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val contactUri = result.data?.data
            if (contactUri != null) {
                val extracted = extractContactNameAndPhone(context, contactUri)
                if (extracted != null) {
                    val (pickedName, pickedPhone) = extracted
                    if (pickedName.isNotBlank()) clientName = pickedName.take(160)
                    if (pickedPhone.isNotBlank()) clientPhone = pickedPhone.take(40)
                    expandClient = true
                } else {
                    Toast.makeText(
                        context,
                        "No se pudo leer el teléfono del contacto; puedes escribirlo manualmente.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun launchContactPicker() {
        try {
            val intent = Intent(
                Intent.ACTION_PICK,
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            )
            contactPickerLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se encontró aplicación de Contactos; escribe el cliente manualmente.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchContactPicker()
        } else {
            Toast.makeText(
                context,
                "Permiso de contactos denegado; puedes escribir nombre y teléfono manualmente.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun requestContactSelection() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchContactPicker()
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    // Non-outside-dismissible bottom-anchored Dialog: hiding the keyboard or tapping outside
    // NEVER dismisses the form. Only Cancelar, X, or Back closes it.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            dismissOnBackPress = true,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                // Keep the sheet above Android's navigation bar and keyboard.
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .heightIn(max = 760.dp),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 4.dp,
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 760.dp)
                ) {
                    // The form content scrolls independently; actions stay pinned.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    // Header: "Agregar Evento" + X close icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (existingEntry == null) "Agregar Evento" else "Editar Evento",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("entry_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Title Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(160) },
                            placeholder = { Text("Título del evento") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("entry_title_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    // Fecha y hora Row
                    QuickSelectorRow(
                        icon = Icons.Outlined.AccessTime,
                        label = "Fecha y hora",
                        value = "${selectedDate.formatSpanishShort()} ${selectedDate.year} • ${formatTimeMinutes(timeMinutes)}",
                        onClick = { expandDateAndTime = !expandDateAndTime }
                    )
                    AnimatedVisibility(visible = expandDateAndTime) {
                        Column(
                            modifier = Modifier.padding(start = 34.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val tomorrow = today.plusDays(1)
                                val plus3 = today.plusDays(3)
                                ResponsivePillChip(
                                    label = "Hoy",
                                    selected = selectedDate == today,
                                    onClick = { selectedDate = today }
                                )
                                ResponsivePillChip(
                                    label = "Mañana",
                                    selected = selectedDate == tomorrow,
                                    onClick = { selectedDate = tomorrow }
                                )
                                ResponsivePillChip(
                                    label = "+3 días",
                                    selected = selectedDate == plus3,
                                    onClick = { selectedDate = plus3 }
                                )
                                ResponsivePillChip(
                                    label = "Calendario",
                                    selected = false,
                                    onClick = { showDatePicker = true }
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(570 to "09:30", 660 to "11:00", 900 to "15:00", -1 to "Todo el día").forEach { (mins, lbl) ->
                                    ResponsivePillChip(
                                        label = lbl,
                                        selected = timeMinutes == mins,
                                        onClick = { timeMinutes = mins }
                                    )
                                }
                                ResponsivePillChip(
                                    label = "Otra hora",
                                    selected = timeMinutes !in listOf(570, 660, 900, -1),
                                    onClick = { showTimePicker = true }
                                )
                            }
                        }
                    }

                    // Categoría & Tipo Jurídico Row
                    QuickSelectorRow(
                        icon = Icons.Outlined.FolderOpen,
                        label = "Categoría",
                        value = if (category == EntryCategory.TRABAJO) "Trabajo • ${entryType.label}" else "Eventos personales",
                        onClick = { expandCategory = !expandCategory }
                    )
                    AnimatedVisibility(visible = expandCategory) {
                        Column(
                            modifier = Modifier.padding(start = 34.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ResponsivePillChip(
                                    label = "Trabajo",
                                    icon = Icons.Outlined.WorkOutline,
                                    selected = category == EntryCategory.TRABAJO,
                                    onClick = { category = EntryCategory.TRABAJO },
                                    modifier = Modifier.testTag("category_work_chip")
                                )
                                ResponsivePillChip(
                                    label = "Personal",
                                    icon = Icons.Outlined.PersonOutline,
                                    selected = category == EntryCategory.PERSONAL,
                                    onClick = {
                                        category = EntryCategory.PERSONAL
                                        entryType = EntryType.TAREA
                                        urgent = false
                                    },
                                    modifier = Modifier.testTag("category_personal_chip")
                                )
                            }
                            if (category == EntryCategory.TRABAJO) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        EntryType.TAREA to Icons.Outlined.TaskAlt,
                                        EntryType.EXPEDIENTE to Icons.Outlined.FolderOpen,
                                        EntryType.PLAZO_LEGAL to Icons.Outlined.Schedule,
                                        EntryType.AUDIENCIA to Icons.Outlined.Gavel,
                                        EntryType.REUNION to Icons.Outlined.Groups
                                    ).forEach { (type, icon) ->
                                        ResponsivePillChip(
                                            label = type.label,
                                            icon = icon,
                                            selected = entryType == type,
                                            onClick = {
                                                entryType = type
                                                if (type == EntryType.AUDIENCIA || type == EntryType.PLAZO_LEGAL) {
                                                    urgent = true
                                                    expandLegalDetails = true
                                                } else if (type == EntryType.EXPEDIENTE || type == EntryType.REUNION) {
                                                    expandLegalDetails = true
                                                }
                                            },
                                            modifier = Modifier.testTag("entry_type_${type.name}")
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Destacar alerta prioritaria", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = urgent,
                                    onCheckedChange = { urgent = it },
                                    modifier = Modifier.testTag("entry_urgent_switch")
                                )
                            }
                        }
                    }

                    // Recordatorio Row (supports minutes, hours, and 1, 2, or 3 days)
                    QuickSelectorRow(
                        icon = Icons.Outlined.NotificationsActive,
                        label = "Recordatorio",
                        value = formatReminderLabel(reminderMinutes),
                        onClick = { expandReminder = !expandReminder }
                    )
                    AnimatedVisibility(visible = expandReminder) {
                        FlowRow(
                            modifier = Modifier.padding(start = 34.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val reminderPresets = listOf(
                                0 to "Al momento",
                                15 to "15 min",
                                60 to "1 hora",
                                180 to "3 horas",
                                1440 to "1 día",
                                2880 to "2 días",
                                4320 to "3 días",
                                -1 to "Sin alerta"
                            )
                            reminderPresets.forEach { (mins, lbl) ->
                                ResponsivePillChip(
                                    label = lbl,
                                    selected = reminderMinutes == mins,
                                    onClick = { reminderMinutes = mins }
                                )
                            }
                            ResponsivePillChip(
                                label = "Personalizar",
                                selected = reminderMinutes !in reminderPresets.map { it.first },
                                onClick = { showCustomAlertDialog = true }
                            )
                        }
                    }

                    // Cliente Row (Name + Phone via Contacts or manual input)
                    val clientSummary = when {
                        clientName.isNotBlank() && clientPhone.isNotBlank() -> "$clientName • $clientPhone"
                        clientName.isNotBlank() -> clientName
                        clientPhone.isNotBlank() -> clientPhone
                        else -> "Opcional • Contactos o manual"
                    }
                    QuickSelectorRow(
                        icon = Icons.Outlined.PersonOutline,
                        label = "Cliente",
                        value = clientSummary,
                        onClick = { expandClient = !expandClient }
                    )
                    AnimatedVisibility(visible = expandClient) {
                        Column(
                            modifier = Modifier.padding(start = 34.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { requestContactSelection() }
                                        .testTag("pick_contact_button"),
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Contacts,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Elegir de Contactos",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = clientName,
                                onValueChange = { clientName = it.take(160) },
                                label = { Text("Nombre del cliente") },
                                leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("entry_client_name_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = clientPhone,
                                onValueChange = { clientPhone = it.take(40) },
                                label = { Text("Teléfono del cliente") },
                                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("entry_client_phone_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    // Notas & Detalles Jurídicos Row (Expediente 134/26, Materia, Juzgado)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 14.dp)
                                .size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it.take(1200) },
                                placeholder = { Text("Notas (opcional)") },
                                minLines = 1,
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            if (!expandLegalDetails && category == EntryCategory.TRABAJO) {
                                TextButton(
                                    onClick = { expandLegalDetails = true },
                                    modifier = Modifier.align(Alignment.Start)
                                ) {
                                    Text("+ Expediente, Materia y Juzgado")
                                }
                            }
                            AnimatedVisibility(visible = expandLegalDetails && category == EntryCategory.TRABAJO) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = caseNumber,
                                        onValueChange = { input ->
                                            caseNumber = input.take(80)
                                        },
                                        label = { Text("N° de Expediente (número/año)") },
                                        placeholder = { Text("Ej. 134/26") },
                                        leadingIcon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Next
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("entry_case_number_input"),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    OutlinedTextField(
                                        value = legalSubject,
                                        onValueChange = { legalSubject = it.take(120) },
                                        label = { Text("Materia") },
                                        placeholder = { Text("Ej. Civil, Penal, Laboral, Familia...") },
                                        leadingIcon = { Icon(Icons.Outlined.Balance, contentDescription = null) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("entry_legal_subject_input"),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    OutlinedTextField(
                                        value = courtOrLocation,
                                        onValueChange = { courtOrLocation = it.take(160) },
                                        label = { Text("Juzgado o Lugar") },
                                        leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            imeAction = ImeAction.Done
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    }

                    // Bottom Pill Buttons: Cancelar & Guardar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onDismiss)
                                .testTag("cancel_entry_button"),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Cancelar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSave(
                                    existingEntry?.id,
                                    title,
                                    description,
                                    category,
                                    entryType,
                                    if (category == EntryCategory.TRABAJO) caseNumber else "",
                                    if (category == EntryCategory.TRABAJO) legalSubject else "",
                                    courtOrLocation,
                                    clientName,
                                    clientPhone,
                                    selectedDate,
                                    timeMinutes,
                                    reminderMinutes,
                                    urgent,
                                    existingEntry?.completed ?: false,
                                    existingEntry?.createdAtMillis
                                )
                            },
                            enabled = title.isNotBlank(),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("save_entry_button"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = if (existingEntry == null) "Guardar" else "Actualizar",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) { {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, selectedDate.year)
            set(Calendar.MONTH, selectedDate.month - 1)
            set(Calendar.DAY_OF_MONTH, selectedDate.day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utcCal.timeInMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            selectedDate = AgendaDate(
                                year = picked.get(Calendar.YEAR),
                                month = picked.get(Calendar.MONTH) + 1,
                                day = picked.get(Calendar.DAY_OF_MONTH)
                            )
                        }
                        showDatePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showTimePicker) {
        val initialHour = if (timeMinutes in 0..1439) timeMinutes / 60 else 9
        val initialMinute = if (timeMinutes in 0..1439) timeMinutes % 60 else 30
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Seleccionar hora") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        timeMinutes = timePickerState.hour * 60 + timePickerState.minute
                        showTimePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
            }
        )
    }

    if (showCustomAlertDialog) {
        val initialUnit = when {
            reminderMinutes >= 1440 && reminderMinutes % 1440 == 0 -> CustomReminderUnit.DAYS
            reminderMinutes >= 60 && reminderMinutes % 60 == 0 -> CustomReminderUnit.HOURS
            else -> CustomReminderUnit.MINUTES
        }
        val initialVal = when (initialUnit) {
            CustomReminderUnit.DAYS -> (reminderMinutes / 1440).coerceAtLeast(1)
            CustomReminderUnit.HOURS -> (reminderMinutes / 60).coerceAtLeast(1)
            CustomReminderUnit.MINUTES -> if (reminderMinutes > 0) reminderMinutes else 30
        }
        var selectedUnit by remember { mutableStateOf(initialUnit) }
        var customValueText by remember { mutableStateOf(initialVal.toString()) }

        AlertDialog(
            onDismissRequest = { showCustomAlertDialog = false },
            title = { Text("Recordatorio personalizado") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Elige la unidad de tiempo antes del evento:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomReminderUnit.entries.forEach { unit ->
                            ResponsivePillChip(
                                label = unit.label,
                                selected = selectedUnit == unit,
                                onClick = { selectedUnit = unit }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customValueText,
                        onValueChange = { input -> customValueText = input.filter { it.isDigit() }.take(4) },
                        label = { Text("Cantidad (${selectedUnit.label.lowercase()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val qty = customValueText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        reminderMinutes = (qty * selectedUnit.multiplierMinutes).coerceIn(0, 43200)
                        showCustomAlertDialog = false
                    }
                ) { Text("Aplicar") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomAlertDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

private fun extractContactNameAndPhone(context: Context, uri: Uri): Pair<String, String>? {
    return try {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                val phone = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty() else ""
                if (name.isNotBlank() || phone.isNotBlank()) {
                    return name.trim() to phone.trim()
                }
            }
        }
        null
    } catch (_: SecurityException) {
        null
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ResponsivePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickSelectorRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
