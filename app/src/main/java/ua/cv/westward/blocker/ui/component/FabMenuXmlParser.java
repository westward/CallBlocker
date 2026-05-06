package ua.cv.westward.blocker.ui.component;

import android.annotation.SuppressLint;
import android.content.Context;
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
        // First, try to get as a resource reference (handles both @ and ? prefixes)
        try {
            int resId = parser.getAttributeResourceValue(NAMESPACE_APP, attrName, -1);
            if (resId != -1) {
                return ContextCompat.getColor(context, resId);
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to resolve resource reference for attribute: " + attrName);
        }

        // If not a resource reference, try to parse as inline hex color
        String colorStr = parser.getAttributeValue(NAMESPACE_APP, attrName);
        if (colorStr != null && !colorStr.isEmpty()) {
            try {
                return Color.parseColor(colorStr);
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "Invalid color value: " + colorStr);
            }
        }

        // Fall back to default
        return ContextCompat.getColor(context, defaultColorResId);
    }
}



