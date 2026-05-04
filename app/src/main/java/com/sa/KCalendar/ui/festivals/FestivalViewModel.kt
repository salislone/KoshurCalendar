package com.sa.kcalendar.ui.festivals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sa.kcalendar.data.model.Festival
import com.sa.kcalendar.data.model.FestivalType
import com.sa.kcalendar.data.repository.KCalendarRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class FestivalUiState(
    val festivals: List<Festival> = emptyList(),
    val searchQuery: String = "",
    val selectedType: FestivalType? = null,
    val isLoading: Boolean = true
)

class FestivalViewModel(private val repository: KCalendarRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(FestivalUiState())
    val uiState: StateFlow<FestivalUiState> = _uiState.asStateFlow()

    private val _allFestivals = MutableStateFlow<List<Festival>>(emptyList())

    init {
        fetchFestivals()
    }

    private fun fetchFestivals() {
        viewModelScope.launch {
            repository.getAllFestivals().collect { festivals ->
                _allFestivals.value = festivals
                filterFestivals()
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        filterFestivals()
    }

    fun onTypeSelected(type: FestivalType?) {
        _uiState.update { it.copy(selectedType = type) }
        filterFestivals()
    }

    private fun filterFestivals() {
        val query = _uiState.value.searchQuery.lowercase()
        val type = _uiState.value.selectedType

        val filtered = _allFestivals.value.filter { festival ->
            val matchesQuery = festival.name.lowercase().contains(query) ||
                    festival.description.lowercase().contains(query)
            val matchesType = type == null || festival.festivalType == type
            matchesQuery && matchesType
        }

        _uiState.update { it.copy(festivals = filtered, isLoading = false) }
    }

    class Factory(private val repository: KCalendarRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(FestivalViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return FestivalViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
