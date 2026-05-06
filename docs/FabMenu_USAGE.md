
# FabMenu Component - Usage Guide

## Overview
A customizable Floating Action Button menu with dynamic menu items, animations, and programmatic or XML-based configuration.

## Quick Start - XML Menu Definition (Recommended)

### 1. Define Menu in XML (res/menu/fab_menu_example.xml)
```text
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto">
    
    <!-- Using color references -->
    <item
        android:id="@+id/menu_share"
        android:title="@string/share"
        android:icon="@drawable/ic_share"
        app:textColor="@color/md_theme_onPrimary"
        app:backgroundColor="@color/md_theme_primary" />

    <!-- Using inline hex colors -->
    <item
        android:id="@+id/menu_delete"
        android:title="@string/delete"
        android:icon="@drawable/ic_delete"
        app:textColor="#FFFFFF"
        app:backgroundColor="#D32F2F" />
    
    <!-- Mixing references and inline colors -->
    <item
        android:id="@+id/menu_edit"
        android:title="@string/edit"
        android:icon="@drawable/ic_edit"
        app:textColor="@color/md_theme_onTertiary"
        app:backgroundColor="#009688" />
</menu>
```

### 2. Add FabMenu to Layout (with automatic menu loading)
```text
<ua.cv.westward.blocker.ui.component.FabMenu
    android:id="@+id/fab_menu"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    app:menu="@menu/fab_menu_example"
    app:fabColor="@color/md_theme_primary"
    app:collapsedIcon="@drawable/ic_add"
    app:expandedIcon="@drawable/ic_close" />
```

### 3. Set Click Listeners in Code
```text
FabMenu fabMenu = findViewById(R.id.fab_menu);

// Menu is automatically loaded from XML

// Set click listeners
fabMenu.setMenuItemClickListener(R.id.menu_share, menuItemId -> {
    Toast.makeText(this, "Share clicked", Toast.LENGTH_SHORT).show();
});

fabMenu.setMenuItemClickListener(R.id.menu_delete, menuItemId -> {
    Toast.makeText(this, "Delete clicked", Toast.LENGTH_SHORT).show();
});

// Control menu items
fabMenu.setMenuItemEnabled(R.id.menu_delete, false);
fabMenu.setMenuItemVisible(R.id.menu_delete, false);
```

## Alternative: Load Menu Programmatically

### 1. Add FabMenu without auto-loading menu
```text
<ua.cv.westward.blocker.ui.component.FabMenu
    android:id="@+id/fab_menu"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    app:fabColor="@color/md_theme_primary"
    app:collapsedIcon="@drawable/ic_add"
    app:expandedIcon="@drawable/ic_close" />
```

### 2. Load menu from code
```text
FabMenu fabMenu = findViewById(R.id.fab_menu);

// Load menu from XML resource
fabMenu.loadMenuFromXml(R.menu.fab_menu_example);
```

### 3. Or create menu programmatically
```text
FabMenuItem item = new FabMenuItem(
    R.id.menu_share,
    R.string.share,
    R.drawable.ic_share,
    R.color.md_theme_onPrimary,
    R.color.md_theme_primary
);
fabMenu.addMenuItem(item);
```

## FabMenu XML Attributes

| Attribute           | Type      | Description                         |
|---------------------|-----------|-------------------------------------|
| `app:menu`          | reference | Menu resource to load automatically |
| `app:fabColor`      | color     | Main FAB button background color    |
| `app:collapsedIcon` | reference | Icon when menu is closed            |
| `app:expandedIcon`  | reference | Icon when menu is opened            |

## Menu Item XML Attributes

| Attribute             | Required | Format           | Description                                          |
|-----------------------|----------|------------------|------------------------------------------------------|
| `android:id`          | Yes      | reference        | Unique menu item ID                                  |
| `android:title`       | Yes      | reference        | String resource for button text                      |
| `android:icon`        | Yes      | reference        | Drawable resource for button icon                    |
| `app:textColor`       | No       | color\|reference | Text color (inline #RRGGBB or @color/resource)       |
| `app:backgroundColor` | No       | color\|reference | Background color (inline #RRGGBB or @color/resource) |

**Color Format Examples:**
- Resource reference: `app:textColor="@color/md_theme_onPrimary"`
- Inline hex color: `app:textColor="#FFFFFF"`
- Inline named color: Not supported, use hex or reference

## API Methods

### Loading Menu
```text
fabMenu.loadMenuFromXml(@XmlRes int xmlResId)
fabMenu.loadMenuFromXmlAsync(int xmlResId, Runnable onSuccess, Throwable onError)
```

### Adding Menu Items
```text
fabMenu.addMenuItem(FabMenuItem item)
fabMenu.addMenuItems(List<FabMenuItem> items)
```

### Handling Clicks
```text
fabMenu.setMenuItemClickListener(int menuItemId, OnMenuItemClickListener listener)
// Listener: void onMenuItemClick(int menuItemId)
```

### Menu Item Control
```text
fabMenu.setMenuItemEnabled(int menuItemId, boolean enabled)
fabMenu.setMenuItemVisible(int menuItemId, boolean visible)
```

### FAB Customization
```text
fabMenu.setFabColor(@ColorInt int color)
fabMenu.setCollapsedIcon(@DrawableRes int iconResId)
fabMenu.setExpandedIcon(@DrawableRes int iconResId)
fabMenu.isMenuOpen()
```

## Component Files
- `FabMenu.java` - Main component
- `FabMenuItem.java` - Menu item data model
- `OnMenuItemClickListener.java` - Click listener interface
- `FabMenuXmlParser.java` - XML parser
- `attrs.xml` - Custom XML attributes


