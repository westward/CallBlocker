package ua.cv.westward.blocker.ui.about;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.MultiTransformation;
import com.bumptech.glide.load.resource.bitmap.FitCenter;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.FragmentDedicationBinding;

/**
 * Dedication screen — a heartfelt tribute to the developer's three rabbits:
 * Rika, Ginger, and Fluff.
 * <p>
 * Real photos are loaded from drawable resources.
 * To update them run {@code docs/photos/process_photos.py} after placing
 * the source images in {@code docs/photos/}.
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

        final RequestOptions opts = new RequestOptions()
            .transform( new MultiTransformation<>(
                new FitCenter(),
                new RoundedCorners( 28 )
            ))
            .placeholder( R.drawable.ic_rabbit_placeholder )
            .error( R.drawable.ic_rabbit_placeholder );

        Glide.with( this ).load( R.drawable.photo_rabbit_rika   ).apply( opts ).into( binding.photoRika   );
        Glide.with( this ).load( R.drawable.photo_rabbit_ginger ).apply( opts ).into( binding.photoGinger );
        Glide.with( this ).load( R.drawable.photo_rabbit_fluff  ).apply( opts ).into( binding.photoFluff  );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
