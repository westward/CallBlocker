package ua.cv.westward.blocker.ui.about;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;

import ua.cv.westward.blocker.BuildConfig;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.FragmentAboutBinding;

/**
 * About screen — shows app identity, author info, description, copyright,
 * and navigation links to the Licenses and Dedication screens.
 */
public class AboutFragment extends Fragment {

    private FragmentAboutBinding binding;

    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = FragmentAboutBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        binding.textVersion.setText( getString( R.string.about_version, BuildConfig.VERSION_NAME ) );

        // Load author avatar — uses real photo if available, falls back to person icon
        Glide.with( this )
            .load( R.drawable.photo_author )
            .transform( new CircleCrop() )
            .placeholder( R.drawable.ic_person )
            .error( R.drawable.ic_person )
            .into( binding.avatarAuthor );

        binding.btnLicenses.setOnClickListener( v ->
            Navigation.findNavController( v ).navigate( R.id.action_about_to_licenses ) );

        binding.btnDedication.setOnClickListener( v ->
            Navigation.findNavController( v ).navigate( R.id.action_about_to_dedication ) );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

