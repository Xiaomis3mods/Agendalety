package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AgendaRepository
import com.example.data.repository.CloudSyncStatus
import com.example.model.AgendaDate
import com.example.model.AgendaEntry
import com.example.model.DrawerFilter
import com.example.model.EntryCategory
import com.example.model.EntryType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DayIndicatorSummary(
    val hasPriorityLegal: Boolean = false,
    val hasWork: Boolean = false,
    val hasPersonal: Boolean = false,
    val pendingCount: Int = 0
)

data class AdvancedSearchFilter(
    val query: String = "",
    val category: EntryCategory? = null,
    val entryType: EntryType? = null,
    val onlyPending: Boolean = false,
    val onlyPriorityLegal: Boolean = false
)

class AgendaViewModel(
    private val repository: AgendaRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(AgendaDate.today())
    val selectedDate: StateFlow<AgendaDate> = _selectedDate.asStateFlow()

    private val _visibleMonth = MutableStateFlow(AgendaDate.today())
    val visibleMonth: StateFlow<AgendaDate> = _visibleMonth.asStateFlow()

    private val _isMonthExpanded = MutableStateFlow(true)
    val isMonthExpanded: StateFlow<Boolean> = _isMonthExpanded.asStateFlow()

    private val _drawerFilter = MutableStateFlow(DrawerFilter.SELECTED_DAY)
    val drawerFilter: StateFlow<DrawerFilter> = _drawerFilter.asStateFlow()

    private val _categoryChip = MutableStateFlow<EntryCategory?>(null)
    val categoryChip: StateFlow<EntryCategory?> = _categoryChip.asStateFlow()

    private val _searchFilter = MutableStateFlow(AdvancedSearchFilter())
    val searchFilter: StateFlow<AdvancedSearchFilter> = _searchFilter.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

    private val _isManualSyncing = MutableStateFlow(false)
    val isManualSyncing: StateFlow<Boolean> = _isManualSyncing.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserPreferences()
        )

    val allEntries: StateFlow<List<AgendaEntry>> = repository.observeLocalEntries(currentUserId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val syncStatus: StateFlow<CloudSyncStatus> = repository.observeCloudSync(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Cloud sync stream error", rootError)
            emit(CloudSyncStatus.Error(rootError.message ?: "Error al sincronizar con Google"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudSyncStatus.Syncing
        )

    val dayIndicators: StateFlow<Map<Long, DayIndicatorSummary>> = allEntries
        .combine(categoryChip) { entries, catFilter ->
            val filtered = if (catFilter == null) entries else entries.filter { it.category == catFilter }
            filtered.groupBy { it.dateEpochDay }.mapValues { (_, dayItems) ->
                val pending = dayItems.filter { !it.completed }
                DayIndicatorSummary(
                    hasPriorityLegal = pending.any {
                        it.entryType == EntryType.AUDIENCIA || it.entryType == EntryType.PLAZO_LEGAL || it.urgent
                    },
                    hasWork = pending.any { it.category == EntryCategory.TRABAJO },
                    hasPersonal = pending.any { it.category == EntryCategory.PERSONAL },
                    pendingCount = pending.size
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap()
        )

    val upcomingJudicialAlerts: StateFlow<List<AgendaEntry>> = allEntries
        .combine(_selectedDate) { entries, _ ->
            val todayEpoch = AgendaDate.today().epochDay
            entries.filter {
                !it.completed &&
                    it.dateEpochDay >= todayEpoch &&
                    (it.entryType == EntryType.AUDIENCIA || it.entryType == EntryType.PLAZO_LEGAL || it.urgent)
            }.sortedWith(compareBy<AgendaEntry> { it.dateEpochDay }.thenBy { it.timeMinutes })
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val mainVisibleEntries: StateFlow<List<AgendaEntry>> = combine(
        allEntries,
        _selectedDate,
        _drawerFilter,
        _categoryChip
    ) { entries, selectedDay, drawerFilter, chipCat ->
        val byDrawer = when (drawerFilter) {
            DrawerFilter.SELECTED_DAY -> entries.filter { it.dateEpochDay == selectedDay.epochDay }
            DrawerFilter.ALL_PENDING -> entries.filter { !it.completed }
            DrawerFilter.WORK -> entries.filter { it.category == EntryCategory.TRABAJO }
            DrawerFilter.PERSONAL -> entries.filter { it.category == EntryCategory.PERSONAL }
            DrawerFilter.HEARINGS -> entries.filter { it.entryType == EntryType.AUDIENCIA }
            DrawerFilter.DEADLINES -> entries.filter { it.entryType == EntryType.PLAZO_LEGAL }
            DrawerFilter.CASE_FILES -> entries.filter { it.entryType == EntryType.EXPEDIENTE }
            DrawerFilter.MEETINGS -> entries.filter { it.entryType == EntryType.REUNION }
            DrawerFilter.COMPLETED -> entries.filter { it.completed }
        }
        val byChip = if (chipCat == null || drawerFilter == DrawerFilter.WORK || drawerFilter == DrawerFilter.PERSONAL) {
            byDrawer
        } else {
            byDrawer.filter { it.category == chipCat }
        }
        byChip.sortedWith(
            compareBy<AgendaEntry> { it.completed }
                .thenByDescending { it.isJudicialPriority }
                .thenBy { it.dateEpochDay }
                .thenBy { if (it.timeMinutes < 0) Int.MAX_VALUE else it.timeMinutes }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val searchResults: StateFlow<List<AgendaEntry>> = combine(
        allEntries,
        _searchFilter
    ) { entries, filter ->
        val q = filter.query.trim().lowercase()
        entries.filter { entry ->
            val matchesQuery = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.description.lowercase().contains(q) ||
                entry.caseNumber.lowercase().contains(q) ||
                entry.legalSubject.lowercase().contains(q) ||
                entry.courtOrLocation.lowercase().contains(q) ||
                entry.clientName.lowercase().contains(q) ||
                entry.clientPhone.lowercase().contains(q)
            val matchesCategory = filter.category == null || entry.category == filter.category
            val matchesType = filter.entryType == null || entry.entryType == filter.entryType
            val matchesPending = !filter.onlyPending || !entry.completed
            val matchesPriority = !filter.onlyPriorityLegal || entry.isJudicialPriority
            matchesQuery && matchesCategory && matchesType && matchesPending && matchesPriority
        }.sortedWith(
            compareBy<AgendaEntry> { it.completed }
                .thenBy { it.dateEpochDay }
                .thenBy { it.timeMinutes }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    fun selectDate(date: AgendaDate) {
        _selectedDate.value = date
        if (date.year != _visibleMonth.value.year || date.month != _visibleMonth.value.month) {
            _visibleMonth.value = date
        }
        if (_drawerFilter.value != DrawerFilter.SELECTED_DAY) {
            _drawerFilter.value = DrawerFilter.SELECTED_DAY
        }
    }

    fun navigateMonth(deltaMonths: Int) {
        _visibleMonth.value = _visibleMonth.value.plusMonths(deltaMonths)
    }

    fun navigateWeek(deltaWeeks: Int) {
        val next = _selectedDate.value.plusDays(deltaWeeks * 7L)
        _selectedDate.value = next
        _visibleMonth.value = next
    }

    fun jumpToToday() {
        val today = AgendaDate.today()
        _selectedDate.value = today
        _visibleMonth.value = today
        _drawerFilter.value = DrawerFilter.SELECTED_DAY
    }

    fun toggleCalendarExpanded() {
        _isMonthExpanded.value = !_isMonthExpanded.value
    }

    fun setDrawerFilter(filter: DrawerFilter) {
        _drawerFilter.value = filter
    }

    fun setCategoryChip(category: EntryCategory?) {
        _categoryChip.value = category
    }

    fun updateSearchFilter(transform: (AdvancedSearchFilter) -> AdvancedSearchFilter) {
        _searchFilter.value = transform(_searchFilter.value)
    }

    fun saveEntry(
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
    ) {
        if (title.isBlank()) {
            _uiMessages.tryEmit("Escribe un título para guardar el registro.")
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entry = AgendaEntry(
                id = existingId ?: "",
                userId = currentUserId,
                title = title.trim(),
                description = description.trim(),
                category = category,
                entryType = entryType,
                caseNumber = caseNumber.trim(),
                legalSubject = legalSubject.trim(),
                courtOrLocation = courtOrLocation.trim(),
                clientName = clientName.trim(),
                clientPhone = clientPhone.trim(),
                dateEpochDay = date.epochDay,
                timeMinutes = timeMinutes,
                reminderMinutesBefore = reminderMinutesBefore,
                completed = completed,
                urgent = urgent,
                createdAtMillis = createdAtMillis ?: now,
                updatedAtMillis = now
            )
            val result = repository.saveEntry(
                entry = entry,
                isNew = existingId == null,
                notificationsEnabled = preferences.value.notificationsEnabled
            )
            if (result.isSuccess) {
                _selectedDate.value = date
                _visibleMonth.value = date
                _uiMessages.tryEmit(
                    if (currentUserId == LOCAL_USER_ID) {
                        if (existingId == null) "Guardado en este dispositivo" else "Actualizado en este dispositivo"
                    } else {
                        if (existingId == null) "Guardado y sincronizado con Google" else "Actualizado y sincronizado"
                    }
                )
            } else {
                _selectedDate.value = date
                _visibleMonth.value = date
                _uiMessages.tryEmit("Guardado localmente en Room; se sincronizará al reconectar")
            }
        }
    }

    fun toggleCompleted(entry: AgendaEntry) {
        viewModelScope.launch {
            val newCompleted = !entry.completed
            repository.toggleCompleted(
                entry = entry,
                completed = newCompleted,
                notificationsEnabled = preferences.value.notificationsEnabled
            )
        }
    }

    fun deleteEntry(entry: AgendaEntry) {
        viewModelScope.launch {
            val result = repository.deleteEntry(entry)
            if (result.isSuccess) {
                _uiMessages.tryEmit("Registro eliminado")
            } else {
                _uiMessages.tryEmit("Eliminado localmente; pendiente de sincronizar")
            }
        }
    }

    fun syncNow() {
        if (_isManualSyncing.value) return
        viewModelScope.launch {
            _isManualSyncing.value = true
            val result = repository.syncPendingToCloud(currentUserId)
            _isManualSyncing.value = false
            if (result.isSuccess) {
                _uiMessages.tryEmit("Agenda sincronizada con tu cuenta de Google")
            } else {
                _uiMessages.tryEmit("No se pudo conectar con la nube; tus datos siguen seguros en Room")
            }
        }
    }

    private companion object {
        const val LOCAL_USER_ID = "local-device"
        const val TAG = "AgendaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
