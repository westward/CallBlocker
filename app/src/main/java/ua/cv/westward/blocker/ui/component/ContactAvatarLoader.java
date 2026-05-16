package ua.cv.westward.blocker.ui.component;

import android.content.Context;
import android.net.Uri;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;

import ua.cv.westward.blocker.R;

/**
 * Single entry-point for loading a contact's avatar into an {@link ImageView}.
 * <p>
 * When the app has READ_CONTACTS permission and the contact has a photo, the thumbnail
 * is loaded asynchronously via Glide (with automatic caching and RecyclerView-safe request
 * lifecycle management). Otherwise, a {@link ContactInitialsDrawable} is used instead.
 * <p>
 * Both list-item avatars ({@code ShapeableImageView} with {@code ShapeAppearance.Circle})
 * and the toolbar trailing image use this helper. The view's own shape-appearance handles
 * circular clipping, so no {@code circleCrop()} transform is needed.
 * <p>
 * Any {@code ImageTintList} that was set on the view (e.g. for the initials placeholder)
 * is cleared before a real photo is loaded so the photo is not color-filtered.
 */
public final class ContactAvatarLoader {

    final int textColor;  // Initials text color for the fallback drawable.
    final int bgColor;    // Circle background color for the fallback drawable.

    public ContactAvatarLoader( @NonNull Context context ) {
        this.textColor = ContextCompat.getColor( context, R.color.contact_initials );
        this.bgColor = ContextCompat.getColor( context, R.color.contact_background );
    }

    /**
     * Loads the contact photo for {@code sender} into {@code imageView}.
     * <p>
     * If READ_CONTACTS permission is missing or the contact has no photo, a
     * {@link ContactInitialsDrawable} is set directly without any async work.
     *
     * @param imageView Target view; must have a live context.
     * @param displayName Contact's display name (used to extract initials for the fallback drawable).
     * @param  photoUri Contact's photo URI, if available. If null, the fallback drawable will be used.
     */
    public void load( @NonNull ImageView imageView, @NonNull String displayName, @Nullable Uri photoUri ) {
        // Look up the contact info for the sender. This is a synchronous call, but it should be fast
        // since it uses the indexed PhoneLookup URI. If it fails for any reason, we'll just show initials.
        final String initials = ContactInitialsDrawable.extractInitials( displayName );
        // Create the fallback drawable immediately in case we need it, and also to use as the Glide
        final ContactInitialsDrawable fallback = new ContactInitialsDrawable( textColor, bgColor, initials );

        // Clear any tint that was applied for the initials placeholder so a real photo
        // is not color-filtered by the theme tint.
        imageView.setImageTintList( null );

        if( photoUri != null ) {
            Glide.with( imageView )
                .load( photoUri )
                .centerCrop()
                .placeholder( fallback )
                .error( fallback )
                .into( imageView );
        } else {
            // Cancel any stale Glide request for this recycled view, then show initials.
            Glide.with( imageView ).clear( imageView );
            imageView.setImageDrawable( fallback );
        }
    }
}

