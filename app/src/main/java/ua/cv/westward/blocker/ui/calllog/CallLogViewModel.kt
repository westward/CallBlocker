package ua.cv.westward.blocker.ui.calllog

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.rx2.await
import kotlinx.coroutines.withContext
import ua.cv.westward.blocker.AppConstants
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.di.IoDispatcher
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.RuleEntity
import ua.cv.westward.blocker.model.ui.ListFilter
import ua.cv.westward.blocker.persistence.repository.CallLogRepository
import ua.cv.westward.blocker.persistence.repository.RuleRepository
import ua.cv.westward.blocker.persistence.settings.Metadata
import ua.cv.westward.blocker.persistence.settings.Settings
import ua.cv.westward.blocker.ui.calllog.CallLogNavigation.FindInBrowser
import ua.cv.westward.blocker.ui.mvi.UdfViewModel
import ua.cv.westward.blocker.ui.mvi.UiMessage
import ua.cv.westward.blocker.ui.mvi.UiMessage.Kind
import ua.cv.westward.blocker.ui.mvi.UiText
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)

@HiltViewModel
class CallLogViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val callLogRepository: CallLogRepository,
    private val ruleRepository: RuleRepository,
    private val settings: Settings,
    @IoDispatcher
    private val ioDispatcher: CoroutineDispatcher
) : UdfViewModel<CallLogUiState, CallLogAction, CallLogNavigation>(initialState(settings)) {

    override val logTag: String get() = "CallLogViewModel"

    // Internal flow: emits a new filter value on each incoming calls filter change
    private val filterFlow = uiState.map { it.filter }.distinctUntilChanged()
    private val transformer = CallLogItemsTransformer(context)
    // Internal trigger: re-subscribes to Room, i.e. reloads the data
    // no buffer: emit() suspends until the calls flow takes the signal
    private val reloadTrigger = MutableSharedFlow<Unit>()

    init {
        // Calls flow.
        // Listens as well on Reload action to re-subscribe to Room, i.e. reload the data.
        viewModelScope.launch {
            merge(
                filterFlow,
                reloadTrigger.map { currentState.filter }
            )
                .flatMapLatest { filter -> transformCallsWithFilter(filter) }
                .flowOn(ioDispatcher)
                .collect { data ->
                    updateState { copy(data = data) }
                }
        }
    }

    override suspend fun handle(action: CallLogAction) {
        when (action) {
            is CallLogAction.AddContact -> navigate(action.number,CallLogNavigation::AddContact)
            is CallLogAction.Block -> blockNumber(action.number)
            is CallLogAction.CallBack -> navigate(action.number,CallLogNavigation::CallBack)
            is CallLogAction.CopyNumber -> navigate(action.number, CallLogNavigation::CopyNumber)
            is CallLogAction.Delete -> deleteNumber(action.calls)
            is CallLogAction.DeleteCallsAsk -> confirmDeleteRange()
            is CallLogAction.DeleteCalls -> deleteRange(action.option)
            is CallLogAction.FindInBrowser -> navigate(action.number) { number ->
                FindInBrowser((AppConstants.GOOGLE_SEARCH_URL + Uri.encode(number)).toUri())
            }
            is CallLogAction.Reload -> reloadTrigger.emit(Unit)
            is CallLogAction.ReloadBlockUnknown -> reloadBlockUnknown()
            is CallLogAction.SelectFilter -> selectFilter(action.filter)
            is CallLogAction.SetBlockUnknown -> setBlockUnknown(action.enabled)
            is CallLogAction.Unblock -> unblockNumber(action.number)
            is CallLogAction.Undelete -> undeleteNumber(action.calls)
            is CallLogAction.Whitelist -> whitelistNumber(action.number)
        }
    }

    private suspend fun blockNumber(rawNumber: String?) {
        val number = validateNumber(rawNumber) ?: return
        withContext(ioDispatcher) {
            ruleRepository.addRule(
                RuleEntity.Builder()
                    .type( RuleEntity.TYPE_BLACKLIST )
                    .phoneNumber( number )
                    .blockCalls( true )
                    .blockSms( true )
                    .note( "Blocked from call log" )
                    .build()
            ).await()
        }
        showMessage(UiMessage(Kind.INFO,
            UiText(R.string.number_blocked, number),
            UiMessage.Button(
                UiText(R.string.undo),
                CallLogAction.Unblock(number)
            )
        ))
    }

    /**
     * Counts each delete range against a single `now`, then hands the surviving
     * options to the UI.
     *
     * The ranges are not always nested: in January "older than previous month" reaches
     * further back than "older than this year", and in February the two coincide. Sorting
     * by cutoff and dropping duplicates keeps the dialog ordered least-destructive-first
     * and free of identical rows in every month.
     */
    private suspend fun confirmDeleteRange() {
        val now = System.currentTimeMillis()
        val options: List<DeleteOption> = withContext(ioDispatcher) {
            val all = countFor(DeleteRange.ALL, now)
            val prevMonth = countFor(DeleteRange.BEFORE_PREV_MONTH, now)
            val thisYear = countFor(DeleteRange.BEFORE_THIS_YEAR, now)
            val candidates = listOf(thisYear, prevMonth, all ).sortedBy { it.cutoff }

            val result = mutableListOf<DeleteOption>()
            var previousCutoff = Long.MIN_VALUE
            for(option in candidates) {
                if (option.count == 0) continue
                if (option.cutoff == previousCutoff) continue
                result.add(option)
                previousCutoff = option.cutoff
            }
            result
        }

        if (options.isEmpty()) {
            showMessage(Kind.INFO,R.string.call_log_delete_nothing)
        } else {
            navigate(CallLogNavigation.ConfirmDelete(options))
        }
    }

    private suspend fun countFor(range: DeleteRange, now: Long): DeleteOption {
        val cutoff = range.cutoff(now)
        val count = callLogRepository.countCallsOlderThan(cutoff).await()
        return DeleteOption(range, cutoff, count)
    }

    private suspend fun deleteRange(option: DeleteOption) {
        withContext(ioDispatcher) {
            callLogRepository.deleteCallsOlderThan(option.cutoff).await()
        }
        showMessage(UiMessage(Kind.INFO,
            UiText.Plural(R.plurals.call_log_deleted, option.count)
        ))
    }

    private suspend fun deleteNumber(calls: List<CallLogEntity>) {
        withContext(ioDispatcher) {
            callLogRepository.deleteCalls(calls).await()
        }
        val number = calls.first().phoneNumber ?: context.getString(R.string.stats_hidden_number)
        showMessage(UiMessage(Kind.INFO,
            UiText(R.string.number_deleted, number),
            UiMessage.Button(
                UiText(R.string.undo),
                CallLogAction.Undelete(calls)
            )
        ))
    }

    private fun navigate(number: String?, block: (String) -> CallLogNavigation) {
        if (number.isNullOrBlank()) {
            showMessage(Kind.INFO, R.string.action_number_hidden)
            return
        }
        navigate(block(number))
    }

    private fun reloadBlockUnknown() {
        updateState { copy(blockUnknownCallers = settings.getBoolean(Metadata.BLOCK_UNKNOWN_CALLERS)) }
    }

    private fun selectFilter(filter: ListFilter) {
        settings.setString(Metadata.CALL_LOG_FILTER, filter.name)
        updateState { copy(filter = filter) }
    }

    private fun setBlockUnknown(enabled: Boolean) {
        settings.setBoolean(Metadata.BLOCK_UNKNOWN_CALLERS, enabled)
        updateState { copy(blockUnknownCallers = enabled) }
        showMessage(UiMessage(Kind.INFO,
            UiText(if (enabled) R.string.call_log_block_unknown_on
            else R.string.call_log_block_unknown_off)
        ))
    }

    private fun transformCallsWithFilter(filter: ListFilter): Flow<CallLogData> = callLogRepository.allCalls()
        .map { calls ->
            val sectioned = transformer.fromCallList(calls, filter)
            CallLogData(
                items = sectioned,
                hiddenByFilter = calls.isNotEmpty() && sectioned.isEmpty()
            )
        }
        .catch { ex ->  //NOSONAR
            logError("Failed to build sectioned call list", ex)
            emit(CallLogData(loadFailed = true))
        }

    private suspend fun unblockNumber(rawNumber: String?) {
        val number = validateNumber(rawNumber) ?: return
        withContext(ioDispatcher) {
            ruleRepository.deleteRuleByNumber(number).await()
        }
    }

    private suspend fun undeleteNumber(calls: List<CallLogEntity>) {
        withContext(ioDispatcher) {
            callLogRepository.insertCalls(calls).await()
        }
    }

    private fun validateNumber(number: String?): String? {
        if (number.isNullOrBlank()) {
            showMessage(Kind.INFO, R.string.action_number_hidden)
            return null
        }
        return number
    }

    private suspend fun whitelistNumber(rawNumber: String?) {
        val number = validateNumber(rawNumber) ?: return
        withContext(ioDispatcher) {
            ruleRepository.addRule(
                RuleEntity.Builder()
                    .type( RuleEntity.TYPE_WHITELIST )
                    .phoneNumber( number )
                    .blockCalls( false )
                    .blockSms( false )
                    .note( "Whitelisted from call log" )
                    .build()
            ).await()
        }
        showMessage(UiMessage(Kind.INFO,
            UiText(R.string.number_whitelisted, number),
            UiMessage.Button(
                UiText(R.string.undo),
                CallLogAction.Unblock(number)
            )
        ))
    }

    private companion object {
        private fun initialState(settings: Settings): CallLogUiState {
            return CallLogUiState(
                filter = ListFilter.fromName(settings.getString(Metadata.CALL_LOG_FILTER)),
                data = CallLogData(),
                blockUnknownCallers = settings.getBoolean(Metadata.BLOCK_UNKNOWN_CALLERS)
            )
        }
    }
}
