package ua.cv.westward.blocker.ui.component;

import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;

import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.ContactsUtils;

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

    private ContactAvatarLoader() {}

    /**
     * Loads the contact photo for {@code sender} into {@code imageView}.
     * <p>
     * If READ_CONTACTS permission is missing or the contact has no photo, a
     * {@link ContactInitialsDrawable} is set directly without any async work.
     *
     * @param imageView Target view; must have a live context.
     * @param sender    Phone number / address to look up.
     * @param textColor Initials text color for the fallback drawable.
     * @param bgColor   Circle background color for the fallback drawable.
     */
    public static void load( @NonNull ImageView imageView, @Nullable String sender, int textColor, int bgColor ) {
        // Look up the contact info for the sender. This is a synchronous call, but it should be fast
        // since it uses the indexed PhoneLookup URI. If it fails for any reason, we'll just show initials.
        final ContactInfo info = ContactsUtils.getContactInfo( imageView.getContext(), sender );
        final String name = (info != null && info.displayName != null) ? info.displayName : sender;
        final String initials = ContactInitialsDrawable.extractInitials( name );
        // Create the fallback drawable immediately in case we need it, and also to use as the Glide
        final ContactInitialsDrawable fallback = new ContactInitialsDrawable( textColor, bgColor, initials );

        // Clear any tint that was applied for the initials placeholder so a real photo
        // is not color-filtered by the theme tint.
        imageView.setImageTintList( null );

        if( info != null && info.photoUri != null ) {
            Glide.with( imageView )
                .load( info.photoUri )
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

