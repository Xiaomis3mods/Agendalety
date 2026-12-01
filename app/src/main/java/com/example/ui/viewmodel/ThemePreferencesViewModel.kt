package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemePreferencesViewModel(
    private val prefsRepository: UserPreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences()
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun setDefaultHearingAlertMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepository.setDefaultHearingAlertMinutes(minutes) }
    }

    fun setDefaultWorkAlertMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepository.setDefaultWorkAlertMinutes(minutes) }
    }

    fun setDefaultPersonalAlertMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepository.setDefaultPersonalAlertMinutes(minutes) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setNotificationsEnabled(enabled) }
    }
}
