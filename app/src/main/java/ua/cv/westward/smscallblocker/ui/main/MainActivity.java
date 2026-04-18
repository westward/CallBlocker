package ua.cv.westward.smscallblocker.ui.main;

import static android.content.pm.PackageManager.PERMISSION_GRANTED;
import static ua.cv.westward.smscallblocker.persistence.settings.Metadata.COMMON_SELECTED_SCREEN;

import android.app.role.RoleManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.ActivityMainBinding;
import ua.cv.westward.smscallblocker.persistence.settings.Settings;
import ua.cv.westward.smscallblocker.utils.PermissionUtils;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    // ================================================================
    // region Constants

    static final String TAG = "MainActivity";

    /**
     *  Mapping between unique string keys and menu item IDs for main screens.
     */
    public static final String SCREEN_SMS_LIST  = "sms_list";
    public static final String SCREEN_BLACKLIST = "blacklist";
    public static final String SCREEN_CALL_LOG  = "call_log";

    private static final Map<String, Integer> SCREEN_KEY_TO_ID = Map.of(
        SCREEN_SMS_LIST,  R.id.nav_sms_list,
        SCREEN_BLACKLIST, R.id.nav_blacklist,
        SCREEN_CALL_LOG,  R.id.nav_call_log
    );
    private static final Map<Integer, String> SCREEN_ID_TO_KEY = Map.of(
        R.id.nav_sms_list,   SCREEN_SMS_LIST,
        R.id.nav_blacklist, SCREEN_BLACKLIST,
        R.id.nav_call_log,   SCREEN_CALL_LOG
    );

    /**
     * IDs of main fragments (top-level destinations)
     */
    private static final int[] MAIN_FRAGMENT_DESTINATIONS = {
        R.id.nav_sms_list,
        R.id.nav_blacklist,
        R.id.nav_call_log
    };

    /**
     * List of fragment IDs that should be considered full screen.
     */
    private static final int[] FULL_SCREEN_DESTINATIONS = { R.id.settingsFragment, R.id.logFragment };

    // endregion

    // ================================================================
    // region BackPressedCallback

    /**
     * Back press handler to close MainActivity when back is pressed from a main fragment,
     * instead of navigating back to a previous screen.
     */
    private class BackPressedCallback extends OnBackPressedCallback {
        public BackPressedCallback() {
            super( true );
        }

        @Override
        public void handleOnBackPressed() {
            if( navHostFragment != null ) {
                final NavController navController = navHostFragment.getNavController();
                final int destId = navController.getCurrentDestination() != null
                    ? navController.getCurrentDestination().getId()
                    : -1;
                if( isMainFragmentDestination( destId )) {
                    finish();
                    return;
                }
            }
            // Default back behavior
            setEnabled( false );
            getOnBackPressedDispatcher().onBackPressed();
            setEnabled( true );
        }
    }

    // endregion

    // ================================================================
    // region Activity lifecycle and UI setup

    /**
     * A CallScreeningService performs two functions:
     * <p>
     * Call blocking/screening - the service can choose which calls will ring on the user's device,
     * and which will be silently sent to voicemail.
     * Call identification - services which provide call identification functionality can display
     * a user-interface of their choosing which contains identifying information for a call.
     */
    private final ActivityResultLauncher<Intent> callScreeningRoleLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if( result.getResultCode() == RESULT_OK ) {
                Toast.makeText( this, R.string.call_screening_enabled, Toast.LENGTH_SHORT ).show();
            }
        }
    );

    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
        new ActivityResultContracts.RequestMultiplePermissions(),
        this::onPermissionsResult
    );

    @Inject Settings settings;
    private ActivityMainBinding binding;
    private NavHostFragment navHostFragment;            // Cached reference to NavHostFragment for reuse.

    @Override
    protected void onCreate( Bundle savedInstanceState ) {
        super.onCreate( savedInstanceState );
        binding = ActivityMainBinding.inflate( getLayoutInflater() );
        setContentView( binding.getRoot() );
        setSupportActionBar( binding.toolbar );

        final MainViewModel viewModel = new ViewModelProvider( this ).get( MainViewModel.class );
        viewModel.getUIState().observe( this, state -> {
            updateSelectionMode( state.selectionModeActive );
            updateSmsBadgeCount( state.unreadSmsCount );
        });

        navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById( R.id.nav_host );
        if( navHostFragment != null ) {
            final NavController navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController( binding.bottomNav, navController );

            // Restore last selected screen
            if( savedInstanceState == null ) {
                restoreLastSelectedScreen( navController );
            }
            // Save selection on change (store string key)
            binding.bottomNav.setOnItemSelectedListener(item -> selectScreen( navController, item ));

            navController.addOnDestinationChangedListener(
                (controller, destination, arguments) -> manageScreenAppearance( destination ));
        }

        checkAndRequestPermissions();
        // Handle back press using OnBackPressedDispatcher
        getOnBackPressedDispatcher().addCallback(this, new BackPressedCallback() );
    }

    // endregion

    // region Options menu

    @Override
    public boolean onCreateOptionsMenu( Menu menu ) {
        // Only show activity menu if not in a full-screen fragment
        if( navHostFragment != null ) {
            final NavController navController = navHostFragment.getNavController();
            final int destId = navController.getCurrentDestination() != null
                ? navController.getCurrentDestination().getId()
                : -1;
            if( isFullScreenDestination( destId )) {
                return false; // Don't show activity menu for full-screen fragments
            }
        }
        getMenuInflater().inflate( R.menu.main_menu, menu );
        return true;
    }

    @Override
    public boolean onOptionsItemSelected( @NonNull MenuItem item ) {
        if( item.getItemId() == R.id.action_settings ) {
            if( navHostFragment != null ) {
                final NavController navController = navHostFragment.getNavController();
                navController.navigate( R.id.settingsFragment );
            }
            return true;
        }
        if( item.getItemId() == R.id.action_view_log ) {
            if( navHostFragment != null ) {
                final NavController navController = navHostFragment.getNavController();
                navController.navigate( R.id.logFragment );
            }
            return true;
        }
        return super.onOptionsItemSelected( item );
    }

    // endregion

    // ================================================================
    // region Permissions check

    private void checkAndRequestPermissions() {
        final List<String> missing = new ArrayList<>();
        for( String perm : PermissionUtils.REQUIRED_PERMISSIONS ) {
            if( ContextCompat.checkSelfPermission( this, perm ) != PERMISSION_GRANTED ) {
                missing.add( perm );
            }
        }
        if( !missing.isEmpty() ) {
            new MaterialAlertDialogBuilder( this )
                .setTitle( R.string.permissions_required_title )
                .setMessage( R.string.permissions_required_message )
                .setCancelable( false )
                .setPositiveButton( R.string.grant, ( d, w ) -> permissionLauncher.launch( missing.toArray( new String[0] )))
                .setNegativeButton( R.string.later, null )
                .setCancelable( false )
                .show();
        } else {
            promptCallScreeningRole();
        }
    }

    private void onPermissionsResult( @NonNull Map<String, Boolean> results ) {
        boolean allGranted = true;
        for( Boolean granted : results.values() ) {
            if( !Boolean.TRUE.equals( granted )) {
                allGranted = false;
                break;
            }
        }
        if( allGranted ) {
            promptCallScreeningRole();
        } else {
            Toast.makeText( this, R.string.permissions_partially_granted, Toast.LENGTH_LONG ).show();
        }
    }

    // endregion

    // ================================================================
    // region Call screening role

    private void promptCallScreeningRole() {
        final RoleManager roleManager = getSystemService( RoleManager.class );
        if( roleManager == null ) return;
        if( roleManager.isRoleHeld( RoleManager.ROLE_CALL_SCREENING )) return;

        new MaterialAlertDialogBuilder( this )
            .setTitle( R.string.call_screening_title )
            .setMessage( R.string.call_screening_message )
            .setPositiveButton( R.string.enable, ( d, w ) ->
                callScreeningRoleLauncher.launch( roleManager.createRequestRoleIntent( RoleManager.ROLE_CALL_SCREENING ))
            )
            .setNegativeButton( R.string.skip, null )
            .setCancelable( false )
            .show();
    }

    // endregion

    // ================================================================
    // region UI business logic

    /**
     * Returns true if the given destination id is a full screen destination.
     */
    private boolean isFullScreenDestination( int id ) {
        for( int dest : FULL_SCREEN_DESTINATIONS ) {
            if( dest == id ) {
                return true;
            }
        }
        return false;
    }

    private boolean isMainFragmentDestination( int id ) {
        for( int dest : MAIN_FRAGMENT_DESTINATIONS ) {
            if( dest == id ) {
                return true;
            }
        }
        return false;
    }

    private void manageScreenAppearance( @NonNull NavDestination destination ) {
        final boolean isFullScreen = isFullScreenDestination( destination.getId() );
        // AppBar should not be hidden, only customized
        // Set title to destination label if full screen, else default
        if( isFullScreen ) {
            binding.toolbar.setTitle( destination.getLabel() );
            binding.toolbar.setNavigationIcon( R.drawable.ic_close_24 );
            binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed() );
        } else {
            Objects.requireNonNull( getSupportActionBar() ).setDisplayHomeAsUpEnabled( false );
            binding.toolbar.setTitle( R.string.app_name );
            binding.toolbar.setNavigationIcon( null );
            binding.toolbar.setNavigationOnClickListener( null );
        }
        // Hide bottom nav for full screen
        setBottomNavVisibility( !isFullScreen );
        // Invalidate options menu to allow fragment to provide its own
        invalidateOptionsMenu();
    }

    private void restoreLastSelectedScreen( @NonNull NavController navController ) {
        final String key = settings.getString( COMMON_SELECTED_SCREEN );
        if( key == null ) return;

        final Integer screenId = SCREEN_KEY_TO_ID.get( key );
        if( screenId == null ) return;

        if( binding.bottomNav.getSelectedItemId() != screenId ) {
            binding.bottomNav.setSelectedItemId( screenId );
            // Only navigate if not already at the destination
            if( navController.getCurrentDestination() == null ||
                navController.getCurrentDestination().getId() != screenId ) {
                navController.navigate( screenId );
            }
        }
    }

    private boolean selectScreen( @NonNull NavController navController, @NonNull MenuItem item ) {
        // Save string key to settings
        final String key = SCREEN_ID_TO_KEY.get( item.getItemId() );
        if( key != null ) {
            settings.setString( COMMON_SELECTED_SCREEN, key );
        }
        // Let NavigationUI handle navigation
        return NavigationUI.onNavDestinationSelected( item, navController );
    }

    private void setBottomNavVisibility( boolean visible ) {
        // CoordinatorLayout places BottomNavigationView as an overlay (layout_gravity="bottom").
        // navHost needs a bottom margin equal to the nav bar height so its content isn't hidden
        // behind the overlay when the nav bar is visible. When hidden (fullscreen), the margin
        // must be cleared so the fragment fills all the way to the bottom.
        binding.bottomNav.setVisibility( visible ? View.VISIBLE : View.GONE );
        final ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) binding.navHost.getLayoutParams();
        if( visible ) {
            binding.bottomNav.post( () -> {
                lp.bottomMargin = binding.bottomNav.getHeight();
                binding.navHost.setLayoutParams( lp );
            });
        } else {
            lp.bottomMargin = 0;
            binding.navHost.setLayoutParams( lp );
        }
    }

    private void updateSelectionMode( boolean active ) {
        // Delegate visibility + margin management to setBottomNavVisibility so both
        // selection-mode changes and fullscreen navigation stay consistent.
        setBottomNavVisibility( !active );
    }

    private void updateSmsBadgeCount( int count ) {
        final BottomNavigationView bottomNav = binding.bottomNav;
        final BadgeDrawable badge = bottomNav.getOrCreateBadge( R.id.nav_sms_list );
        if( count > 0 ) {
            badge.setVisible( true );
            badge.setNumber( count );
        } else {
            badge.clearNumber();
            badge.setVisible( false );
        }
    }

    // endregion
}
