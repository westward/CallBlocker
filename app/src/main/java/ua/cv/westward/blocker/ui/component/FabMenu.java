package ua.cv.westward.blocker.ui.component;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.XmlRes;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ua.cv.westward.blocker.R;

public class FabMenu extends FrameLayout {

    // Constants
    private static final float COLLAPSED_FAB_SIZE_DP = 64f;
    private static final float EXPANDED_FAB_SIZE_DP = 56f;
    private static final long  STAGGER_DELAY = 50;
    private static final float MENU_BUTTON_SPACING_DP = 12f;
    private static final float MENU_MARGIN_END_DP = 16f;
    private static final float MENU_MARGIN_BOTTOM_DP = 72f;

    private FloatingActionButton mainFab;
    private LinearLayout menuContainer;
    private final Map<Integer, MaterialButton> menuButtonsMap = new HashMap<>();
    private final Map<Integer, OnMenuItemClickListener> menuListeners = new HashMap<>();

    private boolean isOpen = false;
    private boolean isAnimating = false;
    private long animationDuration;
    private float density;
    private int pendingMenuResId = -1;  // Menu resource ID from XML attribute

    @ColorInt
    private int fabColor = -1;  // -1 means use default
    @DrawableRes
    private int collapsedIconResId = R.drawable.ic_add;
    @DrawableRes
    private int expandedIconResId = R.drawable.ic_add;

    public FabMenu(Context context) {
        super(context);
        init(context, null);
    }

    public FabMenu(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public FabMenu(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(Context context, @Nullable AttributeSet attrs) {
        // Read custom attributes
        if (attrs != null) {
            try (TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.FabMenu)) {
                fabColor = ta.getColor(R.styleable.FabMenu_fabColor, -1);
                collapsedIconResId = ta.getResourceId(R.styleable.FabMenu_collapsedIcon, R.drawable.ic_add);
                expandedIconResId = ta.getResourceId(R.styleable.FabMenu_expandedIcon, R.drawable.ic_add);
                pendingMenuResId = ta.getResourceId(R.styleable.FabMenu_menu, -1);
            }
        }

        // Cache density and animation duration
        density = getResources().getDisplayMetrics().density;
        animationDuration = getResources().getInteger(android.R.integer.config_mediumAnimTime);

        // Build layout programmatically
        buildLayout();
        
        // Load menu if specified in XML attributes
        if (pendingMenuResId != -1) {
            try {
                loadMenuFromXml(pendingMenuResId);
            } catch (Exception e) {
                android.util.Log.e("FabMenu", "Failed to load menu from XML attribute", e);
            }
        }
    }

    private void buildLayout() {
        // Create FrameLayout as root
        setLayoutParams(new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ));

        // Create menu container (LinearLayout vertical)
        menuContainer = new LinearLayout(getContext());
        menuContainer.setId(View.generateViewId());
        menuContainer.setOrientation(LinearLayout.VERTICAL);
        menuContainer.setGravity(android.view.Gravity.END);

        FrameLayout.LayoutParams containerParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        containerParams.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
        containerParams.setMargins(0, 0, (int) dpToPx(MENU_MARGIN_END_DP), (int) dpToPx(MENU_MARGIN_BOTTOM_DP));
        menuContainer.setLayoutParams(containerParams);

        addView(menuContainer);

        // Create main FAB
        mainFab = new FloatingActionButton(getContext());
//        mainFab.setId(R.id.fab_main);
        mainFab.setContentDescription(getContext().getString(R.string.fab_menu_main));
        mainFab.setImageDrawable(AppCompatResources.getDrawable(getContext(), collapsedIconResId));

        if (fabColor != -1) {
            mainFab.setBackgroundTintList(android.content.res.ColorStateList.valueOf(fabColor));
        }

        FrameLayout.LayoutParams fabParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        fabParams.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
        fabParams.setMargins((int) dpToPx(16f), (int) dpToPx(16f), (int) dpToPx(16f), (int) dpToPx(16f));
        mainFab.setLayoutParams(fabParams);
        mainFab.setOnClickListener(v -> toggleMenu());

        applyCollapsedFabStyle();
        addView(mainFab);
    }

    private void createMenuButton(FabMenuItem item) {
        MaterialButton button = new MaterialButton(getContext());
        button.setId(item.getId());
        button.setText(item.getTextResId());
        button.setIcon(AppCompatResources.getDrawable(getContext(), item.getIconResId()));
        
        // Set text color (use resolved value if available, otherwise resolve from resource ID)
        if (item.hasResolvedColors()) {
            button.setTextColor(item.getResolvedTextColor());
            button.setBackgroundColor(item.getResolvedBackgroundColor());
        } else {
            button.setTextColor(ContextCompat.getColor(getContext(), item.getTextColorResId()));
            button.setBackgroundColor(ContextCompat.getColor(getContext(), item.getBackgroundColorResId()));
        }
        
        button.setContentDescription(getContext().getString(item.getTextResId()));
        button.setAlpha(0f);
        button.setClickable(false);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = (int) dpToPx(MENU_BUTTON_SPACING_DP);

        menuContainer.addView(button);
        menuButtonsMap.put(item.getId(), button);
    }

