package ua.cv.westward.blocker.ui.sms.detail;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ClickableSpan;
import android.text.style.URLSpan;
import android.text.util.Linkify;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StyleRes;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.SmsDetailItemBinding;
import ua.cv.westward.blocker.databinding.SmsSectionHeaderBinding;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;

public class SmsDetailAdapter extends ListAdapter<SmsDisplayItem, RecyclerView.ViewHolder> {

    public interface OnSmsActionListener {
        void onCopyText( @NonNull SmsEntity entity );

        void onShare( @NonNull SmsEntity entity );

        void onDelete( @NonNull SmsEntity entity );

        void onOpenLink( @NonNull String url );
    }

    /* ---- SmsLinkSpan ---- */

    /**
     * Replaces the {@link URLSpan} that {@link Linkify} inserts. A URLSpan fires ACTION_VIEW
     * straight from its onClick, which would let an accessibility service open a link
     * without the confirmation dialog. Routing both the touch path and the accessibility
     * path through this span keeps the dialog unskippable.
     */
    static class SmsLinkSpan extends ClickableSpan {
        private final String url;
        private final OnSmsActionListener listener;

        SmsLinkSpan( @NonNull String url, @Nullable OnSmsActionListener listener ) {
            this.url = url;
            this.listener = listener;
        }

        @Override
        public void onClick( @NonNull View widget ) {
            if( listener != null ) listener.onOpenLink( url );
        }
    }

    /* ---- HeaderViewHolder ---- */

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final SmsSectionHeaderBinding binding;

