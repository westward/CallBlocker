package ua.cv.westward.blocker.ui.settings;

import android.Manifest;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.SwitchPreferenceCompat;

import com.google.android.material.snackbar.Snackbar;

import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.persistence.settings.Metadata;
import ua.cv.westward.blocker.utils.ContactsUtils;

public class SettingsFragment extends PreferenceFragmentCompat {

    /** Key of the preference that triggered the READ_CONTACTS permission request. */
    private String pendingContactsPermKey = null;

    /** Launcher for READ_CONTACTS permission (shared by BLOCK_UNKNOWN_CALLERS and BLOCK_UNKNOWN_SENDERS). */
    private final ActivityResultLauncher<String> contactsPermissionLauncher =
        registerForActivityResult( new ActivityResultContracts.RequestPermission(), granted -> {
            if( granted && pendingContactsPermKey != null ) {
                SwitchPreferenceCompat pref = findPreference( pendingContactsPermKey );
                if( pref != null ) pref.setChecked( true );
            } else {
                showContactsPermissionDeniedSnackbar();
            }
            pendingContactsPermKey = null;
        });

    @Override
    public void onCreatePreferences( @Nullable Bundle savedInstanceState, String rootKey ) {
        getPreferenceManager().setSharedPreferencesName( AppConstants.SHARED_PREFS_NAME );
        setPreferencesFromResource( R.xml.preferences, rootKey );

        // Update all ListPreference summaries
        setListSummaries( getPreferenceScreen() );
        setEditTextSummaries( getPreferenceScreen() );
        setCountryCodeDialogHint();
        setupContactsPermissionSwitch( Metadata.BLOCK_UNKNOWN_CALLERS.key );
        setupContactsPermissionSwitch( Metadata.BLOCK_UNKNOWN_SENDERS.key );
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );
        view.setBackgroundColor( ContextCompat.getColor( requireContext(), R.color.settings_background ));
    }

    /**
     * Attaches an onPreferenceChangeListener to the given switch preference that checks for
     * READ_CONTACTS permission when the switch is turned on.  If the permission is not yet
     * granted, the change is vetoed and the permission request is launched instead; the switch
     * will be turned on automatically once the user grants the permission.
     */
    private void setupContactsPermissionSwitch( String key ) {
        SwitchPreferenceCompat pref = findPreference( key );
        if( pref == null ) return;
        pref.setOnPreferenceChangeListener( ( preference, newValue ) -> {
            boolean checked = Boolean.TRUE.equals( newValue );
            if( checked && !ContactsUtils.hasContactsPermission( requireContext() )) {
                pendingContactsPermKey = key;
                contactsPermissionLauncher.launch( Manifest.permission.READ_CONTACTS );
                return false; // Don't persist yet — wait for permission result
            }
            return true;
        });
    }

    private void setCountryCodeDialogHint() {
        EditTextPreference preference = findPreference("COUNTRY_CODE");
        if( preference != null ) {
            preference.setDialogLayoutResource( R.layout.dalog_country_code  );
        }
    }

    private void setEditTextSummaries( Preference preference ) {
        if( preference instanceof EditTextPreference ) {
            EditTextPreference editTextPref = (EditTextPreference) preference;
            editTextPref.setSummary( editTextPref.getText() );
            editTextPref.setOnPreferenceChangeListener( ( pref, newValue ) -> {
                editTextPref.setSummary( (String) newValue );
                return true;
            });
        } else if( preference instanceof PreferenceGroup ) {
            PreferenceGroup group = (PreferenceGroup) preference;
            for( int i = 0; i < group.getPreferenceCount(); i++ ) {
                setEditTextSummaries( group.getPreference( i ) );
            }
        }
    }

    private void setListSummaries( Preference preference ) {
        if( preference instanceof ListPreference ) {
            final ListPreference listPref = (ListPreference) preference;
            updateListPrefSummary( listPref );
            listPref.setOnPreferenceChangeListener( ( pref, newValue ) -> {
                int idx = listPref.findIndexOfValue( (String) newValue );
                if( idx >= 0 ) {
                    listPref.setSummary( listPref.getEntries()[idx] );
                }
                return true;
            });
        } else if( preference instanceof PreferenceGroup ) {
            final PreferenceGroup group = (PreferenceGroup) preference;
            for( int i = 0; i < group.getPreferenceCount(); i++ ) {
                setListSummaries( group.getPreference( i ) );
            }
        }
    }

    private void showContactsPermissionDeniedSnackbar() {
        final View view = getView();
        if( view != null ) {
            Snackbar.make( view, R.string.stats_contacts_permission_denied, Snackbar.LENGTH_LONG ).show();
        }
    }

    private void updateListPrefSummary( @NonNull ListPreference listPref ) {
        final int idx = listPref.findIndexOfValue( listPref.getValue() );
        if( idx >= 0 ) {
            listPref.setSummary( listPref.getEntries()[idx] );
        } else {
            listPref.setSummary( "" );
        }
    }
}
