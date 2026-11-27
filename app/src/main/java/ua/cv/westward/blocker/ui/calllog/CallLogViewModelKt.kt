package ua.cv.westward.blocker.ui.calllog

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.ui.ListFilter
import ua.cv.westward.blocker.persistence.repository.CallLogRepository
import ua.cv.westward.blocker.persistence.repository.RuleRepository
import ua.cv.westward.blocker.persistence.settings.Metadata
import ua.cv.westward.blocker.persistence.settings.Settings
import ua.cv.westward.blocker.ui.mvi.UiMessage
import ua.cv.westward.blocker.ui.mvi.UiMessage.Kind
import ua.cv.westward.blocker.utils.Utils
import ua.cv.westward.blocker.utils.suspendRunCatching
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)

@HiltViewModel
class CallLogViewModelKt @Inject constructor(
    @ApplicationContext private val context: Context,
    private val callLogRepository: CallLogRepository,
    private val ruleRepository: RuleRepository,
    private val settings: Settings
) : ViewModel() {
    // UI state flow
    private val _state = MutableStateFlow(initialState())
    val uiState: StateFlow<CallLogUiState> = _state.asStateFlow()
    // UI messages flow
    private val _messages = Channel<UiMessage<CallLogAction>>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()
    // UI actions flow
    private val actions = MutableSharedFlow<CallLogAction>(extraBufferCapacity = 32)

    private val filterFlow = _state.map { it.filter }.distinctUntilChanged()
    private val transformer = CallLogItemsTransformer(context)

    init {
        // UI Events flow
        viewModelScope.launch {
            actions.collect { action ->
                suspendRunCatching { handle(action) }
                    .onFailure { ex ->
                        Utils.logError(TAG, "$action handler failure", ex)
                        showMessage(Kind.ERROR,R.string.ui_event_failed)
                    }
            }
        }
        // Calls flow
        viewModelScope.launch {
            merge(
                filterFlow,
                actions.filterIsInstance<CallLogAction.Reload>().map { _state.value.filter }
            )
                .flatMapLatest { filter ->
                    callLogRepository.allCalls()
                        .map { calls ->
                            val sectioned = transformer.fromCallList(calls, filter)
                            CallLogData(
                                items = sectioned,
                                hiddenByFilter = calls.isNotEmpty() && sectioned.isEmpty()
                            )
                        }
                        .catch { ex ->
                            Utils.logError(TAG, "Failed to build sectioned call list", ex)
                            showMessage(Kind.ERROR, R.string.call_log_load_error)
                            emit(CallLogData(loadFailed = true))
                        }
                }
                .flowOn(Dispatchers.IO)
                .collect { data ->
                    _state.update { state -> state.copy(data = data) }
                }
        }
    }

    fun onAction(action: CallLogAction) {
        if (!actions.tryEmit(action)) {
            Timber.w("Action dropped: %s", action)
        }
        //todo make Utils.logWarn or extend function with +1 arg of error level
    }

    /* Internal */

    private suspend fun handle(action: CallLogAction) {
        when (action) {
            is CallLogAction.Reload -> {}   //handled by the calls flow
            is CallLogAction.SelectFilter -> selectFilter(action.filter)
        }
    }

    private fun initialState(): CallLogUiState {
        return CallLogUiState(
            filter = ListFilter.fromName(settings.getString(Metadata.CALL_LOG_FILTER)),
            data = CallLogData(),
            blockUnknownCallers = settings.getBoolean(Metadata.BLOCK_UNKNOWN_CALLERS)
        )
    }

    private fun selectFilter(filter: ListFilter) {
        settings.setString(Metadata.CALL_LOG_FILTER, filter.name)
        _state.update { it.copy(filter = filter) }
    }

    private fun showMessage(kind: Kind, @StringRes resId: Int, vararg args: Any) {
        _messages.trySend(UiMessage(kind, resId, *args))
    }

    companion object {
        private const val TAG = "CallLogViewModel"
    }
}
