package ua.cv.westward.blocker.ui.component;

import android.net.Uri;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;

import ua.cv.westward.blocker.utils.ContactsUtils;

/**
 * Single entry-point for loading a contact's avatar into an {@link ImageView}.
 *
 * <p>When the app has READ_CONTACTS permission and the contact has a photo, the thumbnail
 * is loaded asynchronously via Glide (with automatic caching and RecyclerView-safe request
 * lifecycle management). Otherwise a {@link ContactInitialsDrawable} is used instead.</p>
 *
 * <p>Both list-item avatars ({@code ShapeableImageView} with {@code ShapeAppearance.Circle})
 * and the toolbar trailing image use this helper. The view's own shape-appearance handles
 * circular clipping, so no {@code circleCrop()} transform is needed.</p>
 *
 * <p>Any {@code ImageTintList} that was set on the view (e.g. for the initials placeholder)
 * is cleared before a real photo is loaded so the photo is not colour-filtered.</p>
 */
public final class ContactAvatarLoader {

    private ContactAvatarLoader() {}

    /**
     * Loads the contact photo for {@code sender} into {@code imageView}.
     *
     * <p>If READ_CONTACTS permission is missing or the contact has no photo, a
     * {@link ContactInitialsDrawable} is set directly without any async work.</p>
     *
     * @param imageView Target view; must have a live context.
     * @param sender    Phone number / address to look up.
     * @param textColor Initials text colour for the fallback drawable.
     * @param bgColor   Circle background colour for the fallback drawable.
     */
    public static void load( @NonNull ImageView imageView,
                              @Nullable String sender,
                              int textColor,
                              int bgColor ) {
        final ContactInitialsDrawable fallback = new ContactInitialsDrawable(
            textColor, bgColor, ContactInitialsDrawable.extractInitials( sender ) );

        final Uri photoUri = ContactsUtils.getContactPhotoUri( imageView.getContext(), sender );

        // Clear any tint that was applied for the initials placeholder so a real photo
        // is not colour-filtered by the theme tint.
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

