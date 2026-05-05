package ua.cv.westward.blocker.ui.component;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import ua.cv.westward.blocker.R;

public class FabMenu extends FrameLayout {
    private FloatingActionButton mainFab;
    private MaterialButton fab1;
    private MaterialButton fab2;
    private MaterialButton fab3;
    private MaterialButton[] menuButtons;
    private boolean isOpen = false;

    public FabMenu(Context context) {
        super(context);
        init(context);
    }

    public FabMenu(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public FabMenu(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        LayoutInflater.from(context).inflate(R.layout.fab_menu, this, true);
        mainFab = findViewById(R.id.fab_main);
        fab1 = findViewById(R.id.fab_1);
        fab2 = findViewById(R.id.fab_2);
        fab3 = findViewById(R.id.fab_3);
        menuButtons = new MaterialButton[]{fab1, fab2, fab3};
        setMenu(false);
        mainFab.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleMenu();
            }
        });
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private void applyCollapsedFabStyle() {
        // In collapsed state FAB is bigger
        mainFab.setCustomSize((int) dpToPx(64f));
    }

    private void applyExpandedFabStyle() {
        mainFab.setCustomSize((int) dpToPx(56f));
    }

    private void toggleMenu() {
        setMenu(!isOpen);
    }

    private void setMenu(boolean open) {
        isOpen = open;
        long animationDuration = 300;
        long staggerDelay = 50;

        if (open) {
            // Apply expanded FAB style
            applyExpandedFabStyle();

            // Show all menu buttons and animate them
            for (int i = 0; i < menuButtons.length; i++) {
                MaterialButton button = menuButtons[i];
                button.setVisibility(View.VISIBLE);
                button.animate()
                    .setStartDelay(staggerDelay * i)
                    .setDuration(animationDuration)
                    .translationY(0)
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setInterpolator(new OvershootInterpolator())
                    .start();
                button.setClickable(true);
            }
        } else {
            // Apply collapsed FAB style
            applyCollapsedFabStyle();

            // Instantly hide menu buttons without animation
            for (MaterialButton button : menuButtons) {
                button.setVisibility(View.INVISIBLE);
                button.setTranslationY(0);
                button.setAlpha(0f);
                button.setScaleX(1f);
                button.setScaleY(1f);
                button.setClickable(false);
            }
        }
    }

    public void setMenuItemClickListener(int index, OnClickListener listener) {
        switch (index) {
            case 1:
                fab1.setOnClickListener(listener);
                break;
            case 2:
                fab2.setOnClickListener(listener);
                break;
            case 3:
                fab3.setOnClickListener(listener);
                break;
        }
    }
}
