package ua.cv.westward.smscallblocker.ui.settings;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.preference.PreferenceFragmentCompat;

import ua.cv.westward.smscallblocker.R;

public class SettingsFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences( @Nullable Bundle savedInstanceState, String rootKey ) {
        setPreferencesFromResource( R.xml.preferences, rootKey );
    }
}
