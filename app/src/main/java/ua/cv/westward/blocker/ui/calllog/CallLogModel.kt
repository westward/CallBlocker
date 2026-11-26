package ua.cv.westward.blocker.ui.calllog

import ua.cv.westward.blocker.model.ui.ListFilter

sealed interface CallLogAction {
    data object Reload : CallLogAction
    data class SelectFilter(val filter: ListFilter): CallLogAction
}

data class CallLogData(
    val items: List<CallDisplayItem> = emptyList(),
    val hiddenByFilter: Boolean = false,
    val loadFailed: Boolean = false
)

data class CallLogUiState(
    val filter: ListFilter,
    val data: CallLogData,
    val blockUnknownCallers: Boolean
)
