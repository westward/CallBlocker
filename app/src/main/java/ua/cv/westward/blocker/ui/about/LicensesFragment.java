package ua.cv.westward.blocker.ui.about;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.ArrayList;
import java.util.List;

import ua.cv.westward.blocker.databinding.FragmentLicensesBinding;

/**
 * Open-Source Licenses screen.
 * Shows all third-party libraries used by the app with their license information.
 * Each entry is initially collapsed; tapping expands the full license text.
 */
public class LicensesFragment extends Fragment {

    // ----------------------------------------------------------------
    // Short Apache 2.0 notice (full grant text available via URL)
    // ----------------------------------------------------------------
    private static final String APACHE_2_0 =
        "Licensed under the Apache License, Version 2.0 (the \"License\");\n" +
        "you may not use this file except in compliance with the License.\n" +
        "You may obtain a copy of the License at:\n\n" +
        "    https://www.apache.org/licenses/LICENSE-2.0\n\n" +
        "Unless required by applicable law or agreed to in writing, software\n" +
        "distributed under the License is distributed on an \"AS IS\" BASIS,\n" +
        "WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.\n" +
        "See the License for the specific language governing permissions and\n" +
        "limitations under the License.";

    private static final String APACHE_2_0_URL = "https://www.apache.org/licenses/LICENSE-2.0";

    // ----------------------------------------------------------------

    private FragmentLicensesBinding binding;

    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = FragmentLicensesBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        final LicenseAdapter adapter = new LicenseAdapter( buildLicenseList() );
        binding.recyclerLicenses.setLayoutManager( new LinearLayoutManager( requireContext() ) );
        binding.recyclerLicenses.setAdapter( adapter );
        binding.recyclerLicenses.setHasFixedSize( false );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // ----------------------------------------------------------------
    // License data
    // ----------------------------------------------------------------

    private List<LicenseEntry> buildLicenseList() {
        final List<LicenseEntry> list = new ArrayList<>();

        // ── AndroidX ──────────────────────────────────────────────
        list.add( apache( "AndroidX AppCompat",
            "1.7.1",
            "Copyright © The Android Open Source Project" ) );

        list.add( apache( "AndroidX Activity",
            "1.13.0",
            "Copyright © The Android Open Source Project" ) );

        list.add( apache( "AndroidX Fragment",
            "1.8.9",
            "Copyright © The Android Open Source Project" ) );

        list.add( apache( "AndroidX ConstraintLayout",
            "2.2.1",
            "Copyright © The Android Open Source Project" ) );

        list.add( apache( "AndroidX RecyclerView",
            "1.4.0",
            "Copyright © The Android Open Source Project" ) );

        list.add( apache( "AndroidX Preference",
            "1.2.1",
            "Copyright © The Android Open Source Project" ) );

        list.add( apache( "AndroidX Lifecycle (ViewModel, LiveData, Runtime)",
            "2.10.0",
            "Copyright © The Android Open Source Project" ) );

        list.add( apache( "AndroidX Navigation (Fragment, UI)",
            "2.9.8",
            "Copyright © The Android Open Source Project" ) );

        list.add( apache( "AndroidX Room (Runtime, RxJava2)",
            "2.8.4",
            "Copyright © The Android Open Source Project" ) );

        // ── Material Components ────────────────────────────────────
        list.add( apache( "Material Components for Android",
            "1.14.0",
            "Copyright © The Android Open Source Project" ) );

        // ── Hilt / Dagger ─────────────────────────────────────────
        list.add( apache( "Hilt (Dagger Android)",
            "2.59.2",
            "Copyright © Google LLC" ) );

        // ── RxJava ────────────────────────────────────────────────
        list.add( apache( "RxJava 2",
            "2.2.21",
            "Copyright © 2016–present RxJava Contributors" ) );

        list.add( apache( "RxAndroid",
            "2.1.1",
            "Copyright © 2015 The RxAndroid authors" ) );

        list.add( apache( "RxJava2 Extensions (akarnokd)",
            "0.20.10",
            "Copyright © 2016–2021 David Karnok" ) );

        list.add( apache( "RxRelay 2 (JakeWharton)",
            "2.1.1",
            "Copyright © 2013 Netflix, Inc.; modifications by Jake Wharton" ) );

        // ── Timber ────────────────────────────────────────────────
        list.add( apache( "Timber",
            "4.7.1",
            "Copyright © 2013 Jake Wharton" ) );

        // ── Apache Commons ────────────────────────────────────────
        list.add( apache( "Apache Commons Lang 3",
            "3.20.0",
            "Copyright © 2001–2024 The Apache Software Foundation" ) );

        // ── libphonenumber ────────────────────────────────────────
        list.add( apache( "libphonenumber",
            "9.0.30",
            "Copyright © 2007 Google Inc." ) );

        list.add( apache( "libphonenumber · carrier",
            "2.30",
            "Copyright © 2007 Google Inc." ) );

        list.add( apache( "libphonenumber · geocoder",
            "3.30",
            "Copyright © 2007 Google Inc." ) );

        // ── Glide ─────────────────────────────────────────────────
        list.add( apache( "Glide",
            "4.16.0",
            "Copyright © 2014 Google, Inc. All rights reserved.\n" +
            "Portions Copyright (c) Square, Inc. under BSD 2-Clause License." ) );

        return list;
    }

    /** Convenience factory for an Apache 2.0 entry. */
    @NonNull
    private LicenseEntry apache( String name, String version, String copyright ) {
        return new LicenseEntry(
            name, version, copyright,
            "Apache License 2.0",
            APACHE_2_0_URL,
            copyright + "\n\n" + APACHE_2_0 );
    }
}

