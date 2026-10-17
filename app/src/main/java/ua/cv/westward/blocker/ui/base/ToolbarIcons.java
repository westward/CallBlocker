package ua.cv.westward.blocker.ui.base;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.view.MenuItem;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;

import ua.cv.westward.blocker.utils.Utils;

/**
 * Sets toolbar action icons from code. An icon set this way skips the menu XML's
 * {@code app:iconTint}, so the tint is applied here — which is why menus whose icons change
 * at runtime need no {@code menu-night} duplicate, unlike {@code menu_rules.xml}.
 */
public final class ToolbarIcons {

    private ToolbarIcons() {}

    /** Sets the item's icon, tinted for the toolbar in the current day/night theme. */
    public static void apply( @NonNull Context context, @NonNull MenuItem item, @DrawableRes int iconRes ) {
        // Same day/night choice the duplicated menu-night files make with app:iconTint.
        final boolean night = (context.getResources().getConfiguration().uiMode
            & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final int attr = night
            ? com.google.android.material.R.attr.colorSurfaceInverse
            : com.google.android.material.R.attr.colorOnPrimary;
        apply( context, item, iconRes, Utils.resolveColor( context, attr ));
    }

    /** Sets the item's icon with an explicit tint, e.g. to flag a state that needs attention. */
    public static void apply( @NonNull Context context, @NonNull MenuItem item,
                              @DrawableRes int iconRes, @ColorInt int tint ) {
        final Drawable icon = AppCompatResources.getDrawable( context, iconRes );
        if( icon == null ) return;
        icon.mutate().setTint( tint );
        item.setIcon( icon );
    }
}
