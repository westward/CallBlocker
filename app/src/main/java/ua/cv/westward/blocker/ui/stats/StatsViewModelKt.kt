package ua.cv.westward.blocker.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.rx2.await
import kotlinx.coroutines.withContext
import ua.cv.westward.blocker.model.stats.StatsPeriod
import ua.cv.westward.blocker.persistence.repository.StatsRepository
import ua.cv.westward.blocker.persistence.settings.Metadata
import ua.cv.westward.blocker.persistence.settings.Settings
import ua.cv.westward.blocker.utils.Utils
import ua.cv.westward.blocker.utils.suspendRunCatching
import javax.inject.Inject

@HiltViewModel
class StatsViewModelKt @Inject constructor(
    private val statsRepository: StatsRepository,
    private val settings: Settings
): ViewModel() {

    private val _state = MutableStateFlow(initialState())
    val uiState: StateFlow<StatsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val period = _state.value.period
            withContext(Dispatchers.IO) {
                suspendRunCatching { statsRepository.loadStats(period).await() }
            }
                .onSuccess { data -> _state.update { it.copy(statsData = data) } }
                .onFailure { ex -> Utils.logError(TAG, "Failed to load statistics", ex) }
        }
    }

    private fun initialState(): StatsUiState {
        val name = settings.getString(Metadata.STATS_PERIOD)
        return StatsUiState(StatsPeriod.entries.firstOrNull { it.name == name } ?: StatsPeriod.TODAY)
    }

    companion object {
        private const val TAG = "StatsViewModelKt"
    }
}
