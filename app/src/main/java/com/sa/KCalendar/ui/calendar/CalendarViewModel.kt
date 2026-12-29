package com.sa.kcalendar.ui.calendar

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sa.kcalendar.data.model.Festival
import com.sa.kcalendar.data.model.FestivalType
import com.sa.kcalendar.data.model.RemoteConfig
import com.sa.kcalendar.data.repository.KCalendarRepository
import com.sa.kcalendar.data.repository.RemoteConfigRepository
import com.sa.kcalendar.data.repository.SyncResult
import com.sa.kcalendar.util.CalendarConverter
import com.sa.kcalendar.util.HijriEngine
import com.sa.kcalendar.util.KashmiriCalendarManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val days: List<CalendarDay> = emptyList(),
    val remoteConfig: RemoteConfig? = null,
    val selectedDate: LocalDate? = null,
    val selectedDateFestivals: List<Festival> = emptyList(),
    val isKashmiriEnabled: Boolean = true,
    val syncStatus: SyncResult = SyncResult.Idle,
    val hijriLabel: String = "",
    val kashmiriLabel: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class CalendarDay(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val hijriDay: Int,
    val hijriMonthName: String,
    val kashmiriDay: Int,
    val kashmiriMonthName: String,
    val festivals: List<Festival> = emptyList(),
    val isBankHoliday: Boolean = false
)

