package ua.cv.westward.blocker.ui.log;

import static ua.cv.westward.blocker.ui.log.LogState.Navigation.SHARE_LOG;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.LogFragmentBinding;
import ua.cv.westward.blocker.model.entity.LogEntity;
import ua.cv.westward.blocker.model.entity.LogLevel;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.base.NavTarget;

@AndroidEntryPoint
public class LogFragment extends BaseFragment {

    static final String TAG = "LogScreen";

    // ================================================================
    // region MenuProvider

    private class LogMenuProvider implements MenuProvider {

        @Override
        public void onCreateMenu( @NonNull Menu menu, @NonNull MenuInflater menuInflater ) {
            menuInflater.inflate( R.menu.menu_log, menu );
        }

        @Override
        public void onPrepareMenu( @NonNull Menu menu ) {
            // Reflect the current autoscroll state in the checkable menu item.
            final MenuItem item = menu.findItem( R.id.action_log_autoscroll );
            if( item != null ) {
                final LogState state = viewModel.getUIState().getValue();
                item.setChecked( state != null && state.autoScroll );
            }
        }

        @Override
        public boolean onMenuItemSelected( @NonNull MenuItem item ) {
            final int actionId = item.getItemId();
            // Save log to file
            if( actionId == R.id.action_log_save ) {
                showSaveLogFileChooser();
                return true;
            }
            // Toggle autoscroll log list when new entries are added
            else if( actionId == R.id.action_log_autoscroll ) {
                viewModel.post( R.id.action_log_autoscroll, !item.isChecked() );
                return true;
            }
            // Set log auto cleanup time
            else if( actionId == R.id.action_log_cleanup_time ) {
                showCleanupDialog();
                return true;
            }
            // Set log level filter
            else if( actionId == R.id.action_set_log_level ) {
                showLogLevelDialog();
                return true;
            }
            // action_log_share, action_log_clear
            else if( actionId == R.id.action_log_share || actionId == R.id.action_log_clear ) {
                viewModel.post( actionId );
                return true;
            }
            return false;
        }
    }

    // endregion

    // ================================================================
    // region Fragment lifecycle

    private LogFragmentBinding binding;
    private LogViewModel viewModel;
    private LogAdapter adapter;

    /** SAF launcher – lets the user choose a file path for saving the log. */
    private final ActivityResultLauncher<String> createDocumentLauncher = registerForActivityResult(
        new ActivityResultContracts.CreateDocument( "text/plain" ),
        uri -> {
            if( uri == null ) return;
            viewModel.post( R.id.action_log_save, uri );
        }
    );

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = LogFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        // Register the fragment's menu with the host activity.
        requireActivity().addMenuProvider( new LogMenuProvider(), getViewLifecycleOwner(), Lifecycle.State.RESUMED );

        // Setup RecyclerView
        final LinearLayoutManager layoutManager = new LinearLayoutManager( view.getContext() );
        final DividerItemDecoration itemDecoration = new DividerItemDecoration( view.getContext(), layoutManager.getOrientation() );
        binding.logRecycler.setLayoutManager( layoutManager );
        binding.logRecycler.addItemDecoration(itemDecoration);
        adapter = new LogAdapter( view.getContext() );
        binding.logRecycler.setAdapter( adapter );

        // Apply system-bar insets so items aren't clipped by the navigation bar in any orientation.
        // Base paddings from XML (top: 4dp, bottom: 8dp) are captured as floor values.
        final int basePadT = binding.logRecycler.getPaddingTop();
        final int basePadB = binding.logRecycler.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener( binding.logRecycler, ( v, insets ) -> {
            final androidx.core.graphics.Insets nav =
                insets.getInsets( WindowInsetsCompat.Type.systemBars() );
            v.setPadding(
                nav.left,
                basePadT,
                nav.right,
                basePadB + nav.bottom
            );
            return insets;
        });

        // Connect ViewModel
        viewModel = new ViewModelProvider( this ).get( LogViewModel.class );
        viewModel.getLog().observe( getViewLifecycleOwner(), this::onLogUpdated );
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            // Invalidate menu when state changes so autoscroll checkmark stays in sync.
            requireActivity().invalidateOptionsMenu();
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
            state.navigation.getTarget().ifPresent( this::dispatchNavigation );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // endregion

    // ================================================================
    // region Private helpers

