package ua.cv.westward.blocker.ui.about;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import ua.cv.westward.blocker.databinding.FragmentDedicationBinding;

/**
 * Dedication screen — a heartfelt tribute to the developer's three rabbits:
 * Rika, Ginger, and Fluff.
 * <p>
 * Photo placeholders will be replaced with real photos once images are added
 * to the project's drawable resources (photo_rabbit_rika, photo_rabbit_ginger,
 * photo_rabbit_fluff).
 */
public class DedicationFragment extends Fragment {

    private FragmentDedicationBinding binding;

    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = FragmentDedicationBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );
        // Photos can be loaded here using Glide once the images are available:
        //
        //   Glide.with(this).load(R.drawable.photo_rabbit_rika).into(binding.photoRika);
        //   Glide.with(this).load(R.drawable.photo_rabbit_ginger).into(binding.photoGinger);
        //   Glide.with(this).load(R.drawable.photo_rabbit_fluff).into(binding.photoFluff);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

