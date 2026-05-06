package ua.cv.westward.blocker.ui.component;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.StringRes;

/**
 * Model for FAB menu items containing id, text, icon, and styling information.
 * Supports both color resource IDs and resolved color values.
 */
public class FabMenuItem {
    @IdRes
    private final int id;

    @StringRes
    private final int textResId;

    @DrawableRes
    private final int iconResId;

    @ColorRes
    private final int textColorResId;

    @ColorRes
    private final int backgroundColorResId;

    @ColorInt
    private final int resolvedTextColor;

    @ColorInt
    private final int resolvedBackgroundColor;

    private final boolean hasResolvedColors;

    /**
     * Constructor with color resource IDs.
     *
     * @param id unique menu item identifier
     * @param textResId string resource id for menu item text
     * @param iconResId drawable resource id for menu item icon
     * @param textColorResId color resource id for text
     * @param backgroundColorResId color resource id for button background
     */
    public FabMenuItem(@IdRes int id, @StringRes int textResId, @DrawableRes int iconResId,
                       @ColorRes int textColorResId, @ColorRes int backgroundColorResId) {
        this.id = id;
        this.textResId = textResId;
        this.iconResId = iconResId;
        this.textColorResId = textColorResId;
        this.backgroundColorResId = backgroundColorResId;
        this.resolvedTextColor = 0;
        this.resolvedBackgroundColor = 0;
        this.hasResolvedColors = false;
    }

    /**
     * Constructor with resolved color values (for inline colors).
     *
     * @param id unique menu item identifier
     * @param textResId string resource id for menu item text
     * @param iconResId drawable resource id for menu item icon
     * @param resolvedTextColor resolved color value (ARGB)
     * @param resolvedBackgroundColor resolved color value (ARGB)
     */
    public FabMenuItem(@IdRes int id, @StringRes int textResId, @DrawableRes int iconResId,
                       @ColorInt int resolvedTextColor, @ColorInt int resolvedBackgroundColor, boolean dummy) {
        this.id = id;
        this.textResId = textResId;
        this.iconResId = iconResId;
        this.textColorResId = 0;
        this.backgroundColorResId = 0;
        this.resolvedTextColor = resolvedTextColor;
        this.resolvedBackgroundColor = resolvedBackgroundColor;
        this.hasResolvedColors = true;
    }

    public int getId() {
        return id;
    }

    public int getTextResId() {
        return textResId;
    }

    public int getIconResId() {
        return iconResId;
    }

    public int getTextColorResId() {
        return textColorResId;
    }

    public int getBackgroundColorResId() {
        return backgroundColorResId;
    }

    public int getResolvedTextColor() {
        return resolvedTextColor;
    }

    public int getResolvedBackgroundColor() {
        return resolvedBackgroundColor;
    }

    public boolean hasResolvedColors() {
        return hasResolvedColors;
    }
}

