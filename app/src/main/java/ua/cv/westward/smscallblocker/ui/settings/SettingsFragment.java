package ua.cv.westward.smscallblocker.ui.settings;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;

import ua.cv.westward.smscallblocker.AppConstants;
import ua.cv.westward.smscallblocker.R;

public class SettingsFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences( @Nullable Bundle savedInstanceState, String rootKey ) {
        getPreferenceManager().setSharedPreferencesName( AppConstants.SHARED_PREFS_NAME );
        setPreferencesFromResource( R.xml.preferences, rootKey );
        // Update all ListPreference summaries
        updateAllListPreferenceSummaries( getPreferenceScreen() );
    }

    private void updateAllListPreferenceSummaries( Preference preference ) {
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
                updateAllListPreferenceSummaries( group.getPreference( i ) );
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