class CalendarViewModel(
    private val app: Application,
    private val repository: KCalendarRepository,
    private val configRepository: RemoteConfigRepository
) : AndroidViewModel(app) {

    private val TAG = "CalendarViewModel"
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private val _allFestivals = MutableStateFlow<List<Festival>>(emptyList())
    private var calculationJob: Job? = null
    
    // Memory Cache for instantaneous month swiping
    private val monthCache = ConcurrentHashMap<YearMonth, Triple<List<CalendarDay>, String, String>>()

    init {
        observeSettings()
        observeFestivals()
        observeConfig()
        observeSyncStatus()
        
        // Immediate background pre-calculation for the next 2 years
        precalculateRange(YearMonth.now(), 24)
    }

    private fun precalculateRange(start: YearMonth, months: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            var current = start.minusMonths(3) // Pre-calculate 3 months back as well
            repeat(months + 6) {
                if (!monthCache.containsKey(current)) {
                    calculateSilent(current)
                }
                current = current.plusMonths(1)
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            KashmiriCalendarManager.isKashmiriEnabled(app).collect { enabled ->
                _uiState.update { it.copy(isKashmiriEnabled = enabled) }
            }
        }
    }

    private fun observeFestivals() {
        viewModelScope.launch {
            repository.getAllFestivals()
                .catch { Log.e(TAG, "Fest load fail", it) }
                .collect { festivals ->
                    _allFestivals.value = festivals
                    monthCache.clear()
                    generateCalendarDays(_uiState.value.currentMonth)
                    precalculateRange(_uiState.value.currentMonth, 12)
                }
        }
    }

    private fun observeConfig() {
        viewModelScope.launch {
            configRepository.remoteConfig.collect { config ->
                _uiState.update { it.copy(remoteConfig = config) }
                if (config != null) {
                    try {
                        HijriEngine.updateConfig(config.islamicOverrides, config.knownMonthLengths)
                        monthCache.clear()
                        generateCalendarDays(_uiState.value.currentMonth)
                        precalculateRange(_uiState.value.currentMonth, 12)
                    } catch (e: Exception) { }
                }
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
            KashmiriCalendarManager.setKashmiriEnabled(app, enabled)
        }
    }

    fun syncNow() = viewModelScope.launch { configRepository.syncConfig() }
    fun clearSyncStatus() = configRepository.clearSyncStatus()
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    fun nextMonth() {
        val target = _uiState.value.currentMonth.plusMonths(1)
        generateCalendarDays(target)
    }

    fun previousMonth() {
        val target = _uiState.value.currentMonth.minusMonths(1)
        generateCalendarDays(target)
    }

    fun goToToday() {
        val target = YearMonth.now()
        generateCalendarDays(target)
    }

    fun onDateSelected(date: LocalDate?) {
        if (date == null) {
            _uiState.update { it.copy(selectedDate = null, selectedDateFestivals = emptyList()) }
            return
        }
        
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val hDate = HijriEngine.getIslamicForGregorian(date)
                val festivals = _allFestivals.value.filter { matchFestival(it, date, hDate) }
                val isBankHoliday = date.dayOfWeek.value == 6 && (date.dayOfMonth in 8..14 || date.dayOfMonth in 22..28)
                
                val finalFestivals = if (isBankHoliday) {
                    festivals + Festival(name = "Bank Holiday", description = "2nd/4th Saturday", festivalType = FestivalType.ANNEXURE_D)
                } else festivals

                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(selectedDate = date, selectedDateFestivals = finalFestivals) }
                }
            } catch (e: Exception) { }
        }
    }

    private fun matchFestival(festival: Festival, date: LocalDate, hDate: HijriEngine.HijriDate): Boolean {
        return try {
            val gDate = festival.gregorianDate
            val matchesGregorian = when {
                gDate == null -> false
                gDate.length == 10 -> gDate == date.toString()
                gDate.length == 5 -> {
                    val m = date.monthValue
                    val d = date.dayOfMonth
                    val targetM = gDate.substring(0, 2).toIntOrNull() ?: -1
                    val targetD = gDate.substring(3, 5).toIntOrNull() ?: -1
                    m == targetM && d == targetD
                }
                else -> false
            }
            
            val hMatches = if (festival.hijriMonth == hDate.month && festival.hijriDay == hDate.day) true
            else if (festival.hijriDate != null) {
                val hd = hDate.day
                val hm = hDate.month
                val targetHM = festival.hijriMonth ?: -1
                val targetHD = festival.hijriDay ?: -1
                (hm == targetHM && hd == targetHD) || festival.hijriDate.contains(String.format(Locale.US, "%02d-%02d", hm, hd))
            } else false

            val isJamatUlVida = festival.name.contains("Jumat-ul-Vida", true) && HijriEngine.isJamatUlVida(date, hDate)
            val isFriMiraj = festival.name.contains("Shab-i-Miraj", true) && HijriEngine.isFridayFollowingShabIMiraj(date, hDate)
            val isFriMilad = festival.name.contains("Eid-i-Milad", true) && HijriEngine.isFridayFollowingEidMilad(date, hDate)

            matchesGregorian || hMatches || isJamatUlVida || isFriMiraj || isFriMilad
        } catch (e: Exception) { false }
    }

    private fun generateCalendarDays(yearMonth: YearMonth) {
        monthCache[yearMonth]?.let { cached ->
            _uiState.update { it.copy(
                currentMonth = yearMonth,
                days = cached.first,
                hijriLabel = cached.second,
                kashmiriLabel = cached.third,
                isLoading = false
            ) }
            // Trigger pre-calc for neighbors
            precalculateRange(yearMonth, 3)
            return
        }

        calculationJob?.cancel()
        _uiState.update { it.copy(isLoading = true, currentMonth = yearMonth) }
        
        calculationJob = viewModelScope.launch(Dispatchers.Default) {
            val result = calculateInternal(yearMonth)
            monthCache[yearMonth] = result
            
            if (!isActive) return@launch
            
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(
                    days = result.first, 
                    hijriLabel = result.second, 
                    kashmiriLabel = result.third, 
                    isLoading = false
                ) }
            }
        }
    }

    private fun calculateSilent(yearMonth: YearMonth) {
        val result = calculateInternal(yearMonth)
        monthCache[yearMonth] = result
    }

    private fun calculateInternal(yearMonth: YearMonth): Triple<List<CalendarDay>, String, String> {
        val firstDayOfMonth = yearMonth.atDay(1)
        val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value % 7
        val startDate = firstDayOfMonth.minusDays(firstDayOfWeek.toLong())
        
        val currentFests = _allFestivals.value
        val days = (0 until 42).map { i ->
            val date = startDate.plusDays(i.toLong())
            val hDate = HijriEngine.getIslamicForGregorian(date)
            val kDate = CalendarConverter.toKashmiriDate(date)
            val festivals = currentFests.filter { matchFestival(it, date, hDate) }
            val isBankHoliday = date.dayOfWeek.value == 6 && (date.dayOfMonth in 8..14 || date.dayOfMonth in 22..28)

            CalendarDay(
                date = date,
                isCurrentMonth = date.month == yearMonth.month && date.year == yearMonth.year,
                isToday = date == LocalDate.now(),
                hijriDay = hDate.day,
                hijriMonthName = HijriEngine.getShortMonthName(hDate.month),
                kashmiriDay = kDate.day,
                kashmiriMonthName = kDate.monthName,
                festivals = festivals,
                isBankHoliday = isBankHoliday
            )
        }

        val currentMonthDays = days.filter { it.isCurrentMonth }
        val hLabel = if (currentMonthDays.isNotEmpty()) {
            val startH = HijriEngine.getIslamicForGregorian(currentMonthDays.first().date)
            val endH = HijriEngine.getIslamicForGregorian(currentMonthDays.last().date)
            if (startH.month != endH.month) "${HijriEngine.getShortMonthName(startH.month)}-${HijriEngine.getShortMonthName(endH.month)} ${startH.year}"
            else "${HijriEngine.getMonthName(startH.month)} ${startH.year}"
        } else ""

        val kLabel = if (currentMonthDays.isNotEmpty()) {
            val startK = CalendarConverter.toKashmiriDate(currentMonthDays.first().date)
            val endK = CalendarConverter.toKashmiriDate(currentMonthDays.last().date)
            if (startK.monthName != endK.monthName) "${startK.monthName.take(5)}-${endK.monthName.take(5)} ${startK.year}"
            else "${startK.monthName} ${startK.year}"
        } else ""
        
        return Triple(days, hLabel, kLabel)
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
