package ua.cv.westward.blocker.ui.component;

/**
 * Listener interface for FAB menu item clicks.
 * Provides only the menu item ID that was clicked.
 */
public interface OnMenuItemClickListener {
    /**
     * Called when a menu item is clicked
     * @param menuItemId The ID of the clicked menu item
     */
    void onMenuItemClick(int menuItemId);
}

