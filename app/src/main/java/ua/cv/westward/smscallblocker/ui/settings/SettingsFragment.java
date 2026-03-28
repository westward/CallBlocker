package ua.cv.westward.smscallblocker.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceFragmentCompat;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.SettingsFragmentBinding;

public class SettingsFragment extends Fragment {

    public static class PreferencesFragment extends PreferenceFragmentCompat {
        @Override
        public void onCreatePreferences( @Nullable Bundle savedInstanceState, String rootKey ) {
            setPreferencesFromResource( R.xml.preferences, rootKey );
        }
    }

    @NonNull
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        final SettingsFragmentBinding binding = SettingsFragmentBinding.inflate( inflater, container, false );

        final AppCompatActivity activity = (AppCompatActivity) requireActivity();
        activity.setSupportActionBar( binding.toolbar );

        // Set up navigation (back/close) button
        if( activity.getSupportActionBar() != null ) {
            activity.getSupportActionBar().setDisplayHomeAsUpEnabled( true );
            activity.getSupportActionBar().setHomeAsUpIndicator( R.drawable.ic_close_24 );
        }
        binding.toolbar.setNavigationOnClickListener(v -> requireActivity().onBackPressed());

        getChildFragmentManager()
            .beginTransaction()
            .replace( R.id.preferences_container, new PreferencesFragment() )
            .commit();

        return binding.getRoot();
    }
}

