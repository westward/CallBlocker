package ua.cv.westward.blocker.ui.stats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ua.cv.westward.blocker.ui.base.BaseFragment
import ua.cv.westward.blocker.ui.compose.AppTheme

@AndroidEntryPoint
class StatsFragment: BaseFragment() {

    private val viewModel: StatsViewModelKt by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { AppTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                StatsScreen(state, viewModel::onAction)
            } }
        }
    }
}
