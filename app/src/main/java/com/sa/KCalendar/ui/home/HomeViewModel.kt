package com.sa.kcalendar.ui.home

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sa.kcalendar.data.model.Greeting
import com.sa.kcalendar.data.model.KashmiriDate
import com.sa.kcalendar.data.model.Proverb
import com.sa.kcalendar.data.model.RemoteConfig
import com.sa.kcalendar.data.repository.KCalendarRepository
import com.sa.kcalendar.data.repository.RemoteConfigRepository
import com.sa.kcalendar.data.repository.SyncResult
import com.sa.kcalendar.util.CalendarConverter
import com.sa.kcalendar.util.HijriEngine
import com.sa.kcalendar.util.KashmiriCalendarManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val gregorianDate: LocalDate = LocalDate.now(),
    val kashmiriDate: KashmiriDate = CalendarConverter.toKashmiriDate(LocalDate.now()),
    val hijriDate: String = "",
    val dailyProverb: Proverb? = null,
    val isLoadingProverb: Boolean = true,
    val remoteConfig: RemoteConfig? = null,
    val syncStatus: SyncResult = SyncResult.Idle,
    val activeGreeting: Greeting? = null,
    val isKashmiriEnabled: Boolean = true
)

class HomeViewModel(
    application: Application,
    private val repository: KCalendarRepository,
    private val configRepository: RemoteConfigRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        updateDateInfo(LocalDate.now())
        fetchDailyProverb()
        observeConfig()
        observeSyncStatus()
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            KashmiriCalendarManager.isKashmiriEnabled(getApplication()).collect { enabled ->
                _uiState.update { it.copy(isKashmiriEnabled = enabled) }
            }
        }
    }

    private fun observeConfig() {
        viewModelScope.launch {
            configRepository.remoteConfig.collect { config ->
                _uiState.update { it.copy(remoteConfig = config) }
                if (config != null) {
                    updateDateInfo(_uiState.value.gregorianDate)
                    checkGreetings(config)
                    checkAdminMessage(config)
                }
            }
        }
    }

    private fun checkAdminMessage(config: RemoteConfig) {
        val msg = config.adminMessage ?: return
        try {
            val today = LocalDate.now()
            val start = LocalDate.parse(msg.startDate)
            val end = LocalDate.parse(msg.endDate)
            if (today < start || today > end) {
                _uiState.update { it.copy(remoteConfig = config.copy(adminMessage = null)) }
            }
        } catch (e: Exception) {
            // Keep message visible if parsing fails
        }
    }

    private fun observeSyncStatus() {
        viewModelScope.launch {
            configRepository.syncStatus.collect { status ->
                _uiState.update { it.copy(syncStatus = status) }
            }
        }
    }

    private fun checkGreetings(config: RemoteConfig) {
        val today = LocalDate.now().toString()
        val greeting = config.greetings.find { it.date == today }
        _uiState.update { it.copy(activeGreeting = greeting) }
    }

    fun toggleKashmiri(enabled: Boolean) {
        viewModelScope.launch {
            KashmiriCalendarManager.setKashmiriEnabled(getApplication(), enabled)
        }
    }

    fun dismissGreeting() {
        _uiState.update { it.copy(activeGreeting = null) }
    }

    fun clearSyncStatus() {
        configRepository.clearSyncStatus()
    }

    private fun updateDateInfo(date: LocalDate) {
        val kashmiriDate = CalendarConverter.toKashmiriDate(date)
        val hDate = HijriEngine.getIslamicForGregorian(date)
        val hijriDateString = "${hDate.day} ${HijriEngine.getMonthName(hDate.month)} ${hDate.year}"
        
        _uiState.update { it.copy(
            gregorianDate = date,
            kashmiriDate = kashmiriDate,
            hijriDate = hijriDateString
        ) }
    }

    private fun fetchDailyProverb() {
        viewModelScope.launch {
            repository.getRandomProverb().collect { proverb ->
                _uiState.update { it.copy(
                    dailyProverb = proverb,
                    isLoadingProverb = false
                ) }
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            configRepository.syncConfig()
        }
    }

    class Factory(
        private val application: Application,
        private val repository: KCalendarRepository,
        private val configRepository: RemoteConfigRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return HomeViewModel(application, repository, configRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
