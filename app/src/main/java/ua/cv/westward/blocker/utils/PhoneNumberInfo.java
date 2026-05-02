package ua.cv.westward.blocker.utils;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.Strings;

/**
 * Created by Vladimir Kuts on 26.04.2026.
 */
public class PhoneNumberInfo {

    @NonNull
    public static PhoneNumberInfo of( @NonNull String type, @NonNull String desc ) {
        return new PhoneNumberInfo( "", "", "", type, desc, true );
    }

    @NonNull
    public static PhoneNumberInfo UNKNOWN() {
        return new PhoneNumberInfo( "", "", "", "UNKNOWN", "", false );
    }

    /* PhoneNumberInfo */

    public final String countryCode;         // "US"
    public final String countryName;         // "United States"
    public final String carrier;             // "Verizon" (original assignment)
    public final String numberType;          // "MOBILE", "FIXED_LINE", "VOIP", etc.
    public final String description;         // "United States" (geocoding description)
    public final boolean isValid;

    public PhoneNumberInfo( String countryCode, String countryName, String carrier,
                            String numberType, String description, boolean isValid ) {
        this.countryCode = countryCode;
        this.countryName = countryName;
        this.carrier     = carrier;
        this.numberType  = numberType;
        // Avoid duplicating country name in description if they are the same (e.g., "United States" for both)
        this.description = Strings.CS.equals( countryName, description ) ? "" : description;
        this.isValid     = isValid;
    }

    @NonNull
    @Override
    public String toString() {
        return "PhoneNumberInfo{" +
            "countryCode='" + countryCode + '\'' +
            ", countryName='" + countryName + '\'' +
            ", carrier='" + carrier + '\'' +
            ", numberType='" + numberType + '\'' +
            ", description='" + description + '\'' +
            ", isValid=" + isValid +
            '}';
    }
}
