package com.sa.kcalendar.ui.calendar

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sa.kcalendar.data.model.Festival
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
import java.time.YearMonth

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val days: List<CalendarDay> = emptyList(),
    val festivals: List<Festival> = emptyList(),
    val remoteConfig: RemoteConfig? = null,
    val selectedDate: LocalDate? = null,
    val selectedDateFestivals: List<Festival> = emptyList(),
    val isKashmiriEnabled: Boolean = true,
    val syncStatus: SyncResult = SyncResult.Idle
)

data class CalendarDay(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val hijriDay: Int,
    val hijriMonthName: String,
    val kashmiriDay: Int,
    val kashmiriMonthName: String,
    val festivals: List<Festival> = emptyList()
)

class CalendarViewModel(
    application: Application,
    private val repository: KCalendarRepository,
    private val configRepository: RemoteConfigRepository
) : AndroidViewModel(application) {

    private val TAG = "CalendarViewModel"
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private val _allFestivals = MutableStateFlow<List<Festival>>(emptyList())

    init {
        observeSettings()
        observeFestivals()
        observeConfig()
        observeSyncStatus()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            KashmiriCalendarManager.isKashmiriEnabled(getApplication()).collect { enabled ->
                _uiState.update { it.copy(isKashmiriEnabled = enabled) }
            }
        }
    }

    private fun observeFestivals() {
        viewModelScope.launch {
            repository.getAllFestivals().collect { festivals ->
                _allFestivals.value = festivals
                generateCalendarDays(_uiState.value.currentMonth)
            }
        }
    }

    private fun observeConfig() {
        viewModelScope.launch {
            configRepository.remoteConfig.collect { config ->
                _uiState.update { it.copy(remoteConfig = config) }
                if (config != null) {
                    HijriEngine.updateConfig(config.islamicOverrides, config.knownMonthLengths)
                }
                generateCalendarDays(_uiState.value.currentMonth)
            }
        }
    }

    private fun observeSyncStatus() {
        viewModelScope.launch {
            configRepository.syncStatus.collect { status ->
                _uiState.update { it.copy(syncStatus = status) }
            }
        }
    }

    fun toggleKashmiri(enabled: Boolean) {
        viewModelScope.launch {
            KashmiriCalendarManager.setKashmiriEnabled(getApplication(), enabled)
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            configRepository.syncConfig()
        }
    }

    fun clearSyncStatus() {
        configRepository.clearSyncStatus()
    }

    fun nextMonth() {
        val next = _uiState.value.currentMonth.plusMonths(1)
        generateCalendarDays(next)
    }

    fun previousMonth() {
        val prev = _uiState.value.currentMonth.minusMonths(1)
        generateCalendarDays(prev)
    }

    fun goToToday() {
        generateCalendarDays(YearMonth.now())
    }

    fun onDateSelected(date: LocalDate?) {
        if (date == null) {
            _uiState.update { it.copy(selectedDate = null, selectedDateFestivals = emptyList()) }
            return
        }
        val hDate = HijriEngine.getIslamicForGregorian(date)
        val festivals = _allFestivals.value.filter { 
            it.gregorianDate == date.toString() || 
            (it.hijriMonth == hDate.month && it.hijriDay == hDate.day) ||
            (it.name == "Jumat-ul-Vida*" && HijriEngine.isJamatUlVida(date))
        }
        _uiState.update { it.copy(selectedDate = date, selectedDateFestivals = festivals) }
    }

    private fun generateCalendarDays(yearMonth: YearMonth) {
        val firstDayOfMonth = yearMonth.atDay(1)
        val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value % 7 // Sunday = 0
        val startDate = firstDayOfMonth.minusDays(firstDayOfWeek.toLong())
        
        val days = mutableListOf<CalendarDay>()
        var currentDate = startDate
        
        repeat(42) {
            val hDate = HijriEngine.getIslamicForGregorian(currentDate)
            val kDate = CalendarConverter.toKashmiriDate(currentDate)
            
            val festivals = _allFestivals.value.filter { festival ->
                festival.gregorianDate == currentDate.toString() || 
                (festival.hijriMonth == hDate.month && festival.hijriDay == hDate.day) ||
                (festival.name == "Jumat-ul-Vida*" && HijriEngine.isJamatUlVida(currentDate))
            }
            
            days.add(CalendarDay(
                date = currentDate,
                isCurrentMonth = currentDate.month == yearMonth.month && currentDate.year == yearMonth.year,
                isToday = currentDate == LocalDate.now(),
                hijriDay = hDate.day,
                hijriMonthName = HijriEngine.getShortMonthName(hDate.month),
                kashmiriDay = kDate.day,
                kashmiriMonthName = kDate.monthName,
                festivals = festivals
            ))
            currentDate = currentDate.plusDays(1)
        }
        
        _uiState.update { it.copy(currentMonth = yearMonth, days = days) }
    }

    class Factory(
        private val application: Application,
        private val repository: KCalendarRepository,
        private val configRepository: RemoteConfigRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CalendarViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CalendarViewModel(application, repository, configRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
