package ua.cv.westward.blocker.ui.component;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import android.graphics.Color;
import android.util.Log;
import android.util.Xml;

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
 *         app:backgroundColor="?attr/colorPrimary" /&gt;
 * &lt;/menu&gt;
 */
@SuppressLint("LogNotTimber")
public class FabMenuXmlParser {

    public static final String TAG = "FabMenuXmlParser";
    private static final String TAG_ITEM = "item";
    private static final String NAMESPACE_ANDROID = "http://schemas.android.com/apk/res/android";
    private static final String NAMESPACE_APP = "http://schemas.android.com/apk/res-auto";

    private final Context context;

    public FabMenuXmlParser(Context context) {
        this.context = context;
    }

    /**
     * Parse menu items from an XML resource
     *
     * @param xmlResId Resource ID of the XML menu file
     * @return List of parsed FabMenuItem objects
     */
    @NonNull
    public List<FabMenuItem> parseMenuItems(@XmlRes int xmlResId) throws Exception {
        List<FabMenuItem> items = new ArrayList<>();
        XmlResourceParser parser = context.getResources().getXml(xmlResId);

        try {
            int eventType = parser.getEventType();

            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && TAG_ITEM.equals(parser.getName())) {
                    FabMenuItem item = parseMenuItem(parser);
                    if (item != null) {
                        items.add(item);
                    }
                }
                eventType = parser.next();
            }
        } catch (XmlPullParserException | IOException e) {
            throw new Exception("Failed to parse FAB menu XML", e);
        } finally {
            parser.close();
        }

        return items;
    }

    /**
     * Parse a single menu item from XML attributes
     */
    @Nullable
    private FabMenuItem parseMenuItem(@NonNull XmlResourceParser parser) {
        try {
            // Use Xml.asAttributeSet for proper attribute handling
            android.util.AttributeSet attrs = Xml.asAttributeSet(parser);

            // Get standard Android attributes
            int id = attrs.getAttributeResourceValue(NAMESPACE_ANDROID, "id", -1);
            int titleResId = attrs.getAttributeResourceValue(NAMESPACE_ANDROID, "title", -1);
            int iconResId = attrs.getAttributeResourceValue(NAMESPACE_ANDROID, "icon", -1);

            // Validate required attributes
            if (id == -1 || titleResId == -1 || iconResId == -1) {
                Log.w(TAG, "Menu item missing required attributes (id, title, or icon)");
                return null;
            }

            // Parse colors using direct string parsing
            Integer textColor = resolveColorValue(attrs.getAttributeValue(NAMESPACE_APP, "textColor"));
            Integer backgroundColor = resolveColorValue(attrs.getAttributeValue(NAMESPACE_APP, "backgroundColor"));

            // Return item with resolved colors
            if (textColor != null && backgroundColor != null) {
                return new FabMenuItem(id, titleResId, iconResId, textColor, backgroundColor, true);
            }

            // Fallback to defaults if not resolved
            int defaultTextColor = ContextCompat.getColor(context, android.R.color.white);
            int defaultBgColor = ContextCompat.getColor(context, android.R.color.darker_gray);
            
            int finalTextColor = textColor != null ? textColor : defaultTextColor;
            int finalBgColor = backgroundColor != null ? backgroundColor : defaultBgColor;
            
            return new FabMenuItem(id, titleResId, iconResId, finalTextColor, finalBgColor, true);

        } catch (Exception e) {
            Log.e(TAG, "Error parsing menu item", e);
            return null;
        }
    }

    /**
     * Resolve a color value from XML attribute.
     * Handles both @color/... resource references and ?attr/... theme attributes.
     *
     * At compile time aapt encodes:
     *   @color/foo    →  plain integer string  e.g. "2131034112"
     *   ?attr/colorX  →  "?" + integer string  e.g. "?2130903065"
     */
    @Nullable
    private Integer resolveColorValue(@Nullable String value) {
        if (value == null) return null;

        if (value.startsWith("?")) {
            // Theme attribute — resolve against the current theme
            String stripped = value.substring(1);
            try {
                int attrId = Integer.parseInt(stripped);
                TypedArray ta = context.obtainStyledAttributes(new int[]{attrId});
                try {
                    return ta.getColor(0, Color.TRANSPARENT);
                } finally {
                    ta.recycle();
                }
            } catch (NumberFormatException e) {
                Log.w(TAG, "Failed to parse theme attribute: " + value);
                return null;
            }
        } else {
            // Direct resource reference
            try {
                int resId = Integer.parseInt(value);
                return ContextCompat.getColor(context, resId);
            } catch (NumberFormatException e) {
                Log.w(TAG, "Failed to parse color resource: " + value);
                return null;
            }
        }
    }
}



