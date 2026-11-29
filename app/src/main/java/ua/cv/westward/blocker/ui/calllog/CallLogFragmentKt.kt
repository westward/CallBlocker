package ua.cv.westward.blocker.ui.calllog

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.provider.ContactsContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.net.toUri
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.ui.PopupMessage
import ua.cv.westward.blocker.ui.base.BaseFragment
import ua.cv.westward.blocker.ui.compose.AppTheme
import ua.cv.westward.blocker.ui.mvi.UiMessage

@AndroidEntryPoint
class CallLogFragmentKt : BaseFragment() {

    private val viewModel: CallLogViewModelKt by viewModels()
    private var deleteOptions by mutableStateOf<List<DeleteOption>?>(null)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { AppTheme {
                // screen content
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                CallLogContent(state.data, viewModel::onAction)

                // optional Delete range dialog
                deleteOptions?.let { options ->
                    DeleteRangeDialog(
                        options = options,
                        onConfirm = { option ->
                            deleteOptions = null
                            viewModel.onAction(CallLogAction.DeleteCalls(option))
                        },
                        onDismiss = { deleteOptions = null }
                    )
                }
            } }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.messages.collect { showMessage(it) } }
                launch { viewModel.navigation.collect { navigate(it) } }
            }
        }
    }

    private fun navigate(target: CallLogNavigation) {
        when (target) {
            // Add number to contacts
            is CallLogNavigation.AddContact -> {
                val intent = Intent(Intent.ACTION_INSERT_OR_EDIT).apply {
                    type = ContactsContract.Contacts.CONTENT_ITEM_TYPE
                    putExtra(ContactsContract.Intents.Insert.PHONE, target.number)
                    putExtra( ContactsContract.Intents.Insert.PHONE_TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE )
                }
                safeStartActivity(intent)
            }
            // Call back phone number
            is CallLogNavigation.CallBack -> {
                val intent = Intent(Intent.ACTION_DIAL, "tel:${target.number}".toUri() )
                safeStartActivity(intent)
            }
            // Choose which range of calls to delete
            is CallLogNavigation.ConfirmDelete -> { deleteOptions = target.options }
            // Copy SMS content to clipboard
            is CallLogNavigation.CopyNumber -> {
                copyToClipboard(target.number)
            }
            // Find phone number with browser
            is CallLogNavigation.FindInBrowser -> {
                val intent = Intent(Intent.ACTION_VIEW, target.uri)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                safeStartActivity( Intent.createChooser( intent, getString( R.string.sms_detail_find_number )))
            }
        }
    }

    private fun showMessage(message: UiMessage<CallLogAction>) {
        if (SystemClock.elapsedRealtime() - message.createdAt > MESSAGE_TTL_MS) return

        val context = requireContext()
        val popup = PopupMessage(message.text.asString(context)).apply {
            if (message.kind == UiMessage.Kind.ERROR) setColor(R.color.snackbar_error)
            message.button?.let { button ->
                setActionText(button.label.asString(context))
                setActionCallback { viewModel.onAction(button.action) }
            }
        }
        showSnackbar(popup)
    }

    companion object {
        private const val MESSAGE_TTL_MS = 5_000L
    }
}
