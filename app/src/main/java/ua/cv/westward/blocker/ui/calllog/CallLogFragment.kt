package ua.cv.westward.blocker.ui.calllog

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.provider.ContactsContract
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.MenuCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.ui.PopupMessage
import ua.cv.westward.blocker.ui.base.BaseFragment
import ua.cv.westward.blocker.ui.base.ListFilterMenu
import ua.cv.westward.blocker.ui.base.ToolbarIcons
import ua.cv.westward.blocker.ui.compose.AppTheme
import ua.cv.westward.blocker.ui.mvi.UiMessage
import ua.cv.westward.blocker.utils.ContactsUtils

@AndroidEntryPoint
class CallLogFragment : BaseFragment() {

    /* MenuProvider */

    private inner class CallLogMenuProvider : MenuProvider {

        private var blockUnknownItem: MenuItem? = null
        private var filterItem: MenuItem? = null

        override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            menuInflater.inflate(R.menu.menu_call_log, menu)
            MenuCompat.setGroupDividerEnabled(menu, true)
            blockUnknownItem = menu.findItem(R.id.action_toggle_block_unknown)
            filterItem = menu.findItem(R.id.action_filter)
        }

        override fun onPrepareMenu(menu: Menu) {
            val filterItem = filterItem ?: return
            val blockUnknownItem = blockUnknownItem ?: return
            val state = viewModel.uiState.value

            // Off is the state to notice: non-contacts get through. A different shape and a
            // red tint make it readable at a glance; the title doubles as the long-press hint.
            if (state.blockUnknownCallers) {
                ToolbarIcons.apply(requireContext(), blockUnknownItem, R.drawable.outline_shield_person_24)
                blockUnknownItem.setTitle(R.string.call_log_block_unknown_state_on)
            } else {
                ToolbarIcons.apply( requireContext(), blockUnknownItem, R.drawable.outline_remove_moderator_24,
                    ContextCompat.getColor( requireContext(), R.color.toolbar_icon_alert ))
                blockUnknownItem.setTitle( R.string.call_log_block_unknown_state_off )
            }
            blockUnknownItem.isChecked = state.blockUnknownCallers

            ListFilterMenu.applyIcon( requireContext(), filterItem, state.filter )
            menu.findItem( ListFilterMenu.menuItemIdOf( state.filter ))?.isChecked = true
        }

        override fun onMenuItemSelected(item: MenuItem): Boolean {
            val filter = ListFilterMenu.fromMenuItemId(item.itemId)
            return when {
                item.itemId == R.id.action_toggle_block_unknown -> {
                    toggleBlockUnknownCallers()
                    true
                }
                filter != null -> {
                    viewModel.onAction(CallLogAction.SelectFilter(filter))
                    true
                }
                item.itemId == R.id.action_delete_calls -> {
                    viewModel.onAction(CallLogAction.DeleteCallsAsk)
                    true
                }
                else -> false
            }
        }
    }

    /* Fragment */

    private val viewModel: CallLogViewModel by viewModels()
    private var deleteOptions by mutableStateOf<List<DeleteOption>?>(null)

    // Blocking non-contacts needs READ_CONTACTS: without it every caller looks unknown.
    // The setting is turned on only once the permission is granted, as in Settings.
    private val contactsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                viewModel.onAction(CallLogAction.SetBlockUnknown(true))
            } else {
                showSnackbar(R.string.stats_contacts_permission_denied, R.color.snackbar_error)
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { AppTheme {
                // screen content
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                CallLogContent(
                    state.data,
                    viewModel::onAction,
                    Modifier.nestedScroll(rememberNestedScrollInteropConnection())
                )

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
        requireActivity().addMenuProvider(CallLogMenuProvider(), viewLifecycleOwner, Lifecycle.State.RESUMED)
        // The view is recreated on return from Settings, where the setting may have changed.
        viewModel.onAction(CallLogAction.ReloadBlockUnknown)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.messages.collect { showMessage(it) } }
                launch { viewModel.navigation.collect { navigate(it) } }
                launch { viewModel.uiState
                    .map { it.filter to it.blockUnknownCallers }
                    .distinctUntilChanged()
                    .collect { requireActivity().invalidateMenu() }
                }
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

    private fun toggleBlockUnknownCallers() {
        val enable = !viewModel.uiState.value.blockUnknownCallers
        if (enable && !ContactsUtils.hasContactsPermission(requireContext())) {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        } else {
            viewModel.onAction(CallLogAction.SetBlockUnknown(enable))
        }
    }

    companion object {
        private const val MESSAGE_TTL_MS = 5_000L
    }
}
