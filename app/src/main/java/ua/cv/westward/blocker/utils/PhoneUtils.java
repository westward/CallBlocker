package ua.cv.westward.blocker.utils;

import static android.telephony.TelephonyManager.SIM_STATE_READY;

import android.content.Context;
import android.telephony.PhoneNumberUtils;
import android.telephony.TelephonyManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberToCarrierMapper;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import com.google.i18n.phonenumbers.geocoding.PhoneNumberOfflineGeocoder;

import org.apache.commons.lang3.StringUtils;

import java.util.Locale;

import ua.cv.westward.blocker.model.data.PhoneNumberInfo;

public class PhoneUtils {

    private static final String TAG = "PhoneUtils";

    private static String getCountryName( String regionCode ) {
        try {
            return new Locale.Builder()
                .setLanguage( "" )
                .setRegion( regionCode )
                .build()
                .getDisplayCountry( Locale.ENGLISH );
        } catch( Exception e ) {
            Utils.logError( TAG, "Failed to get country name for region code: " + regionCode, e );
            return StringUtils.EMPTY;
        }
    }

    @NonNull
    public static String getSimCountryCode( @NonNull Context context ) {
        TelephonyManager manager = ContextCompat.getSystemService( context, TelephonyManager.class );
        if( manager != null && manager.getSimState() == SIM_STATE_READY ) {
            String simCountryCode = manager.getSimCountryIso();
            if( StringUtils.isNotBlank( simCountryCode )) {
                return simCountryCode.toUpperCase( Locale.ROOT );
            }
        }
        return "US"; // Default fallback
    }

    @NonNull
    public static PhoneNumberInfo lookupNumberInfo( @Nullable String rawNumber, @NonNull String defaultRegion ) {
        final PhoneNumberUtil phoneUtil = PhoneNumberUtil.getInstance();
        final PhoneNumberToCarrierMapper carrierMapper = PhoneNumberToCarrierMapper.getInstance();
        final PhoneNumberOfflineGeocoder geocoder = PhoneNumberOfflineGeocoder.getInstance();

        if (StringUtils.isBlank(rawNumber) || !PhoneNumberUtils.isGlobalPhoneNumber(rawNumber)) {
            return PhoneNumberInfo.unknown();
        }

        Phonenumber.PhoneNumber number = null;
        String regionCode = null;
        boolean isValid = false;

        // First, try parsing with the default region
        try {
            number = phoneUtil.parse(rawNumber, defaultRegion);
            isValid = phoneUtil.isValidNumber(number);
            regionCode = phoneUtil.getRegionCodeForNumber(number);
        } catch (NumberParseException e) {
            // Parsing failed, will try other regions
        }

        // If not valid, try all supported regions
        if (!isValid) {
            for (String region : phoneUtil.getSupportedRegions()) {
                try {
                    Phonenumber.PhoneNumber candidate = phoneUtil.parse(rawNumber, region);
                    if (phoneUtil.isValidNumber(candidate)) {
                        number = candidate;
                        isValid = true;
                        regionCode = phoneUtil.getRegionCodeForNumber(candidate);
                        break;
                    }
                } catch (NumberParseException ignored) {
                }
            }
        }

        if (number == null || !isValid) {
            return PhoneNumberInfo.unknown();
        }

        final String carrier = carrierMapper.getNameForNumber(number, Locale.ENGLISH);
        final String type = phoneUtil.getNumberType(number).name();
        final String description = geocoder.getDescriptionForNumber(number, Locale.ENGLISH);

        return new PhoneNumberInfo(
                StringUtils.defaultString(regionCode),
                getCountryName(regionCode),
                carrier,
                type,
                description,
                isValid
        );
    }

    @NonNull
    public static String normalizeNumber( @Nullable String rawNumber ) {
        if( rawNumber == null ) {
            return "";
        } else if( PhoneNumberUtils.isGlobalPhoneNumber( rawNumber )) {
            // Removes all characters from the string except digits and plus signs.
            return rawNumber.replaceAll( "[^+0-9]", "" );
        } else {
            // If the sender is not a global phone number, return it as-is.
            return rawNumber.trim();
        }
    }
}
