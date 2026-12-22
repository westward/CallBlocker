package ua.cv.westward.blocker.ui.stats

import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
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
class StatsFragment: BaseFragment() {

    private val viewModel: StatsViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { AppTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                StatsScreen(
                    state,
                    viewModel::onAction,
                    Modifier.nestedScroll(rememberNestedScrollInteropConnection())
                )
            } }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.messages.collect { showMessage(it) }
            }
        }
    }

    private fun showMessage(message: UiMessage<StatsAction>) {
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
