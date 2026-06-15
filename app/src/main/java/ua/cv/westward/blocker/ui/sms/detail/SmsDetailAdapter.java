package ua.cv.westward.blocker.ui.sms.detail;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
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

            binding.getRoot().setOnClickListener( this::showPopupMenu );
            binding.smsBody.setOnClickListener( this::showPopupMenu );
        }

        void bind( @NonNull SmsDisplayItem.Sms item ) {
            binding.smsBody.setText( item.entity.body );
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
