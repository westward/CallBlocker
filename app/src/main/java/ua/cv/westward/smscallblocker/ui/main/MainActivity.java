package ua.cv.westward.smscallblocker.ui.main;

import android.app.role.RoleManager;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.ActivityMainBinding;
import ua.cv.westward.smscallblocker.utils.PermissionUtils;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_CALL_SCREENING = 1001;

    private ActivityMainBinding binding;
    private NavController navController;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    this::onPermissionsResult);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHost != null) {
            navController = navHost.getNavController();
            NavigationUI.setupWithNavController(binding.bottomNav, navController);
        }

        checkAndRequestPermissions();
    }

    // ------------------------------------------------------------------ permissions

    private void checkAndRequestPermissions() {
        List<String> missing = new ArrayList<>();
        for (String perm : PermissionUtils.REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, perm)
                    != PackageManager.PERMISSION_GRANTED) {
                missing.add(perm);
            }
        }
        if (!missing.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.permissions_required_title)
                    .setMessage(R.string.permissions_required_message)
                    .setCancelable(false)
                    .setPositiveButton(R.string.grant,
                            (d, w) -> permissionLauncher.launch(missing.toArray(new String[0])))
                    .setNegativeButton(R.string.later, null)
                    .show();
        } else {
            promptCallScreeningRole();
        }
    }

    private void onPermissionsResult(Map<String, Boolean> results) {
        boolean allGranted = true;
        for (Boolean granted : results.values()) {
            if (!Boolean.TRUE.equals(granted)) { allGranted = false; break; }
        }
        if (allGranted) {
            promptCallScreeningRole();
        } else {
            Toast.makeText(this, R.string.permissions_partially_granted, Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------------ call screening role

    private void promptCallScreeningRole() {
        RoleManager roleManager = getSystemService(RoleManager.class);
        if (roleManager == null) return;
        if (roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.call_screening_title)
                .setMessage(R.string.call_screening_message)
                .setPositiveButton(R.string.enable, (d, w) ->
                        startActivityForResult(
                                roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),
                                REQUEST_CALL_SCREENING))
                .setNegativeButton(R.string.skip, null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CALL_SCREENING && resultCode == RESULT_OK) {
            Toast.makeText(this, R.string.call_screening_enabled, Toast.LENGTH_SHORT).show();
        }
    }
}
