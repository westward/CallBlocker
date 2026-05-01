package ua.cv.westward.blocker.ui.sms.detail;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import ua.cv.westward.blocker.databinding.SmsDetailItemBinding;
import ua.cv.westward.blocker.databinding.SmsSectionHeaderBinding;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.utils.DateUtils;

public class SmsDetailAdapter extends ListAdapter<SmsDisplayItem, RecyclerView.ViewHolder> {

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
    public static class SmsViewHolder extends RecyclerView.ViewHolder {
        private final SmsDetailItemBinding binding;

        SmsViewHolder( @NonNull SmsDetailItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull SmsDisplayItem.Sms item ) {
            binding.itemLayout.updateAppearance( item.position );
            binding.smsDateTime.setText( DateUtils.formatDateTime( item.entity.timestamp ) );
            binding.smsBody.setText( item.entity.body );
            binding.cardView.setAlpha( item.entity.isUnread ? 1f : 0.75f );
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

    public SmsDetailAdapter( @NonNull Context context ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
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
            return new SmsViewHolder( SmsDetailItemBinding.inflate( layoutInflater, parent, false ) );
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
}
