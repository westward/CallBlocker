package ua.cv.westward.blocker.ui.component;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.XmlRes;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.shape.ShapeAppearanceModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ua.cv.westward.blocker.R;

@SuppressLint("LogNotTimber")
public class FabMenu extends FrameLayout {

    /**
     * Data class to hold menu button state: the button view and its visibility state
     */
    private static class MenuButtonState {
        final MaterialButton button;
        boolean isVisible;

        MenuButtonState( MaterialButton button, boolean isVisible ) {
            this.button = button;
            this.isVisible = isVisible;
        }
    }

    // Constants
    private static final float COLLAPSED_FAB_SIZE_DP = 56f;
    private static final float EXPANDED_FAB_SIZE_DP = 48f;
    private static final long  STAGGER_DELAY = 50;
    private static final float MENU_BUTTON_SPACING_DP = 0f;
    private static final float MENU_MARGIN_END_DP = 16f;
    private static final float MENU_MARGIN_BOTTOM_DP = 80f;
    private static final float BUTTON_ANIMATION_OFFSET_DP = 100f;  // Initial offset for bottom-to-top animation
    private static final float BUTTON_HEIGHT_DP = 48f;             // Material Design button height
    private static final float BUTTON_HORIZONTAL_PADDING_DP = 16f; // Tiny horizontal padding
    private static final float BUTTON_VERTICAL_PADDING_DP = 4f;    // Vertical padding

    private FloatingActionButton mainFab;
    private LinearLayout menuContainer;
    private final Map<Integer, MenuButtonState> menuItemsState = new HashMap<>();

    private boolean isOpen = false;
    private boolean isAnimating = false;
    private long animationDuration;
    private float density;
    private int pendingMenuResId = -1;  // Menu resource ID from XML attribute

    @ColorInt private int fabColorExpanded = -1;  // -1 means use default
    @ColorInt private int fabColorCollapsed = -1;  // -1 means use default
    @ColorInt private int fabIconTintExpanded = -1;  // -1 means use default
    @ColorInt private int fabIconTintCollapsed = -1;  // -1 means use default
    private boolean hasFabIconTintExpanded = false;  // Track if tint was explicitly set
    private boolean hasFabIconTintCollapsed = false;  // Track if tint was explicitly set

    @DrawableRes private int collapsedIconResId = R.drawable.outline_add_24;
    @DrawableRes private int expandedIconResId = R.drawable.outline_add_24;

    private OnMenuItemClickListener menuItemClickListener;
    private final View.OnClickListener menuButtonClickListener = v -> {
        if( menuItemClickListener != null ) {
            menuItemClickListener.onMenuItemClick( v.getId() );
        }
        if( !isAnimating ) {
            setMenu( false );
        }
    };

    public FabMenu( Context context ) {
        super( context );
        init( context, null );
    }

    public FabMenu( Context context, @Nullable AttributeSet attrs ) {
        super( context, attrs );
        init( context, attrs );
    }

    public FabMenu( Context context, @Nullable AttributeSet attrs, int defStyleAttr ) {
        super( context, attrs, defStyleAttr );
        init( context, attrs );
    }

    private void init( Context context, @Nullable AttributeSet attrs ) {
        // Read custom attributes
        if( attrs != null ) {
            try( TypedArray ta = context.obtainStyledAttributes( attrs, R.styleable.FabMenu ) ) {
                fabColorExpanded = ta.getColor( R.styleable.FabMenu_fabColorExpanded, -1 );
                fabColorCollapsed = ta.getColor( R.styleable.FabMenu_fabColorCollapsed, -1 );
                fabIconTintExpanded = ta.getColor( R.styleable.FabMenu_fabIconTintExpanded, -1 );
                fabIconTintCollapsed = ta.getColor( R.styleable.FabMenu_fabIconTintCollapsed, -1 );
                if( ta.hasValue( R.styleable.FabMenu_fabIconTintExpanded ) ) {
                    hasFabIconTintExpanded = true;
                }
                if( ta.hasValue( R.styleable.FabMenu_fabIconTintCollapsed ) ) {
                    hasFabIconTintCollapsed = true;
                }
                collapsedIconResId = ta.getResourceId( R.styleable.FabMenu_collapsedIcon, R.drawable.outline_add_24 );
                expandedIconResId = ta.getResourceId( R.styleable.FabMenu_expandedIcon, R.drawable.outline_add_24 );
                pendingMenuResId = ta.getResourceId( R.styleable.FabMenu_menu, -1 );
            }
        }

        // Cache density and animation duration
        density = getResources().getDisplayMetrics().density;
        animationDuration = getResources().getInteger( android.R.integer.config_shortAnimTime );

        // Build layout programmatically
        buildLayout();

        // Load menu if specified in XML attributes
        if( pendingMenuResId != -1 ) {
            try {
                loadMenuFromXml( pendingMenuResId );
            } catch( Exception e ) {
                Log.e( "FabMenu", "Failed to load menu from XML attribute", e );
            }
        }
    }

