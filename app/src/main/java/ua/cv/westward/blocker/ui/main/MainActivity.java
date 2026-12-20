package ua.cv.westward.blocker.ui.main;

import static android.Manifest.permission.READ_CONTACTS;
import static android.content.pm.PackageManager.PERMISSION_GRANTED;
import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static androidx.core.view.WindowInsetsCompat.Type.displayCutout;
import static androidx.core.view.WindowInsetsCompat.Type.systemBars;
import static ua.cv.westward.blocker.persistence.settings.Metadata.COMMON_SELECTED_SCREEN;

import android.annotation.SuppressLint;
import android.app.role.RoleManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.MenuCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.ActivityMainBinding;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.component.ContactAvatarLoader;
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
            if( isCurrentScreenTopLevel() ) {
                finish();
                return;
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
            promptNotificationListenerRole();
        }
    );

    private final ActivityResultLauncher<String[]> requiredPermissionLauncher = registerForActivityResult(
        new ActivityResultContracts.RequestMultiplePermissions(),
        this::onRequiredPermissionsResult
    );

    private final ActivityResultLauncher<String[]> optionalPermissionLauncher = registerForActivityResult(
        new ActivityResultContracts.RequestMultiplePermissions(),
        this::onOptionalPermissionsResult
    );

    /** Inset types whose side parts the fragment container takes over. Set one by one:
     *  Builder.setInsets() with a mask would write the same value into every type of it. */
    private static final int[] SIDE_INSET_TYPES = {
        WindowInsetsCompat.Type.statusBars(),
        WindowInsetsCompat.Type.navigationBars(),
        WindowInsetsCompat.Type.captionBar(),
        WindowInsetsCompat.Type.displayCutout()
    };
    
    @Inject Settings settings;
    private ActivityMainBinding binding;
    private NavHostFragment navHostFragment;
    private NavController navController;
    private AppBarConfiguration appBarConfiguration;    // Top-level destinations (no back arrow).
    private boolean isSelectionMode;                    // Whether selection mode is active in the current screen.

    @Override
    protected void onCreate( Bundle savedInstanceState ) {
        super.onCreate( savedInstanceState );
        // Enable edge-to-edge: app draws behind system bars.
        // Required on API 29–34; enforced automatically on API 35+.
        WindowCompat.setDecorFitsSystemWindows( getWindow(), false );
        binding = ActivityMainBinding.inflate( getLayoutInflater() );
        setContentView( binding.getRoot() );
        setSupportActionBar( binding.toolbar );

        // Landscape: the navigation bar sits on a side; keep toolbar content out from under it.
        // The bar's background still runs edge to edge.
        ViewCompat.setOnApplyWindowInsetsListener( binding.toolbar, (v, insets) -> {
            final Insets bars = insets.getInsets( systemBars() | displayCutout() );
            v.setPadding( bars.left, v.getPaddingTop(), bars.right, v.getPaddingBottom() );
            return insets;
        });

        // Side insets (landscape navigation bar, camera cutout) for all screens in one place:
        // pad the fragment container and hand the fragments zero side insets.
        ViewCompat.setOnApplyWindowInsetsListener( binding.navHost, (v, insets) -> {
            final Insets side = insets.getInsets( systemBars() | displayCutout() );
            v.setPadding( side.left, v.getPaddingTop(), side.right, v.getPaddingBottom() );

            final WindowInsetsCompat.Builder builder = new WindowInsetsCompat.Builder( insets );
            for( int type : SIDE_INSET_TYPES ) {
                final Insets i = insets.getInsets( type );
                builder.setInsets( type, Insets.of( 0, i.top, 0, i.bottom ));
            }
            return builder.build();
        });

        final MainViewModel viewModel = new ViewModelProvider( this ).get( MainViewModel.class );
        viewModel.getUIState().observe( this, state -> {
            isSelectionMode = state.selectionModeActive;
            setBottomNavVisibility( isCurrentScreenTopLevel() && !isSelectionMode );
            updateSmsBadgeCount( state.unreadSmsCount );
        });

        navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById( R.id.nav_host );
        if( navHostFragment != null ) {
            navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController( binding.bottomNav, navController );

            // Configure top-level destinations (ActionBar shows no back arrow on these)
            appBarConfiguration = new AppBarConfiguration.Builder( AppScreenInfo.getTopLevelIds() ).build();
            // Single toolbar: the activity ActionBar handles title and back arrow for all fragments.
            NavigationUI.setupActionBarWithNavController( this, navController, appBarConfiguration );

            // Restore last selected screen OR open the requested screen (Intent argument)
            if( savedInstanceState == null ) {
                final String target = getIntent().getStringExtra( AppConstants.TAG_TARGET_SCREEN );
                if( target != null ) {
                    openScreen( AppScreenInfo.getByKey( target ));
                } else {
                    restoreLastSelectedScreen();
                }
            }
            // Save selection on change (store string key)
            binding.bottomNav.setOnItemSelectedListener(item -> selectScreen( navController, item ));

            navController.addOnDestinationChangedListener(
                (controller, dest, args) -> manageScreenAppearance( dest ));
        }

        checkAndRequestRequiredPermissions();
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

    // region Top toolbar management

    /**
     * Sets the visibility for the trailing image.
     * @param visibility View.VISIBLE, View.INVISIBLE, or View.GONE
     */
    public void setToolbarImageVisibility( int visibility ) {
        binding.toolbarTrailingImage.setVisibility( visibility );
    }

    /**
     * Loads a contact avatar (or initials fallback) into the toolbar trailing image.
     * Glide is called here so that fragments only need to supply the data.
     */
    public void setToolbarContactAvatar( @NonNull String displayName, @Nullable Uri photoUri ) {
        new ContactAvatarLoader( this )
            .load( binding.toolbarTrailingImage, displayName, photoUri );
    }

    // endregion

    // region Options menu

    @Override
    @SuppressLint( "RestrictedApi" )
    public boolean onCreateOptionsMenu( Menu menu ) {
        // Show icons in the overflow popup too, as current Google apps do. Fragment
        // MenuProviders inflate into this same menu, so this covers every screen. There is
        // no public API for this; MenuBuilder is the AppCompat toolbar's menu.
        if( menu instanceof MenuBuilder ) {
            ((MenuBuilder) menu).setOptionalIconsVisible( true );
        }
        // Only show activity menu if not in a full-screen fragment
        // Don't show activity menu for non-top level fragments
        if( !isCurrentScreenTopLevel() ) {
            return false;
        }
        getMenuInflater().inflate( R.menu.main_menu, menu );
        MenuCompat.setGroupDividerEnabled( menu, true );
        return true;
    }

    @Override
    public boolean onOptionsItemSelected( @NonNull MenuItem item ) {
        if( item.getItemId() == R.id.action_settings ) {
            if( navHostFragment != null ) {
                navController.navigate( R.id.nav_settings );
            }
            return true;
        }
        if( item.getItemId() == R.id.action_view_log ) {
            if( navHostFragment != null ) {
                navController.navigate( R.id.nav_log );
            }
            return true;
        }
        if( item.getItemId() == R.id.action_about ) {
            if( navHostFragment != null ) {
                navController.navigate( R.id.nav_about );
            }
            return true;
        }
        return super.onOptionsItemSelected( item );
    }

    // endregion

    // ================================================================
    // region Permissions check

    private void checkAndRequestRequiredPermissions() {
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
                .setPositiveButton( R.string.grant, ( d, w ) -> requiredPermissionLauncher.launch( missing.toArray( new String[0] )))
                .setNegativeButton( R.string.later, null )
                .setCancelable( false )
                .show();
        } else {
            checkAndRequestOptionalPermissions();
        }
    }

    private void checkAndRequestOptionalPermissions() {
        final List<String> missing = new ArrayList<>();
        for( String perm : PermissionUtils.OPTIONAL_PERMISSIONS ) {
            if( ContextCompat.checkSelfPermission( this, perm ) != PERMISSION_GRANTED ) {
                missing.add( perm );
            }
        }
        if( !missing.isEmpty() ) {
            new MaterialAlertDialogBuilder( this )
                .setTitle( R.string.contacts_permission_title )
                .setMessage( R.string.contacts_permission_message )
                .setPositiveButton( R.string.grant, ( d, w ) -> optionalPermissionLauncher.launch( missing.toArray( new String[0] )))
                .setNegativeButton( R.string.skip, ( d, w ) -> promptCallScreeningRole() )
                .setCancelable( false )
                .show();
        } else {
            promptCallScreeningRole();
        }
    }

    private void onRequiredPermissionsResult( @NonNull Map<String, Boolean> results ) {
        boolean allGranted = true;
        for( Boolean granted : results.values() ) {
            if( !Boolean.TRUE.equals( granted )) {
                allGranted = false;
                break;
            }
        }
        if( allGranted ) {
            checkAndRequestOptionalPermissions();
        } else {
            Toast.makeText( this, R.string.permissions_partially_granted, Toast.LENGTH_LONG ).show();
        }
    }

    private void onOptionalPermissionsResult( @NonNull Map<String, Boolean> results ) {
        // READ_CONTACTS is optional — the app works fine without it.
        // ContactsUtils already guards every query with hasContactsPermission().
        final boolean granted = Boolean.TRUE.equals( results.get( READ_CONTACTS ) );
        if( !granted ) {
            Toast.makeText( this, R.string.contacts_permission_denied_info, Toast.LENGTH_LONG ).show();
        }
        promptCallScreeningRole();
    }

    // endregion

    // ================================================================
    // region Role check

    private void promptCallScreeningRole() {
        final RoleManager roleManager = getSystemService( RoleManager.class );
        if( roleManager == null ) {
            promptNotificationListenerRole();
            return;
        }
        if( roleManager.isRoleHeld( RoleManager.ROLE_CALL_SCREENING )) {
            promptNotificationListenerRole();
            return;
        }

        new MaterialAlertDialogBuilder( this )
            .setTitle( R.string.call_screening_title )
            .setMessage( R.string.call_screening_message )
            .setPositiveButton( R.string.enable, ( d, w ) ->
                callScreeningRoleLauncher.launch( roleManager.createRequestRoleIntent( RoleManager.ROLE_CALL_SCREENING ))
            )
            .setNegativeButton( R.string.skip, ( d, w ) -> promptNotificationListenerRole() )
            .setCancelable( false )
            .show();
    }

    private void promptNotificationListenerRole() {
        if( PermissionUtils.isNotificationListenerEnabled( this )) return;

        new MaterialAlertDialogBuilder( this )
            .setTitle( R.string.notification_listener_title )
            .setMessage( R.string.notification_listener_message )
            .setPositiveButton( R.string.enable, ( d, w ) ->
                startActivity( new Intent( "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS" ))
            )
            .setNegativeButton( R.string.skip, null )
            .setCancelable( false )
            .show();
    }

    // endregion

    // ================================================================
    // region UI business logic

    private boolean isCurrentScreenTopLevel() {
        if( navHostFragment != null ) {
            final int destId = navController.getCurrentDestination() != null
                ? navController.getCurrentDestination().getId()
                : -1;
            return AppScreenInfo.isTopLevelId( destId );
        }
        return false;
    }

    private void manageScreenAppearance( @NonNull NavDestination destination ) {
        final AppScreenInfo info = AppScreenInfo.getByScreenId( destination.getId() );
        setToolbarImageVisibility( info.showToolbarIcon ? VISIBLE : GONE );
        setBottomNavVisibility( info.topLevel && !isSelectionMode );
        invalidateOptionsMenu();
    }

    private void openScreen( @NonNull AppScreenInfo info ) {
        settings.setString( COMMON_SELECTED_SCREEN, info.name() );
        final NavDestination dest = navController.getCurrentDestination();
        if( dest == null || dest.getId() != info.screenId ) {
            // Navigate using actions to properly handle back stack clearing
            navController.navigate( info.navActionId );
        }
    }

    private void restoreLastSelectedScreen() {
        final String key = settings.getString( COMMON_SELECTED_SCREEN );
        openScreen( AppScreenInfo.getByKey( key ));
    }

    private boolean selectScreen( @NonNull NavController navController, @NonNull MenuItem item ) {
        // Save top selected screen ID to settings.
        final AppScreenInfo info = AppScreenInfo.getByScreenId( item.getItemId() );
        settings.setString( COMMON_SELECTED_SCREEN, info.name() );

        // Navigate using actions to properly handle back stack clearing for top-level destinations
        if( info.topLevel ) {
            navController.navigate( info.navActionId );
            return true;
        }
        // For non-top-level destinations, let NavigationUI handle navigation.
        return NavigationUI.onNavDestinationSelected( item, navController );
    }

    private void setBottomNavVisibility( boolean visible ) {
        // FragmentContainerView and BottomNavigationView are stacked vertically inside a
        // LinearLayout, so toggling GONE/VISIBLE on the bottom nav automatically resizes the
        // fragment view — no bottom-margin manipulation needed.
        final boolean isVisible = binding.bottomNav.getVisibility() == VISIBLE;
        if( visible != isVisible ) {
            binding.bottomNav.setVisibility( visible ? VISIBLE : GONE );
        }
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
