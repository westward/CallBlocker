package ua.cv.westward.smscallblocker.ui.calllog;

import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemViewHolder;
import com.google.android.material.listitem.RevealableListItem;
import com.google.android.material.listitem.SwipeableListItem;

import org.apache.commons.lang3.Strings;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.ItemCallLogBinding;
import ua.cv.westward.smscallblocker.databinding.ItemCallLogHeaderBinding;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class CallLogAdapter extends ListAdapter<CallLogListItem, RecyclerView.ViewHolder> {

    /* OnCallActionListener */

    public interface OnCallActionListener {
        void onBlock( @NonNull CallLogEntity entry );
        void onDelete( @NonNull CallLogEntity entry );
        void onSwipe( @NonNull CallLogEntity entry, @SwipeableListItem.SwipeState int newState );
    }

    /* ---- DateHeaderViewHolder ---- */

    static class DateHeaderViewHolder extends RecyclerView.ViewHolder {

        private final ItemCallLogHeaderBinding binding;

        DateHeaderViewHolder( @NonNull ItemCallLogHeaderBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull CallLogListItem.DateHeader header ) {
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

            binding.callBlockBtn.setOnClickListener( v -> listener.onBlock( entry ));
            binding.callDeleteBtn.setOnClickListener( v -> listener.onDelete( entry ));
            binding.itemCardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
                @Override
                public void onSwipe( int swipeOffset ) {
                    // no-op
                }

                @Override
                public <T extends View & RevealableListItem> void onSwipeStateChanged( int newState, @NonNull T listItem, int revealGravity ) {
                    if( newState == STATE_CLOSED ) {
                        listener.onSwipe( entry, newState );
                    }
                }
            });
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
            if( a.getItemType() != b.getItemType() ) return false;
            if( a instanceof CallLogListItem.DateHeader ) {
                return a.getLabel().equals( b.getLabel() );
            } else {
                return ( (CallLogListItem.CallItem) a ).entity.getId()
                    == ( (CallLogListItem.CallItem) b ).entity.getId();
            }
        }

        @Override
        public boolean areContentsTheSame( @NonNull CallLogListItem a, @NonNull CallLogListItem b ) {
            if( a instanceof CallLogListItem.DateHeader ) {
                return a.getLabel().equals( b.getLabel() );
            } else {
                final CallLogEntity ea = ( (CallLogListItem.CallItem) a ).entity;
                final CallLogEntity eb = ( (CallLogListItem.CallItem) b ).entity;
                return Strings.CS.equals(  ea.getPhoneNumber(), eb.getPhoneNumber() )
                    && ea.getTimestamp() == eb.getTimestamp()
                    && ea.getCallType()  == eb.getCallType()
                    && ea.indexInSection == eb.indexInSection
                    && ea.sectionCount   == eb.sectionCount;
            }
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
        return viewType == CallLogListItem.TYPE_HEADER
            ? new DateHeaderViewHolder( ItemCallLogHeaderBinding.inflate( layoutInflater, parent, false ))
            : new CallLogViewHolder( ItemCallLogBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull RecyclerView.ViewHolder holder, int position ) {
        final CallLogListItem item = getItem( position );
        if( holder instanceof DateHeaderViewHolder ) {
            ( (DateHeaderViewHolder) holder ).bind( (CallLogListItem.DateHeader) item );
        } else {
            ( (CallLogViewHolder) holder ).bind( ((CallLogListItem.CallItem) item ).entity );
        }
    }
}