    private void buildLayout() {
        // Create FrameLayout as root
        setLayoutParams( new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ) );

        // Disable clipping on this FrameLayout to prevent button clipping during animation
        setClipChildren( false );
        setClipToPadding( false );

        // Add padding to allow buttons to animate upward and leftward without clipping
        int animationSpacePx = (int) dpToPx( BUTTON_ANIMATION_OFFSET_DP + 20f );  // Extra space for animation
        setPadding( animationSpacePx, animationSpacePx, 0, 0 );

        // Create menu container (LinearLayout vertical)
        menuContainer = new LinearLayout( getContext() );
        menuContainer.setId( View.generateViewId() );
        menuContainer.setOrientation( LinearLayout.VERTICAL );
        menuContainer.setGravity( android.view.Gravity.END );
        menuContainer.setClipChildren( false );  // Allow buttons to animate outside bounds without clipping
        menuContainer.setClipToPadding( false );

        FrameLayout.LayoutParams containerParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        containerParams.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
        containerParams.setMargins( 0, 0, (int) dpToPx( MENU_MARGIN_END_DP ), (int) dpToPx( MENU_MARGIN_BOTTOM_DP ) );
        menuContainer.setLayoutParams( containerParams );

        addView( menuContainer );

        // Create main FAB
        mainFab = new FloatingActionButton( getContext() );
        mainFab.setImageDrawable( AppCompatResources.getDrawable( getContext(), collapsedIconResId ) );

        if( fabColorCollapsed != -1 ) {
            mainFab.setBackgroundTintList( ColorStateList.valueOf( fabColorCollapsed ) );
        }

        // Apply icon tint after setting the drawable
        if( hasFabIconTintCollapsed ) {
            mainFab.setImageTintList( ColorStateList.valueOf( fabIconTintCollapsed ) );
        }

        FrameLayout.LayoutParams fabParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        fabParams.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
        final int dp16 = (int) dpToPx( 16f );
        fabParams.setMargins( dp16, dp16, dp16, dp16 );
        mainFab.setLayoutParams( fabParams );
        mainFab.setOnClickListener( v -> toggleMenu() );

