package ua.cv.westward.blocker.ui.calllog

import android.net.Uri
import ua.cv.westward.blocker.model.entity.CallLogEntity

import ua.cv.westward.blocker.model.ui.ListFilter

sealed interface CallLogAction {
    data class  AddContact(val number: String?): CallLogAction
    data class  Block(val number: String?): CallLogAction
    data class  CallBack(val number: String?): CallLogAction
    data class  CopyNumber(val number: String?): CallLogAction
    data class  Delete(val calls: List<CallLogEntity>): CallLogAction
    data object DeleteCallsAsk: CallLogAction
    data class  DeleteCalls(val option: DeleteOption): CallLogAction
    data class  FindInBrowser(val number: String?): CallLogAction
    data object Reload : CallLogAction
    data object ReloadBlockUnknown: CallLogAction
    data class  SelectFilter(val filter: ListFilter): CallLogAction
    data class  SetBlockUnknown(val enabled: Boolean): CallLogAction
    data class  Unblock(val number: String?): CallLogAction
    data class  Undelete(val calls: List<CallLogEntity>): CallLogAction
    data class  Whitelist(val number: String?): CallLogAction
}

data class CallLogData(
    val items: List<CallDisplayItem> = emptyList(),
    val hiddenByFilter: Boolean = false,
    val loading: Boolean = false,
    val loadFailed: Boolean = false
)

data class CallLogUiState(
    val filter: ListFilter,
    val data: CallLogData,
    val blockUnknownCallers: Boolean
)

sealed interface CallLogNavigation {
    data class AddContact(val number: String): CallLogNavigation
    data class CallBack(val number: String): CallLogNavigation
    data class ConfirmDelete(val options: List<DeleteOption>): CallLogNavigation
    data class CopyNumber(val number: String): CallLogNavigation
    data class FindInBrowser(val uri: Uri): CallLogNavigation
}
