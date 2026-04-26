package ua.cv.westward.blocker.utils;

import android.telephony.PhoneNumberUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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

    @NonNull
    public static PhoneNumberInfo lookupPhoneNumberInfo( @Nullable String rawNumber, @NonNull String defaultRegion ) {
        final PhoneNumberUtil phoneUtil = PhoneNumberUtil.getInstance();
        final PhoneNumberToCarrierMapper carrierMapper = PhoneNumberToCarrierMapper.getInstance();
        final PhoneNumberOfflineGeocoder geocoder = PhoneNumberOfflineGeocoder.getInstance();

        if( StringUtils.isBlank( rawNumber ) || !PhoneNumberUtils.isGlobalPhoneNumber( rawNumber )) {
            return PhoneNumberInfo.unknown();
        }

        try {
            final Phonenumber.PhoneNumber number = phoneUtil.parse( rawNumber, defaultRegion );
            boolean isValid = phoneUtil.isValidNumber( number );
            final String regionCode = phoneUtil.getRegionCodeForNumber( number );
            final String carrier = carrierMapper.getNameForNumber( number, Locale.ENGLISH );
            final String type = phoneUtil.getNumberType( number ).name();       // MOBILE, FIXED_LINE, VOIP…
            final String description = geocoder.getDescriptionForNumber( number, Locale.ENGLISH );

            return new PhoneNumberInfo(
                StringUtils.defaultString( regionCode ),
                getCountryName( regionCode ),
                carrier,
                type,
                description,
                isValid
            );
        } catch( NumberParseException e ) {
            return PhoneNumberInfo.unknown();
        }
    }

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
}