        applyCollapsedFabStyle();
        addView( mainFab );
    }

    private void createMenuButton( @NonNull FabMenuItem item ) {
        MaterialButton button = new MaterialButton( getContext() );
        button.setId( item.getId() );
        button.setText( item.getTextResId() );
        button.setIcon( AppCompatResources.getDrawable( getContext(), item.getIconResId() ));

        // Set text color (use resolved value if available, otherwise resolve from resource ID)
        if( item.hasResolvedColors() ) {
            button.setTextColor( item.getResolvedTextColor() );
            button.setBackgroundColor( item.getResolvedBackgroundColor() );
        } else {
            button.setTextColor( ContextCompat.getColor( getContext(), item.getTextColorResId() ));
            button.setBackgroundColor( ContextCompat.getColor( getContext(), item.getBackgroundColorResId() ));
        }

        button.setContentDescription( getContext().getString( item.getTextResId() ));

        // Force button to wrap width and fixed height
        final int height = (int) dpToPx( BUTTON_HEIGHT_DP );
        button.setMinWidth( 0 );
        button.setMinimumWidth( 0 );
        button.setMinHeight( height );
        button.setMinimumHeight( height );

        // Set explicit padding
        int horizontalPadding = (int) dpToPx( BUTTON_HORIZONTAL_PADDING_DP );
        int verticalPadding = (int) dpToPx( BUTTON_VERTICAL_PADDING_DP );
        button.setPadding( horizontalPadding, verticalPadding, horizontalPadding, verticalPadding );

        // Initial state for animation: below final position, scaled from left
        button.setAlpha( 0f );
        button.setTranslationY( dpToPx( BUTTON_ANIMATION_OFFSET_DP ));
        button.setScaleX( 0f );
        button.setClickable( false );
        button.setVisibility( GONE );  // Initially hidden since menu is closed

        // Create layout params with wrap width and fixed height
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            height
        );
        params.bottomMargin = (int) dpToPx( MENU_BUTTON_SPACING_DP );

        button.setOnClickListener( menuButtonClickListener );

        // Add to container and set params
        menuContainer.addView( button, params );
        menuItemsState.put( item.getId(), new MenuButtonState( button, true ));  // Track button and visibility state
    }

    private float dpToPx( float dp ) {
        return dp * density;
    }

    private void applyCollapsedFabStyle() {
        mainFab.setCustomSize( (int) dpToPx( COLLAPSED_FAB_SIZE_DP ));
        mainFab.setImageDrawable( AppCompatResources.getDrawable( getContext(), collapsedIconResId ));
        // Reapply icon tint after changing drawable
        if( hasFabIconTintCollapsed ) {
            mainFab.setImageTintList( ColorStateList.valueOf( fabIconTintCollapsed ));
        }
        // Apply collapsed color
        if( fabColorCollapsed != -1 ) {
            mainFab.setBackgroundTintList( ColorStateList.valueOf( fabColorCollapsed ));
        }
        // Set rounded corners (16dp corner radius for a slightly square appearance with rounded edges)
        ShapeAppearanceModel roundedShape = new ShapeAppearanceModel.Builder()
            .setAllCornerSizes( dpToPx( 16f ))
            .build();
        mainFab.setShapeAppearanceModel( roundedShape );
    }

    private void applyExpandedFabStyle() {
        final float size = dpToPx( EXPANDED_FAB_SIZE_DP );
        mainFab.setCustomSize( (int) size );
        mainFab.setImageDrawable( AppCompatResources.getDrawable( getContext(), expandedIconResId ));
        // Reapply icon tint after changing drawable
        if( hasFabIconTintExpanded ) {
            mainFab.setImageTintList( ColorStateList.valueOf( fabIconTintExpanded ));
        }
        // Apply expanded color
        if( fabColorExpanded != -1 ) {
            mainFab.setBackgroundTintList( ColorStateList.valueOf( fabColorExpanded ));
        }
        // Set circular shape (half of the size)
        float radius = size / 2f;
        ShapeAppearanceModel circularShape = new ShapeAppearanceModel.Builder()
            .setAllCornerSizes( radius )
            .build();
        mainFab.setShapeAppearanceModel( circularShape );
    }

    private void toggleMenu() {
        if( !isAnimating ) {
            setMenu( !isOpen );
        }
    }

    private void setMenu( boolean open ) {
        isOpen = open;
        isAnimating = true;
        if( open ) {
            applyExpandedFabStyle();
            // Animate menu buttons in (bottom to top, appearing from left)
            List<MenuButtonState> buttons = new ArrayList<>( menuItemsState.values() );
            // First, set all buttons that should not be visible to GONE so they don't affect layout
            for( MenuButtonState state : buttons ) {
                if( !state.isVisible ) {
                    state.button.setVisibility( GONE );
                }
            }
            // Then animate visible buttons
            int visibleButtonIndex = 0;
            for( MenuButtonState state : buttons ) {
                if( state.isVisible ) {
                    state.button.setVisibility( VISIBLE );
                    state.button.animate()
                        .setStartDelay( STAGGER_DELAY * visibleButtonIndex )
                        .setDuration( animationDuration )
                        .translationY( 0 )  // Animate from offset to 0 (bottom to top)
                        .alpha( 1f )
                        .scaleX( 1f )  // Animate from 0 (left to right appearance)
                        .scaleY( 1f )
                        .setInterpolator( new OvershootInterpolator() )
                        .withEndAction( visibleButtonIndex == (int) buttons.stream().filter( b -> b.isVisible ).count() - 1 ? () -> isAnimating = false : null )
                        .start();
                    state.button.setClickable( true );
                    visibleButtonIndex++;
                }
            }
            // Set isAnimating to false if no visible buttons
            boolean hasVisibleButtons = menuItemsState.values().stream().anyMatch( state -> state.isVisible );
            if( !hasVisibleButtons ) {
                isAnimating = false;
            }
        } else {
            applyCollapsedFabStyle();
            // Hide all menu buttons and reset animation state
            for( MenuButtonState state : menuItemsState.values() ) {
                state.button.setVisibility( GONE );
                state.button.setTranslationY( dpToPx( BUTTON_ANIMATION_OFFSET_DP ) );
                state.button.setAlpha( 0f );
                state.button.setScaleX( 0f );
                state.button.setScaleY( 1f );
                state.button.setClickable( false );
            }
            isAnimating = false;
        }
    }

    /**
     * Add a menu item to the FAB menu
     */
    public void addMenuItem( FabMenuItem item ) {
        createMenuButton( item );
    }

    /**
     * Add multiple menu items at once
     */
    public void addMenuItems( @NonNull List<FabMenuItem> items ) {
        for( FabMenuItem item : items ) {
            addMenuItem( item );
        }
    }

    /**
     * Clear all menu items
     */
    public void clearMenuItems() {
        menuContainer.removeAllViews();
        menuItemsState.clear();

        // If menu is open, close it
        if( isOpen ) {
            setMenu( false );
        }
    }

    /**
     * Load menu items from an XML resource file
     *
     * @param xmlResId Resource ID of the XML menu file
     * @throws Exception if parsing fails
     */
    public void loadMenuFromXml( @XmlRes int xmlResId ) throws Exception {
        clearMenuItems();
        FabMenuXmlParser parser = new FabMenuXmlParser( getContext() );
        List<FabMenuItem> items = parser.parseMenuItems( xmlResId );
        addMenuItems( items );
    }

    /**
     * Set click listener for a menu item by its ID
     */
    public void setMenuItemClickListener( OnMenuItemClickListener listener ) {
        menuItemClickListener = listener;
    }

    /**
     * Enable or disable a menu item
     */
    public void setMenuItemEnabled( int menuItemId, boolean enabled ) {
        MenuButtonState state = menuItemsState.get( menuItemId );
        if( state != null ) {
            state.button.setEnabled( enabled );
            state.button.setAlpha( enabled ? 1f : 0.5f );
        }
    }

    /**
     * Show or hide a menu item
     */
    public void setMenuItemVisible( int menuItemId, boolean visible ) {
        MenuButtonState state = menuItemsState.get( menuItemId );
        if( state != null ) {
            // Update the visibility state
            state.isVisible = visible;
            // If menu is open, apply the visibility change immediately
            if( isOpen ) {
                state.button.setVisibility( visible ? VISIBLE : GONE );
            }
        }
    }

    /**
     * Get menu state
     */
    public boolean isMenuOpen() {
        return isOpen;
    }

    /**
     * Set main FAB color for expanded state
     */
    public void setFabColorExpanded( @ColorInt int color ) {
        this.fabColorExpanded = color;
        if( mainFab != null && isOpen ) {
            mainFab.setBackgroundTintList( ColorStateList.valueOf( color ));
        }
    }

    /**
     * Set main FAB color for collapsed state
     */
    public void setFabColorCollapsed( @ColorInt int color ) {
        this.fabColorCollapsed = color;
        if( mainFab != null && !isOpen ) {
            mainFab.setBackgroundTintList( ColorStateList.valueOf( color ));
        }
    }

    /**
     * Set main FAB icon tint for expanded state
     */
    public void setFabIconTintExpanded( @ColorInt int color ) {
        this.fabIconTintExpanded = color;
        if( mainFab != null && isOpen ) {
            mainFab.setImageTintList( ColorStateList.valueOf( color ));
        }
    }

    /**
     * Set main FAB icon tint for collapsed state
     */
    public void setFabIconTintCollapsed( @ColorInt int color ) {
        this.fabIconTintCollapsed = color;
        if( mainFab != null && !isOpen ) {
            mainFab.setImageTintList( ColorStateList.valueOf( color ));
        }
    }

    /**
     * Set collapsed state icon
     */
    public void setCollapsedIcon( @DrawableRes int iconResId ) {
        this.collapsedIconResId = iconResId;
        if( !isOpen && mainFab != null ) {
            mainFab.setImageDrawable( AppCompatResources.getDrawable( getContext(), iconResId ));
        }
    }

    /**
     * Set expanded state icon
     */
    public void setExpandedIcon( @DrawableRes int iconResId ) {
        this.expandedIconResId = iconResId;
        if( isOpen && mainFab != null ) {
            mainFab.setImageDrawable( AppCompatResources.getDrawable( getContext(), iconResId ));
        }
    }
}
