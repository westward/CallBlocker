package ua.cv.westward.smscallblocker.ui.main;

import static android.content.pm.PackageManager.PERMISSION_GRANTED;

import android.app.role.RoleManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.ActivityMainBinding;
import ua.cv.westward.smscallblocker.utils.PermissionUtils;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    /**
     * List of fragment IDs that should be considered full screen.
     */
    private static final int[] FULL_SCREEN_DESTINATIONS = { R.id.settingsFragment };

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


    @Override
    protected void onCreate( Bundle savedInstanceState ) {
        super.onCreate( savedInstanceState );
        final ActivityMainBinding binding = ActivityMainBinding.inflate( getLayoutInflater() );
        setContentView( binding.getRoot() );
        setSupportActionBar( binding.toolbar );

        final NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager().findFragmentById( R.id.nav_host_fragment );
        if( navHost != null ) {
            final NavController navController = navHost.getNavController();
            NavigationUI.setupWithNavController( binding.bottomNav, navController );

            navController.addOnDestinationChangedListener( (controller, destination, arguments) -> {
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
                binding.bottomNav.setVisibility( isFullScreen ? View.GONE : View.VISIBLE );
                // Invalidate options menu to allow fragment to provide its own
                invalidateOptionsMenu();
            });
        }
        checkAndRequestPermissions();
    }

    @Override
    public boolean onCreateOptionsMenu( Menu menu ) {
        // Only show activity menu if not in a full-screen fragment
        final NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager().findFragmentById( R.id.nav_host_fragment );
        if( navHost != null ) {
            final NavController navController = navHost.getNavController();
            final int destId = navController.getCurrentDestination() != null
                ? navController.getCurrentDestination().getId()
                : -1;
            if( isFullScreenDestination( destId )) {
                return false; // Don't show activity menu
            }
        }
        getMenuInflater().inflate( R.menu.main_menu, menu );
        return true;
    }

    @Override
    public boolean onOptionsItemSelected( @NonNull MenuItem item ) {
        if( item.getItemId() == R.id.action_settings ) {
            final NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager().findFragmentById( R.id.nav_host_fragment );
            if (navHost != null) {
                final NavController navController = navHost.getNavController();
                navController.navigate(R.id.settingsFragment);
            }
            return true;
        }
        return super.onOptionsItemSelected( item );
    }

    // ------------------------------------------------------------------ permissions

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

    // ------------------------------------------------------------------ call screening role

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
            .show();
    }
    
    /* Internal */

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
}
