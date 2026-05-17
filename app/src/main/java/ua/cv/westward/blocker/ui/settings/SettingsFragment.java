package ua.cv.westward.blocker.ui.settings;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;

import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;

public class SettingsFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences( @Nullable Bundle savedInstanceState, String rootKey ) {
        getPreferenceManager().setSharedPreferencesName( AppConstants.SHARED_PREFS_NAME );
        setPreferencesFromResource( R.xml.preferences, rootKey );

        // Update all ListPreference summaries
        setListSummaries( getPreferenceScreen() );
        setEditTextSummaries( getPreferenceScreen() );
        setCountryCodeDialogHint();
    }

    // Launcher for READ_CONTACTS permission (needed for "block unknown callers" switch)
//    private final ActivityResultLauncher<String> contactsPermissionLauncher =
//        registerForActivityResult( new ActivityResultContracts.RequestPermission(), granted -> {
//            if( granted ) {
//                viewModel.post( R.id.action_toggle_block_unknown, true );
//            } else {
//                // Keep switch OFF and inform user
//                binding.switchBlockUnknown.setChecked( false );
//                showSnackbar( R.string.stats_contacts_permission_denied, R.color.snackbar_error );
//            }
//        });

//     binding.switchBlockUnknown.setOnCheckedChangeListener( (btn, checked) -> {
//        if( checked ) {
//            if( ContactsUtils.hasContactsPermission( requireContext() )) {
//                viewModel.post( R.id.action_toggle_block_unknown, true );
//            } else {
//                // Don't persist yet — wait for permission result
//                binding.switchBlockUnknown.setChecked( false );
//                contactsPermissionLauncher.launch( Manifest.permission.READ_CONTACTS );
//            }
//        } else {
//            viewModel.post( R.id.action_toggle_block_unknown, false );
//        }
//    });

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

    private void updateListPrefSummary( @NonNull ListPreference listPref ) {
        final int idx = listPref.findIndexOfValue( listPref.getValue() );
        if( idx >= 0 ) {
            listPref.setSummary( listPref.getEntries()[idx] );
        } else {
            listPref.setSummary( "" );
        }
    }
}
