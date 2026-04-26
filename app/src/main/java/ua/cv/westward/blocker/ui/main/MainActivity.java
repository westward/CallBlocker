package ua.cv.westward.blocker.ui.main;

import static android.content.pm.PackageManager.PERMISSION_GRANTED;
import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static ua.cv.westward.blocker.persistence.settings.Metadata.COMMON_SELECTED_SCREEN;

import android.app.role.RoleManager;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.ActivityMainBinding;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.utils.PermissionUtils;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    static final String TAG = "MainActivity";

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
                if( AppScreen.isTopLevelId( destId )) {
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
    private AppBarConfiguration appBarConfiguration;   // Top-level destinations (no back arrow).

    @Override
    protected void onCreate( Bundle savedInstanceState ) {
        super.onCreate( savedInstanceState );
        // Enable edge-to-edge: app draws behind system bars.
        // Required on API 29–34; enforced automatically on API 35+.
        WindowCompat.setDecorFitsSystemWindows( getWindow(), false );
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

            // Configure top-level destinations (ActionBar shows no back arrow on these)
            appBarConfiguration = new AppBarConfiguration.Builder( AppScreen.getTopLevelIds() ).build();
            // Single toolbar: the activity ActionBar handles title and back arrow for all fragments.
            NavigationUI.setupActionBarWithNavController( this, navController, appBarConfiguration );

            // Restore last selected screen
            if( savedInstanceState == null ) {
                restoreLastSelectedScreen( navController );
            }
            // Save selection on change (store string key)
            binding.bottomNav.setOnItemSelectedListener(item -> selectScreen( navController, item ));

            navController.addOnDestinationChangedListener(
                (controller, destination, arguments) -> {
                    // Hide avatar unless we're on SmsDetailFragment
                    if (destination.getId() != R.id.nav_sms_detail) {
                        setToolbarAvatarVisibility( View.GONE );
                    }
                    manageScreenAppearance( destination );
                });
        }

        checkAndRequestPermissions();
        // Handle back press using OnBackPressedDispatcher
        getOnBackPressedDispatcher().addCallback(this, new BackPressedCallback() );
    }

    @Override
    public boolean onSupportNavigateUp() {
        if( navHostFragment != null ) {
            return NavigationUI.navigateUp( navHostFragment.getNavController(), appBarConfiguration )
                || super.onSupportNavigateUp();
        }
        return super.onSupportNavigateUp();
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
            // Don't show activity menu for non-top level fragments
            if( !AppScreen.isTopLevelId( destId )) {
                return false;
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
                navController.navigate( R.id.nav_settings );
            }
            return true;
        }
        if( item.getItemId() == R.id.action_view_log ) {
            if( navHostFragment != null ) {
                final NavController navController = navHostFragment.getNavController();
                navController.navigate( R.id.nav_log );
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

    private void manageScreenAppearance( @NonNull NavDestination destination ) {
        setBottomNavVisibility( AppScreen.isTopLevelId( destination.getId() ));
        invalidateOptionsMenu();
    }

    private void restoreLastSelectedScreen( @NonNull NavController navController ) {
        final String key = settings.getString( COMMON_SELECTED_SCREEN );
        final int screenId = AppScreen.getIdByKey( key );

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
        // Save top selected screen ID to settings
        final String key = AppScreen.getKeyById( item.getItemId() );
        settings.setString( COMMON_SELECTED_SCREEN, key );
        // Let NavigationUI handle navigation
        return NavigationUI.onNavDestinationSelected( item, navController );
    }

    private void setBottomNavVisibility( boolean visible ) {
        // FragmentContainerView and BottomNavigationView are stacked vertically inside a
        // LinearLayout, so toggling GONE/VISIBLE on the bottom nav automatically resizes the
        // fragment view — no bottom-margin manipulation needed.
        binding.bottomNav.setVisibility( visible ? VISIBLE : GONE );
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

        /**
     * Sets the drawable for the toolbar avatar.
     */
    public void setToolbarAvatarDrawable(Drawable drawable) {
        ShapeableImageView avatar = findViewById(R.id.toolbar_avatar);
        if (avatar != null) {
            avatar.setImageDrawable(drawable);
        }
    }

    /**
     * Sets the visibility for the toolbar avatar.
     * @param visibility View.VISIBLE, View.INVISIBLE, or View.GONE
     */
    public void setToolbarAvatarVisibility(int visibility) {
        ShapeableImageView avatar = findViewById(R.id.toolbar_avatar);
        if (avatar != null) {
            avatar.setVisibility(visibility);
        }
    }

    // endregion
}
