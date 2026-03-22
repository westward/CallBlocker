package ua.cv.westward.smscallblocker.ui.calllog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.listitem.ListItemViewHolder;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.ItemCallLogBinding;
import ua.cv.westward.smscallblocker.databinding.ItemCallLogHeaderBinding;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class CallLogAdapter extends ListAdapter<CallLogListItem, RecyclerView.ViewHolder> {

    /* OnCallActionListener */

    public interface OnCallActionListener {
        void onDelete( CallLogEntity entry );
        void onBlock( CallLogEntity entry );
    }

    /* ---- DateHeaderViewHolder ---- */

    static class DateHeaderViewHolder extends RecyclerView.ViewHolder {

        private final ItemCallLogHeaderBinding binding;

        DateHeaderViewHolder( @NonNull ItemCallLogHeaderBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( CallLogListItem.DateHeader header ) {
            binding.headerDateText.setText( header.dateLabel );
        }
    }

    /* ---- CallLogViewHolder ---- */

    public class CallLogViewHolder extends ListItemViewHolder {

        private final ItemCallLogBinding binding;

        CallLogViewHolder( @NonNull ItemCallLogBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull CallLogEntity entry ) {
            super.bind( entry.indexInSection, entry.sectionCount );
            binding.callNumberText.setText( entry.getPhoneNumber() );
            binding.callDateTimeText.setText( DateUtils.formatTime( entry.getTimestamp() ) );
            binding.callDurationText.setText( DateUtils.formatDuration( entry.getDuration() ) );

            switch ( entry.getCallType() ) {
                case CallLogEntity.TYPE_INCOMING:
                    binding.callTypeText.setText( R.string.call_type_incoming );
                    binding.callTypeIcon.setImageResource( R.drawable.ic_call_incoming );
                    binding.callTypeIcon.setColorFilter( colorIncoming );
                    binding.callTypeText.setTextColor( colorIncoming );
                    break;
                case CallLogEntity.TYPE_OUTGOING:
                    binding.callTypeText.setText( R.string.call_type_outgoing );
                    binding.callTypeIcon.setImageResource( R.drawable.ic_call_outgoing );
                    binding.callTypeIcon.setColorFilter( colorOutgoing );
                    binding.callTypeText.setTextColor( colorOutgoing );
                    break;
                case CallLogEntity.TYPE_MISSED:
                    binding.callTypeText.setText( R.string.call_type_missed );
                    binding.callTypeIcon.setImageResource( R.drawable.ic_call_missed );
                    binding.callTypeIcon.setColorFilter( colorMissed );
                    binding.callTypeText.setTextColor( colorMissed );
                    break;
                case CallLogEntity.TYPE_BLOCKED:
                    binding.callTypeText.setText( R.string.call_type_blocked );
                    binding.callTypeIcon.setImageResource( R.drawable.ic_block );
                    binding.callTypeIcon.setColorFilter( colorBlocked );
                    binding.callTypeText.setTextColor( colorBlocked );
                    break;
            }

            binding.callBlockBtn.setOnClickListener( v -> listener.onBlock( entry ) );
            binding.callDeleteBtn.setOnClickListener( v -> listener.onDelete( entry ) );
        }
    }

    /* ---- Adapter fields & constructor ---- */

    private final LayoutInflater layoutInflater;
    private final OnCallActionListener listener;

    final int colorIncoming;
    final int colorOutgoing;
    final int colorMissed;
    final int colorBlocked;

    private static final DiffUtil.ItemCallback<CallLogListItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<CallLogListItem>() {

        @Override
        public boolean areItemsTheSame( @NonNull CallLogListItem a, @NonNull CallLogListItem b ) {
            if ( a.getItemType() != b.getItemType() ) return false;
            if ( a instanceof CallLogListItem.DateHeader ) {
                return ( (CallLogListItem.DateHeader) a ).dateLabel
                        .equals( ( (CallLogListItem.DateHeader) b ).dateLabel );
            }
            return ( (CallLogListItem.CallItem) a ).entity.getId()
                    == ( (CallLogListItem.CallItem) b ).entity.getId();
        }

        @Override
        public boolean areContentsTheSame( @NonNull CallLogListItem a, @NonNull CallLogListItem b ) {
            if ( a instanceof CallLogListItem.DateHeader ) {
                return ( (CallLogListItem.DateHeader) a ).dateLabel
                        .equals( ( (CallLogListItem.DateHeader) b ).dateLabel );
            }
            CallLogEntity ea = ( (CallLogListItem.CallItem) a ).entity;
            CallLogEntity eb = ( (CallLogListItem.CallItem) b ).entity;
            return ea.getPhoneNumber().equals( eb.getPhoneNumber() )
                    && ea.getTimestamp() == eb.getTimestamp()
                    && ea.getCallType()  == eb.getCallType()
                    && ea.indexInSection == eb.indexInSection
                    && ea.sectionCount   == eb.sectionCount;
        }
    };

    public CallLogAdapter( @NonNull Context context, OnCallActionListener listener ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
        this.listener       = listener;
        this.colorIncoming  = ContextCompat.getColor( context, R.color.color_incoming );
        this.colorOutgoing  = ContextCompat.getColor( context, R.color.color_outgoing );
        this.colorMissed    = ContextCompat.getColor( context, R.color.color_missed );
        this.colorBlocked   = ContextCompat.getColor( context, R.color.color_blocked );
    }

    @Override
    public int getItemViewType( int position ) {
        return getItem( position ).getItemType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        if ( viewType == CallLogListItem.TYPE_HEADER ) {
            return new DateHeaderViewHolder(
                    ItemCallLogHeaderBinding.inflate( layoutInflater, parent, false ) );
        }
        return new CallLogViewHolder(
                ItemCallLogBinding.inflate( layoutInflater, parent, false ) );
    }

    @Override
    public void onBindViewHolder( @NonNull RecyclerView.ViewHolder holder, int position ) {
        CallLogListItem item = getItem( position );
        if ( holder instanceof DateHeaderViewHolder ) {
            ( (DateHeaderViewHolder) holder ).bind( (CallLogListItem.DateHeader) item );
        } else {
            ( (CallLogViewHolder) holder ).bind( ( (CallLogListItem.CallItem) item ).entity );
        }
    }
}
