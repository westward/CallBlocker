package ua.cv.westward.blocker.ui.component;

import static com.google.android.material.R.attr.colorErrorContainer;
import static com.google.android.material.R.attr.colorOnSurfaceVariant;
import static com.google.android.material.R.attr.colorTertiaryContainer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.color.MaterialColors;

import java.util.Collections;
import java.util.List;

import ua.cv.westward.blocker.model.stats.BarChartEntry;
import ua.cv.westward.blocker.utils.Utils;

/**
 * A lightweight bar-chart View for the Stats screen.
 * Draws two bars per time bucket (blocked = errorContainer, passed = tertiaryContainer).
 * Empty buckets are skipped — only days/hours with actual events appear.
 * No external charting library required.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
public class BlockStatsBarChart extends View {

    // Layout constants (dp)
    private static final int BAR_GROUP_GAP_DP  = 6;   // gap between groups
    private static final int BAR_PAIR_GAP_DP   = 2;   // gap between blocked/passed in the same group
    private static final int LABEL_HEIGHT_DP   = 18;  // space reserved at the bottom for labels
    private static final int MIN_BAR_HEIGHT_DP = 2;   // min visible height for a non-zero bar

    private List<BarChartEntry> entries = Collections.emptyList();

    private final Paint blockedPaint  = new Paint( Paint.ANTI_ALIAS_FLAG );
    private final Paint passedPaint   = new Paint( Paint.ANTI_ALIAS_FLAG );
    private final Paint labelPaint    = new Paint( Paint.ANTI_ALIAS_FLAG );
    private final RectF rect          = new RectF();

    private float groupGap;
    private float pairGap;
    private float labelHeight;
    private float minBarHeight;

    public BlockStatsBarChart( @NonNull Context context ) {
        super( context );
        init( context );
    }

    public BlockStatsBarChart( @NonNull Context context, @Nullable AttributeSet attrs ) {
        super( context, attrs );
        init( context );
    }

    public BlockStatsBarChart( @NonNull Context context, @Nullable AttributeSet attrs, int defStyle ) {
        super( context, attrs, defStyle );
        init( context );
    }

    private void init( @NonNull Context context ) {
        groupGap     = Utils.dpToPx( context, BAR_GROUP_GAP_DP );
        pairGap      = Utils.dpToPx( context, BAR_PAIR_GAP_DP );
        labelHeight  = Utils.dpToPx( context, LABEL_HEIGHT_DP );
        minBarHeight = Utils.dpToPx( context, MIN_BAR_HEIGHT_DP );

        blockedPaint.setColor( MaterialColors.getColor( context, colorErrorContainer, 0 ));
        passedPaint.setColor( MaterialColors.getColor( context, colorTertiaryContainer, 0 ));

        labelPaint.setColor( MaterialColors.getColor( context, colorOnSurfaceVariant, 0 ));
        labelPaint.setTextSize( Utils.dpToPx( context, 10 ));
        labelPaint.setTextAlign( Paint.Align.CENTER );
    }

    /** Refreshes the chart with a new data set. Skips entries where both values are 0. */
    public void setEntries( @NonNull List<BarChartEntry> entries ) {
        this.entries = entries;
        invalidate();
    }

    @Override
    protected void onDraw( @NonNull Canvas canvas ) {
        super.onDraw( canvas );
        if( entries.isEmpty() ) return;

        final float chartWidth  = getWidth();
        final float chartHeight = getHeight() - labelHeight;
        final int   n           = entries.size();

        // Total horizontal space per group
        final float groupWidth = ( chartWidth - groupGap * (n + 1) ) / n;
        final float barWidth   = ( groupWidth - pairGap ) / 2f;

        // Max count across all entries (to scale bar heights)
        int maxVal = 1;
        for( BarChartEntry e : entries ) {
            maxVal = Math.max( maxVal, e.getBlocked() + e.getPassed() );
        }

        final float cornerRadius = Utils.dpToPx( getContext(), 2 );

        for( int i = 0; i < n; i++ ) {
            final BarChartEntry entry  = entries.get( i );
            final float         left   = groupGap + i * ( groupWidth + groupGap );

            // ---- Blocked bar (left of pair) ----
            final float blockedFrac   = entry.getBlocked() / (float) maxVal;
            final float blockedBarH   = Math.max( entry.getBlocked() > 0 ? minBarHeight : 0,
                                                   blockedFrac * chartHeight );
            rect.set( left,
                      chartHeight - blockedBarH,
                      left + barWidth,
                      chartHeight );
            canvas.drawRoundRect( rect, cornerRadius, cornerRadius, blockedPaint );

            // ---- Passed bar (right of pair) ----
            final float passedFrac    = entry.getPassed() / (float) maxVal;
            final float passedBarH    = Math.max( entry.getPassed() > 0 ? minBarHeight : 0,
                                                   passedFrac * chartHeight );
            final float passedLeft    = left + barWidth + pairGap;
            rect.set( passedLeft,
                      chartHeight - passedBarH,
                      passedLeft + barWidth,
                      chartHeight );
            canvas.drawRoundRect( rect, cornerRadius, cornerRadius, passedPaint );

            // ---- Label ----
            canvas.drawText( entry.getLabel(),
                             left + groupWidth / 2f,
                             chartHeight + labelHeight * 0.8f,
                             labelPaint );
        }
    }
}


