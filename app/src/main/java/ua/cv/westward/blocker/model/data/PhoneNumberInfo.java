package ua.cv.westward.blocker.model.data;

import androidx.annotation.NonNull;

/**
 * Created by Vladimir Kuts on 26.04.2026.
 */
public class PhoneNumberInfo {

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
        this.description = description;
        this.isValid     = isValid;
    }

    @NonNull
    public static PhoneNumberInfo unknown() {
        return new PhoneNumberInfo( "", "", "", "UNKNOWN", "", false );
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