    /**
     * Handles navigation events emitted by the ViewModel.
     * @param target The navigation target containing the destination and any associated payload.
     */
    private void dispatchNavigation( @NonNull NavTarget<LogState.Navigation> target ) {
        // Share log as plain text via Android Share-sheet.
        // The actual text content is passed via the NavTarget payload to avoid unnecessary
        // re-generation of the log text when the user cancels the share action and tries again.
        if( target.where() == SHARE_LOG ) {
            target.payload().ifPresent( text -> {
                final Intent intent = new Intent( Intent.ACTION_SEND )
                    .setType( "text/plain" )
                    .putExtra( Intent.EXTRA_TEXT, (String) text )
                    .putExtra( Intent.EXTRA_SUBJECT, getString( R.string.log_screen_title ) );
                safeStartActivity( Intent.createChooser( intent, getString( R.string.log_share )));
            });
        }
    }

    /**
     * Updates the log list in the UI when the log data changes.
     * Also handles auto-scrolling to the newest entry if enabled.
     */
    private void onLogUpdated( @Nullable List<LogEntity> entries ) {
        adapter.submitList( entries );

        final boolean empty = entries == null || entries.isEmpty();
        binding.emptyView.setVisibility( empty ? View.VISIBLE : View.GONE );

        // Auto-scroll to the newest (bottom) entry when enabled.
        if( !empty ) {
            final LogState state = viewModel.getUIState().getValue();
            if( state != null && state.autoScroll ) {
                binding.logRecycler.post( () -> {
                    if( binding != null ) {
                        binding.logRecycler.scrollToPosition( adapter.getItemCount() - 1 );
                    }
                });
            }
        }
    }

    /**
     * Shows a dialog for selecting the log auto-cleanup time.
     * When the user selects an option, the selected value is posted to the ViewModel
     * to be saved in the app settings.
     */
    private void showCleanupDialog() {
        final String[] labels = {
            getString( R.string.log_cleanup_3h ),
            getString( R.string.log_cleanup_6h ),
            getString( R.string.log_cleanup_12h ),
            getString( R.string.log_cleanup_1d ),
            getString( R.string.log_cleanup_3d ),
            getString( R.string.log_cleanup_7d ),
        };
        final long[] hours = { 3L, 6L, 12L, 24L, 72L, 168L };

        // Pre-select the currently saved value.
        final LogState state = viewModel.getUIState().getValue();
        final long currentHours = state != null ? state.cleanupHours : AppConstants.LOG_DEFAULT_CLEANUP_HOURS;
        int checkedItem = 3; // default: 1 day
        for( int i = 0; i < hours.length; i++ ) {
            if( hours[i] == currentHours ) { checkedItem = i; break; }
        }

        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.log_cleanup_time )
            .setSingleChoiceItems( labels, checkedItem, ( dialog, which ) -> {
                viewModel.post( R.id.action_log_cleanup_hours, hours[which] );
                dialog.dismiss();
            })
            .setNegativeButton( R.string.cancel, null )
            .show();
    }

    /**
     * Shows a dialog for selecting the log level filter.
     * When the user selects an option, the selected value is posted to the ViewModel
     * to be saved in the app settings.
     */
    private void showLogLevelDialog() {
        final String[] labels = {
            getString( R.string.log_level_debug ),
            getString( R.string.log_level_info ),
            getString( R.string.log_level_warning ),
            getString( R.string.log_level_error )
        };
        final LogState state = viewModel.getUIState().getValue();
        final LogLevel level = state != null ? state.logLevel : LogLevel.INFO;    // default: INFO
        final int checkedItem = mapLogLevelToChoice( level );
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.log_level_set )
            .setSingleChoiceItems( labels, checkedItem, ( dialog, which ) -> {
                final LogLevel selectedLevel = mapChoiceToLogLevel( which );
                viewModel.post( R.id.action_set_log_level, selectedLevel );
                dialog.dismiss();
            })
            .setNegativeButton( R.string.cancel, null )
            .show();
    }

    /**
     * Launches the SAF file chooser to let the user select a location for saving the log file.
     * The actual saving of the log content to the selected file is handled by the ViewModel
     * when it receives the resulting URI from the SAF launcher.
     */
    private void showSaveLogFileChooser() {
        final String fileName = "sms_call_blocker_log.txt";
        createDocumentLauncher.launch( fileName );
    }

    // endregion

    // ================================================================
    // region Mappers

    private static LogLevel mapChoiceToLogLevel( int choice ) {
        switch( choice ) {
            case 0:     return LogLevel.DEBUG;
            case 2:     return LogLevel.WARN;
            case 3:     return LogLevel.ERROR;
            default:    return LogLevel.INFO;
        }
    }

    private static int mapLogLevelToChoice( @NonNull LogLevel level ) {
        switch( level ) {
            case DEBUG: return 0;
            case WARN:  return 2;
            case ERROR: return 3;
            default:    return 1;   // INFO
        }
    }

    // endregion
}
