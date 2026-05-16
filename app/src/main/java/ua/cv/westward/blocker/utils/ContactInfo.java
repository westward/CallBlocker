package ua.cv.westward.blocker.utils;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Data class representing contact information retrieved from the system contacts.
 * <p>
 * Created by Vladimir Kuts on 16.05.2026.
 */
public final class ContactInfo {

    @Nullable
    public final String displayName;

    @Nullable
    public final Uri photoUri;

    public ContactInfo( @Nullable String displayName, @Nullable Uri photoUri ) {
        this.displayName = displayName;
        this.photoUri = photoUri;
    }

    @NonNull
    @Override
    public String toString() {
        return "ContactInfo{" +
                "displayName='" + displayName + '\'' +
                ", photoUri=" + photoUri +
                '}';
    }

    @Override
    public boolean equals( Object o ) {
        if( this == o ) return true;
        if( o == null || getClass() != o.getClass() ) return false;

        ContactInfo that = (ContactInfo) o;
        if( !Objects.equals( displayName, that.displayName )) return false;
        return Objects.equals( photoUri, that.photoUri );
    }

    @Override
    public int hashCode() {
        int result = displayName != null ? displayName.hashCode() : 0;
        result = 31 * result + (photoUri != null ? photoUri.hashCode() : 0);
        return result;
    }
}

