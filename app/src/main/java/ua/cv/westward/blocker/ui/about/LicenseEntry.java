package ua.cv.westward.blocker.ui.about;

import androidx.annotation.NonNull;

/**
 * Represents a single open-source library entry for the Licenses screen.
 */
public class LicenseEntry {

    @NonNull public final String libraryName;
    @NonNull public final String version;
    @NonNull public final String copyright;
    @NonNull public final String licenseType;
    @NonNull public final String licenseUrl;
    @NonNull public final String licenseText;

    /** Whether the license body is currently expanded in the RecyclerView. */
    public boolean expanded = false;

    public LicenseEntry(
            @NonNull String libraryName,
            @NonNull String version,
            @NonNull String copyright,
            @NonNull String licenseType,
            @NonNull String licenseUrl,
            @NonNull String licenseText ) {
        this.libraryName = libraryName;
        this.version     = version;
        this.copyright   = copyright;
        this.licenseType = licenseType;
        this.licenseUrl  = licenseUrl;
        this.licenseText = licenseText;
    }
}