        HeaderViewHolder( @NonNull SmsSectionHeaderBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull SmsDisplayItem.Header header ) {
            binding.headerTitleText.setText( header.title );
        }
    }

    /* ---- SmsViewHolder ---- */

    public class SmsViewHolder extends RecyclerView.ViewHolder {
        private final SmsDetailItemBinding binding;

        public SmsViewHolder( @NonNull SmsDetailItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;

            // Taps on the card padding, outside the text. The root is not focusable, so a
            // plain click listener works here.
            binding.getRoot().setOnClickListener( this::showPopupMenu );
            attachBodyTouchHandler();
        }

        /**
         * Taps on the message text itself.
         * <p>
         * {@code sms_body} is {@code textIsSelectable}, hence focusableInTouchMode, and
         * {@link View#onTouchEvent} swallows the click on whichever gesture takes focus —
         * so an OnClickListener here would only fire on the second tap, and again after
         * every switch to another card. A GestureDetector sees the raw touch stream and is
         * not subject to that.
         */
        @SuppressLint("ClickableViewAccessibility")   // the listener returns false: the
        // TextView's own touch handling, and with it accessibility, is left intact
        private void attachBodyTouchHandler() {
            final GestureDetector detector = new GestureDetector(
                binding.smsBody.getContext(),
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDown( @NonNull MotionEvent e ) {
                        return true;   // without this onSingleTapUp is never delivered
                    }

                    @Override
                    public boolean onSingleTapUp( @NonNull MotionEvent e ) {
                        onBodyTap( e );
                        return true;
                    }
                });

            binding.smsBody.setOnTouchListener(( v, event ) -> {
                detector.onTouchEvent( event );
                return false;   // keep focus, long-press and the selection handles working
            });
        }

        private void onBodyTap( @NonNull MotionEvent e ) {
            // While text is selected, a tap should dismiss the selection, not open a menu.
            if( binding.smsBody.hasSelection() ) return;

            final SmsLinkSpan span = findLinkAt( binding.smsBody, e );
            if( span != null ) {
                span.onClick( binding.smsBody );
            } else {
                showPopupMenu( binding.getRoot() );
            }
        }

        /**
         * Returns the body with web URLs marked as {@link SmsLinkSpan}s.
         * <p>
         * Uses the {@link android.text.Spannable} overload deliberately:
         * {@code Linkify.addLinks(TextView, int)} installs a LinkMovementMethod, which
         * fights textIsSelectable and would open links directly, bypassing the
         * confirmation dialog.
         */
        @NonNull
        private CharSequence linkify( @NonNull String body ) {
            final SpannableString text = new SpannableString( body );
            if( !Linkify.addLinks( text, Linkify.WEB_URLS )) return text;

            for( URLSpan span : text.getSpans( 0, text.length(), URLSpan.class )) {
                final int start = text.getSpanStart( span );
                final int end = text.getSpanEnd( span );
                final int flags = text.getSpanFlags( span );
                text.removeSpan( span );
                text.setSpan( new SmsLinkSpan( span.getURL(), actionListener ), start, end, flags );
            }
            return text;
        }

        void bind( @NonNull SmsDisplayItem.Sms item ) {
            binding.smsBody.setText( linkify( item.entity.body ));
            // Use cached text appearance resource ID based on unread status
            @StyleRes int textAppearanceResId = item.entity.isUnread
                ? textAppearanceEmphasized
                : textAppearanceNormal;
            TextViewCompat.setTextAppearance( binding.smsBody, textAppearanceResId );
        }

        private void showPopupMenu( View v ) {
            final int position = getBindingAdapterPosition();
            if( position == RecyclerView.NO_POSITION ) return;
            if( position >= SmsDetailAdapter.this.getItemCount() ) return;

            final SmsDisplayItem item = SmsDetailAdapter.this.getCurrentList().get( position );
            if( !(item instanceof SmsDisplayItem.Sms) ) return;
            final SmsDisplayItem.Sms smsItem = (SmsDisplayItem.Sms) item;

            // Use the root view as anchor to ensure the popup is positioned relative to the whole item
            final View anchor = binding.getRoot();
            final PopupMenu popup = new PopupMenu( anchor.getContext(), anchor );
            popup.getMenuInflater().inflate( R.menu.menu_sms_context, popup.getMenu() );
            popup.setOnMenuItemClickListener(menuItem -> {
                handlePopupAction( menuItem.getItemId(), smsItem );
                return true;
            });
            popup.show();
        }
    }

    /* ---- Adapter ---- */

    private static final DiffUtil.ItemCallback<SmsDisplayItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull SmsDisplayItem a, @NonNull SmsDisplayItem b ) {
            if( a.getItemType() != b.getItemType() ) return false;
            if( a instanceof SmsDisplayItem.Header ) {
                return a.getLabel().equals( b.getLabel() );
            } else {
                return ((SmsDisplayItem.Sms) a).entity.id == ((SmsDisplayItem.Sms) b).entity.id;
            }
        }

        @Override
        public boolean areContentsTheSame( @NonNull SmsDisplayItem a, @NonNull SmsDisplayItem b ) {
            if( a instanceof SmsDisplayItem.Header ) {
                return a.getLabel().equals( b.getLabel() );
            }
            SmsDisplayItem.Sms ia = (SmsDisplayItem.Sms) a;
            SmsDisplayItem.Sms ib = (SmsDisplayItem.Sms) b;
            return ia.entity.body.equals( ib.entity.body )
                && ia.entity.timestamp == ib.entity.timestamp
                && ia.entity.isUnread == ib.entity.isUnread
                && ia.position == ib.position;
        }
    };

    private final LayoutInflater layoutInflater;
    private final OnSmsActionListener actionListener;
    private @StyleRes int textAppearanceEmphasized = -1;
    private @StyleRes int textAppearanceNormal = -1;

    public SmsDetailAdapter( @NonNull Context context, OnSmsActionListener actionListener ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
        this.actionListener = actionListener;

        // Cache text appearance resource IDs upfront
        this.textAppearanceEmphasized = resolveTextAppearanceAttr( context,
            com.google.android.material.R.attr.textAppearanceBodyMediumEmphasized );
        this.textAppearanceNormal = resolveTextAppearanceAttr( context,
            com.google.android.material.R.attr.textAppearanceBodyMedium );
    }

    @Override
    public int getItemViewType( int position ) {
        return getItem( position ).getItemType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        if( viewType == SmsDisplayItem.TYPE_HEADER ) {
            return new HeaderViewHolder( SmsSectionHeaderBinding.inflate( layoutInflater, parent, false ) );
        } else {
            return new SmsViewHolder( SmsDetailItemBinding.inflate( layoutInflater, parent, false ));
        }
    }

    @Override
    public void onBindViewHolder( @NonNull RecyclerView.ViewHolder holder, int position ) {
        SmsDisplayItem item = getItem( position );
        if( holder instanceof HeaderViewHolder ) {
            ((HeaderViewHolder) holder).bind( (SmsDisplayItem.Header) item );
        } else if( holder instanceof SmsViewHolder ) {
            ((SmsViewHolder) holder).bind( (SmsDisplayItem.Sms) item );
        }
    }

    private void handlePopupAction( int actionId, @NonNull SmsDisplayItem.Sms item ) {
        if( actionListener == null ) return;

        if( actionId == R.id.menu_copy ) {
            actionListener.onCopyText( item.entity );
        }
        else if( actionId == R.id.menu_share ) {
            actionListener.onShare( item.entity );
        }
        else if( actionId == R.id.menu_delete ) {
            actionListener.onDelete( item.entity );
        }
    }

    /**
     * Returns the link span under the touch point, or null when the tap missed every link.
     */
    @Nullable
    static SmsLinkSpan findLinkAt( @NonNull TextView tv, @NonNull MotionEvent e ) {
        if( !(tv.getText() instanceof Spanned) ) return null;
        final Layout layout = tv.getLayout();
        if( layout == null ) return null;

        final float x = e.getX() - tv.getTotalPaddingLeft() + tv.getScrollX();
        final float y = e.getY() - tv.getTotalPaddingTop() + tv.getScrollY();

        final int line = layout.getLineForVertical( (int) y );
        // getOffsetForHorizontal() clamps to the line, so without this bounds check a tap in
        // the blank space right of a line that ends in a link would open that link.
        if( x < layout.getLineLeft( line ) || x > layout.getLineRight( line )) return null;

        final int offset = layout.getOffsetForHorizontal( line, x );
        final SmsLinkSpan[] spans = ((Spanned) tv.getText())
            .getSpans( offset, offset, SmsLinkSpan.class );
        return spans.length > 0 ? spans[0] : null;
    }

    /**
     * Resolve a text appearance attribute from the context's theme.
     * @param attrResId The attribute resource ID to resolve
     * @return The resolved style resource ID, or -1 if not found
     */
    private static @StyleRes int resolveTextAppearanceAttr( @NonNull Context context, int attrResId ) {
        final TypedValue typedValue = new TypedValue();
        if( context.getTheme().resolveAttribute( attrResId, typedValue, true )) {
            return typedValue.resourceId;
        }
        return -1;
    }
}
