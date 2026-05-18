package ua.cv.westward.blocker.ui.about;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import ua.cv.westward.blocker.databinding.FragmentDataSafetyBinding;

/**
 * Data Safety screen — declares how the app handles user data.
 * <p>
 * Key statements:
 * <ul>
 *   <li>The app never shares data with third parties.</li>
 *   <li>The app does not store data online.</li>
 *   <li>SMS and call records are stored only on the user's device.</li>
 *   <li>The user can clear all data at any time.</li>
 *   <li>The app log is written solely for end-user support and never leaves
 *       the device automatically.</li>
 * </ul>
 */
public class DataSafetyFragment extends Fragment {

    private FragmentDataSafetyBinding binding;

    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = FragmentDataSafetyBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

