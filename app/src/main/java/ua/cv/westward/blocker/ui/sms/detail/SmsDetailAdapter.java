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
import ua.cv.westward.blocker.ui.sms.DisplayItem;
import ua.cv.westward.blocker.utils.DateUtils;

public class SmsDetailAdapter extends ListAdapter<DisplayItem, RecyclerView.ViewHolder> {

    /* ---- HeaderViewHolder ---- */

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final SmsSectionHeaderBinding binding;

        HeaderViewHolder( @NonNull SmsSectionHeaderBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull DisplayItem.Header header ) {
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

        void bind( @NonNull DisplayItem.Sms item ) {
            binding.itemLayout.updateAppearance( item.position );
            binding.smsDateTime.setText( DateUtils.formatDateTime( item.entity.timestamp ) );
            binding.smsBody.setText( item.entity.body );
            binding.cardView.setAlpha( item.entity.isUnread ? 1f : 0.75f );
        }
    }

    /* ---- Adapter ---- */

    private static final DiffUtil.ItemCallback<DisplayItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull DisplayItem a, @NonNull DisplayItem b ) {
            if( a.getItemType() != b.getItemType() ) return false;
            if( a instanceof DisplayItem.Header ) {
                return a.getLabel().equals( b.getLabel() );
            } else {
                return ((DisplayItem.Sms) a).entity.id == ((DisplayItem.Sms) b).entity.id;
            }
        }

        @Override
        public boolean areContentsTheSame( @NonNull DisplayItem a, @NonNull DisplayItem b ) {
            if( a instanceof DisplayItem.Header ) {
                return a.getLabel().equals( b.getLabel() );
            }
            DisplayItem.Sms ia = (DisplayItem.Sms) a;
            DisplayItem.Sms ib = (DisplayItem.Sms) b;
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
        if( viewType == DisplayItem.TYPE_HEADER ) {
            return new HeaderViewHolder( SmsSectionHeaderBinding.inflate( layoutInflater, parent, false ) );
        } else {
            return new SmsViewHolder( SmsDetailItemBinding.inflate( layoutInflater, parent, false ) );
        }
    }

    @Override
    public void onBindViewHolder( @NonNull RecyclerView.ViewHolder holder, int position ) {
        DisplayItem item = getItem( position );
        if( holder instanceof HeaderViewHolder ) {
            ((HeaderViewHolder) holder).bind( (DisplayItem.Header) item );
        } else if( holder instanceof SmsViewHolder ) {
            ((SmsViewHolder) holder).bind( (DisplayItem.Sms) item );
        }
    }
}