    private float dpToPx(float dp) {
        return dp * density;
    }

    private void applyCollapsedFabStyle() {
        mainFab.setCustomSize((int) dpToPx(COLLAPSED_FAB_SIZE_DP));
        mainFab.setImageDrawable(AppCompatResources.getDrawable(getContext(), collapsedIconResId));
    }

    private void applyExpandedFabStyle() {
        mainFab.setCustomSize((int) dpToPx(EXPANDED_FAB_SIZE_DP));
        mainFab.setImageDrawable(AppCompatResources.getDrawable(getContext(), expandedIconResId));
    }

    private void toggleMenu() {
        if (!isAnimating) {
            setMenu(!isOpen);
        }
    }

    private void setMenu(boolean open) {
        isOpen = open;
        isAnimating = true;

        if (open) {
            applyExpandedFabStyle();

            // Animate menu buttons in
            List<MaterialButton> buttons = new ArrayList<>(menuButtonsMap.values());
            for (int i = 0; i < buttons.size(); i++) {
                MaterialButton button = buttons.get(i);
                button.setVisibility(View.VISIBLE);
                button.animate()
                    .setStartDelay(STAGGER_DELAY * i)
                    .setDuration(animationDuration)
                    .translationY(0)
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setInterpolator(new OvershootInterpolator())
                    .withEndAction(i == buttons.size() - 1 ? () -> isAnimating = false : null)
                    .start();
                button.setClickable(true);
            }
        } else {
            applyCollapsedFabStyle();

            // Instantly hide menu buttons
            for (MaterialButton button : menuButtonsMap.values()) {
                button.setVisibility(View.INVISIBLE);
                button.setTranslationY(0);
                button.setAlpha(0f);
                button.setScaleX(1f);
                button.setScaleY(1f);
                button.setClickable(false);
            }
            isAnimating = false;
        }
    }

    /**
     * Add a menu item to the FAB menu
     */
    public void addMenuItem(FabMenuItem item) {
        createMenuButton(item);
    }

    /**
     * Add multiple menu items at once
     */
    public void addMenuItems(List<FabMenuItem> items) {
        for (FabMenuItem item : items) {
            addMenuItem(item);
        }
    }

    /**
     * Load menu items from an XML resource file
     *
     * @param xmlResId Resource ID of the XML menu file
     * @throws Exception if parsing fails
     */
    public void loadMenuFromXml(@XmlRes int xmlResId) throws Exception {
        List<FabMenuItem> items = FabMenuXmlParser.parseMenuItems(getContext(), xmlResId);
        addMenuItems(items);
    }

    /**
     * Load menu items from an XML resource file asynchronously
     *
     * @param xmlResId Resource ID of the XML menu file
     * @param onSuccess Callback when menu loads successfully
     * @param onError Callback for parsing errors
     */
    public void loadMenuFromXmlAsync(@XmlRes int xmlResId, Runnable onSuccess, @Nullable Throwable onError) {
        new Thread(() -> {
            try {
                loadMenuFromXml(xmlResId);
                if (onSuccess != null) {
                    post(onSuccess);
                }
            } catch (Exception e) {
                android.util.Log.e("FabMenu", "Failed to load menu from XML", e);
                if (onError != null) {
                    post(() -> {
                        // Error can be handled here
                    });
                }
            }
        }).start();
    }

    /**
     * Set click listener for a menu item by its ID
     */
    public void setMenuItemClickListener(int menuItemId, OnMenuItemClickListener listener) {
        menuListeners.put(menuItemId, listener);
        
        MaterialButton button = menuButtonsMap.get(menuItemId);
        if (button != null) {
            button.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onMenuItemClick(menuItemId);
                }
                setMenu(false);
            });
        }
    }

    /**
     * Enable or disable a menu item
     */
    public void setMenuItemEnabled(int menuItemId, boolean enabled) {
        MaterialButton button = menuButtonsMap.get(menuItemId);
        if (button != null) {
            button.setEnabled(enabled);
            button.setAlpha(enabled ? 1f : 0.5f);
        }
    }

    /**
     * Show or hide a menu item
     */
    public void setMenuItemVisible(int menuItemId, boolean visible) {
        MaterialButton button = menuButtonsMap.get(menuItemId);
        if (button != null) {
            button.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    /**
     * Get menu state
     */
    public boolean isMenuOpen() {
        return isOpen;
    }

    /**
     * Set main FAB color
     */
    public void setFabColor(@ColorInt int color) {
        this.fabColor = color;
        if (mainFab != null) {
            mainFab.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        }
    }

    /**
     * Set collapsed state icon
     */
    public void setCollapsedIcon(@DrawableRes int iconResId) {
        this.collapsedIconResId = iconResId;
        if (!isOpen && mainFab != null) {
            mainFab.setImageDrawable(AppCompatResources.getDrawable(getContext(), iconResId));
        }
    }

    /**
     * Set expanded state icon
     */
    public void setExpandedIcon(@DrawableRes int iconResId) {
        this.expandedIconResId = iconResId;
        if (isOpen && mainFab != null) {
            mainFab.setImageDrawable(AppCompatResources.getDrawable(getContext(), iconResId));
        }
    }
}
