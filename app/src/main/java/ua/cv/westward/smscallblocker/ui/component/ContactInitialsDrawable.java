package ua.cv.westward.smscallblocker.ui.component;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A {@link Drawable} that paints a filled circle with a fixed background color and draws
 * the contact's initials (1–2 letters) centred in white.
 * <p>
 * Initials are extracted from entity's display name via extractInitials(String):
 * first letter of the first token plus first letter of the
 * last token when there are two or more whitespace-separated tokens; the first letter only for a
 * single-token name; "#" for a null or blank name.
 * <p>
 * Text size scales automatically with the drawable bounds (40 % of the radius), so the same
 * instance renders correctly at any size.
 */
public class ContactInitialsDrawable extends Drawable {

    private final Paint circlePaint;
    private final Paint textPaint;
    private final String initials;

    /**
     * @param textColor       ARGB text color for the initials.
     * @param backgroundColor ARGB background fill color for the circle.
     * @param initials        1–2 upper-case characters to display; use {@link #extractInitials}.
     */
    public ContactInitialsDrawable( int textColor, int backgroundColor, @NonNull String initials ) {
        this.initials = initials;

        circlePaint = new Paint( Paint.ANTI_ALIAS_FLAG );
        circlePaint.setColor( backgroundColor );
        circlePaint.setStyle( Paint.Style.FILL );

        textPaint = new Paint( Paint.ANTI_ALIAS_FLAG );
        textPaint.setColor( textColor );
        textPaint.setTextAlign( Paint.Align.CENTER );
        textPaint.setFakeBoldText( true );
    }

    /**
     * Extracts 1–2 initials from a contact display name.
     *
     * <ul>
     *   <li>{@code "John Doe"}  → {@code "JD"}</li>
     *   <li>{@code "Madonna"}   → {@code "M"}</li>
     *   <li>{@code null} / {@code ""} → {@code "#"}</li>
     * </ul>
     *
     * @param name The contact's full display name (may be null or blank).
     * @return Upper-cased initials string, never null.
     */
    @NonNull
    public static String extractInitials(@Nullable String name) {
        if (name == null || name.trim().isEmpty()) {
            return "#";
        }
        final String[] tokens = name.trim().split("\\s+");
        if (tokens.length >= 2) {
            return String.valueOf(Character.toUpperCase(tokens[0].charAt(0)))
                + Character.toUpperCase(tokens[tokens.length - 1].charAt(0));
        }
        return String.valueOf(Character.toUpperCase(tokens[0].charAt(0)));
    }

    // ── Drawable ──────────────────────────────────────────────────────────────

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect bounds = getBounds();
        final float cx = bounds.exactCenterX();
        final float cy = bounds.exactCenterY();
        final float radius = Math.min(bounds.width(), bounds.height()) / 2f;

        canvas.drawCircle(cx, cy, radius, circlePaint);

        // Scale text to 40 % of the radius so it fits comfortably inside the circle
        // regardless of whether 1 or 2 letters are shown.
        textPaint.setTextSize(radius * 0.8f);
        final Paint.FontMetrics fm = textPaint.getFontMetrics();
        // Offset y so the glyphs are optically centred (not just the baseline)
        final float textY = cy - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(initials, cx, textY, textPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        circlePaint.setAlpha(alpha);
        textPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        circlePaint.setColorFilter(colorFilter);
        textPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
