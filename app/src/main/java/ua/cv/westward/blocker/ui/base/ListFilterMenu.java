package ua.cv.westward.blocker.ui.base;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.ui.ListFilter;
import ua.cv.westward.blocker.utils.Utils;

/**
 * Wiring between the toolbar filter menu and {@link ListFilter}, shared by the Call log and
 * SMS list screens.
 * <p>
 * The icon reflects the active filter, so a persisted filter is visible the moment a screen
 * opens rather than silently hiding rows. Because the icon must be set from code, the tint is
 * applied here too — which is why these menus need no {@code menu-night} duplicate, unlike
 * {@code menu_rules.xml}.
 */
public final class ListFilterMenu {

    private ListFilterMenu() {}

    /**
     * Maps a tapped menu item to the filter it selects.
     * @return the filter, or {@code null} if this item is not one of the three filter items.
     */
    @Nullable
    public static ListFilter fromMenuItemId( int itemId ) {
        if( itemId == R.id.action_filter_all )     return ListFilter.ALL;
        if( itemId == R.id.action_filter_allowed ) return ListFilter.ALLOWED;
        if( itemId == R.id.action_filter_blocked ) return ListFilter.BLOCKED;
        return null;
    }

    /** The submenu item id that should show as checked for the given filter. */
    public static int menuItemIdOf( @NonNull ListFilter filter ) {
        switch( filter ) {
            case ALLOWED: return R.id.action_filter_allowed;
            case BLOCKED: return R.id.action_filter_blocked;
            default:      return R.id.action_filter_all;
        }
    }

    /** Sets the toolbar icon for the active filter, tinted for the current day/night theme. */
    public static void applyIcon( @NonNull Context context, @NonNull MenuItem filterItem, @NonNull ListFilter filter ) {
        final Drawable icon = AppCompatResources.getDrawable( context, iconResOf( filter ));
        if( icon == null ) return;

        // Same day/night choice the duplicated menu-night files make with app:iconTint.
        final boolean night = (context.getResources().getConfiguration().uiMode
            & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final int attr = night
            ? com.google.android.material.R.attr.colorSurfaceInverse
            : com.google.android.material.R.attr.colorOnPrimary;

        icon.mutate().setTint( Utils.resolveColor( context, attr ));
        filterItem.setIcon( icon );
    }

    private static int iconResOf( @NonNull ListFilter filter ) {
        switch( filter ) {
            case ALLOWED: return R.drawable.ic_check_circle;
            case BLOCKED: return R.drawable.outline_block_24;
            default:      return R.drawable.outline_filter_list_24;
        }
    }
}
