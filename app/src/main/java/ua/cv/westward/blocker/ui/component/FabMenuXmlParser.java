package ua.cv.westward.blocker.ui.component;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import android.graphics.Color;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.XmlRes;
import androidx.core.content.ContextCompat;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser for loading FAB menu items from XML resource files.
 * <p>
 * Expected XML format:
 * &lt;menu&gt;
 *     &lt;item
 *         android:id="@+id/menu_item_id"
 *         android:title="@string/item_text"
 *         android:icon="@drawable/item_icon"
 *         app:textColor="@color/text_color"
 *         app:backgroundColor="@color/bg_color" /&gt;
 * &lt;/menu&gt;
 */
@SuppressLint("LogNotTimber")
public class FabMenuXmlParser {

    public static final String TAG = "FabMenuXmlParser";
    private static final String TAG_ITEM = "item";
    private static final String NAMESPACE_ANDROID = "http://schemas.android.com/apk/res/android";
    private static final String NAMESPACE_APP = "http://schemas.android.com/apk/res-auto";

    /**
     * Parse menu items from an XML resource
     *
     * @param context Context for resolving resources
     * @param xmlResId Resource ID of the XML menu file
     * @return List of parsed FabMenuItem objects
     * @throws Exception if XML parsing fails
     */
    @NonNull
    public static List<FabMenuItem> parseMenuItems( Context context, @XmlRes int xmlResId ) throws Exception {
        List<FabMenuItem> items = new ArrayList<>();

        try (XmlResourceParser parser = context.getResources().getXml(xmlResId)) {
            int eventType = parser.getEventType();

            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    if (TAG_ITEM.equals(parser.getName())) {
                        FabMenuItem item = parseMenuItem(context, parser);
                        if (item != null) {
                            items.add(item);
                        }
                    }
                }
                eventType = parser.next();
            }
        } catch (XmlPullParserException | IOException e) {
            throw new Exception("Failed to parse FAB menu XML", e);
        }

        return items;
    }

    /**
     * Parse a single menu item from XML attributes
     */
    @Nullable
    private static FabMenuItem parseMenuItem( Context context, XmlResourceParser parser ) {
        try {
            // Get standard Android attributes
            int id = parser.getAttributeResourceValue(NAMESPACE_ANDROID, "id", -1);
            int titleResId = parser.getAttributeResourceValue(NAMESPACE_ANDROID, "title", -1);
            int iconResId = parser.getAttributeResourceValue(NAMESPACE_ANDROID, "icon", -1);

            // Validate required attributes
            if (id == -1 || titleResId == -1 || iconResId == -1) {
                Log.w(TAG, "Menu item missing required attributes (id, title, or icon)");
                return null;
            }

            // Parse colors - support both resource references (@color/name) and inline values (#RRGGBB)
            int textColorResId = getColorAttributeResourceId(parser, "textColor");
            int bgColorResId = getColorAttributeResourceId(parser, "backgroundColor");

            // If both are resource references (or -1 for defaults), use resource ID constructor
            if (textColorResId != -1 && bgColorResId != -1) {
                return new FabMenuItem(id, titleResId, iconResId, textColorResId, bgColorResId);
            }

            // Otherwise, resolve to actual color values
            int resolvedTextColor = resolveColorAttribute(context, parser, "textColor", android.R.color.white);
            int resolvedBgColor = resolveColorAttribute(context, parser, "backgroundColor", android.R.color.darker_gray);

            return new FabMenuItem(id, titleResId, iconResId, resolvedTextColor, resolvedBgColor, true);

        } catch (Exception e) {
            Log.e( TAG, "Error parsing menu item", e);
            return null;
        }
    }

    /**
     * Get color attribute as resource ID, or -1 if not a reference
     */
    private static int getColorAttributeResourceId(XmlResourceParser parser, String attrName) {
        try {
            return parser.getAttributeResourceValue(NAMESPACE_APP, attrName, -1);
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * Resolve a color attribute to an actual color value.
     * Supports both resource references (@color/name, ?attr/colorPrimary) and inline hex colors (#RRGGBB).
     */
    private static int resolveColorAttribute(Context context, @NonNull XmlResourceParser parser, String attrName, int defaultColorResId) {
        String attrValue = parser.getAttributeValue(NAMESPACE_APP, attrName);
        Log.d(TAG, "Resolving color attribute: " + attrName + " = " + attrValue);

        if (attrValue == null || attrValue.isEmpty()) {
            Log.d(TAG, "Attribute value is null/empty, using default");
            return ContextCompat.getColor(context, defaultColorResId);
        }

        // Handle theme attributes like ?attr/colorPrimary
        if (attrValue.startsWith("?")) {
            Log.d(TAG, "Detected theme attribute: " + attrValue);
            return resolveThemeAttribute(context, attrValue, ContextCompat.getColor(context, defaultColorResId));
        }

        // Handle resource references like @color/colorName
        if (attrValue.startsWith("@")) {
            try {
                int resId = parser.getAttributeResourceValue(NAMESPACE_APP, attrName, -1);
                if (resId != -1) {
                    Log.d(TAG, "Resolved resource reference to ID: " + resId);
                    return ContextCompat.getColor(context, resId);
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to resolve resource reference for attribute: " + attrName, e);
            }
        }

        // Try to parse as inline hex color
        if (attrValue.startsWith("#")) {
            try {
                return Color.parseColor(attrValue);
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "Invalid color value: " + attrValue);
            }
        }

        // Fall back to default
        Log.d(TAG, "Using default color for attribute: " + attrName);
        return ContextCompat.getColor(context, defaultColorResId);
    }

    /**
     * Resolve a theme attribute (e.g., ?attr/colorPrimary) to an actual color value.
     * Uses dynamic resolution like Material Components
     */
    private static int resolveThemeAttribute(Context context, String attrValue, int defaultColor) {
        // Extract the attribute name from ?attr/attributeName
        String attrName = attrValue.replace("?attr/", "").replace("?", "");
        Log.d(TAG, "Resolving theme attribute: " + attrName);

        // First, try to find the attribute in the app's theme (Material 3, custom themes, etc.)
        int customAttrColor = resolveCustomThemeAttribute(context, attrName, -1);
        if (customAttrColor != -1) {
            Log.d(TAG, "Found custom theme attribute: " + attrName + " = " + customAttrColor);
            return customAttrColor;
        }

        // Then, try to find it in android.R.attr using dynamic resolution
        int androidAttrColor = resolveAndroidThemeAttribute(context, attrName, -1);
        if (androidAttrColor != -1) {
            Log.d(TAG, "Found android theme attribute: " + attrName + " = " + androidAttrColor);
            return androidAttrColor;
        }

        Log.w(TAG, "Could not resolve theme attribute: " + attrName);
        return defaultColor;
    }

    /**
     * Helper to get a theme attribute color using TypedArray (Material Components approach)
     */
    @SuppressLint({"all"})
    private static int getThemeAttrColor(Context context, int attrId, int defaultColor) {
        TypedArray ta = context.getTheme().obtainStyledAttributes(new int[]{attrId});
        try {
            return ta.getColor(0, defaultColor);
        } finally {
            ta.recycle();
        }
    }

    /**
     * Try to resolve custom theme attributes that aren't in android.R.attr
     * Returns -1 if not found
     */
    @SuppressLint({"DiscouragedApi", "SameParameterValue"})
    private static int resolveCustomThemeAttribute(Context context, String attrName, int notFoundValue) {
        try {
            // Try from the app's R.attr using getIdentifier
            int attrId = context.getResources().getIdentifier(attrName, "attr", context.getPackageName());
            Log.d(TAG, "Custom attribute '" + attrName + "' resolved to ID: " + attrId);

            if (attrId != 0) {
                return getThemeAttrColor(context, attrId, notFoundValue);
            }

            Log.d(TAG, "Could not find custom attribute: " + attrName);
            return notFoundValue;

        } catch (Exception e) {
            Log.d(TAG, "Failed to resolve custom theme attribute: " + attrName, e);
            return notFoundValue;
        }
    }

    /**
     * Try to resolve android framework theme attributes dynamically
     * Returns -1 if not found
     */
    @SuppressLint({"DiscouragedApi", "SameParameterValue"})
    private static int resolveAndroidThemeAttribute(Context context, String attrName, int notFoundValue) {
        try {
            // Use getIdentifier to dynamically resolve from android.R.attr
            int attrId = context.getResources().getIdentifier(attrName, "attr", "android");
            Log.d(TAG, "Android attribute '" + attrName + "' resolved to ID: " + attrId);

            if (attrId != 0) {
                return getThemeAttrColor(context, attrId, notFoundValue);
            }

            Log.d(TAG, "Could not find android attribute: " + attrName);
            return notFoundValue;

        } catch (Exception e) {
            Log.d(TAG, "Failed to resolve android theme attribute: " + attrName, e);
            return notFoundValue;
        }
    }
}



