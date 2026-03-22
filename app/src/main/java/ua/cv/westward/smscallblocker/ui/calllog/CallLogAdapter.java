package ua.cv.westward.smscallblocker.ui.calllog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;

import com.google.android.material.listitem.ListItemViewHolder;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.ItemCallLogBinding;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class CallLogAdapter extends ListAdapter<CallLogEntity, CallLogAdapter.CallLogViewHolder> {

    /* OnCallActionListener */

    public interface OnCallActionListener {
        void onDelete( CallLogEntity entry );
        void onBlock( CallLogEntity entry );
    }

    /* class CallLogViewHolder */

    public class CallLogViewHolder extends ListItemViewHolder {

        private final ItemCallLogBinding binding;

        CallLogViewHolder( @NonNull ItemCallLogBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull CallLogEntity entry, int position, int count ) {
            super.bind( position, count );
            binding.callNumberText.setText( entry.getPhoneNumber() );
            binding.callDateTimeText.setText( DateUtils.formatDateTime( entry.getTimestamp() ));
            binding.callDurationText.setText( DateUtils.formatDuration( entry.getDuration() ));

            switch( entry.getCallType() ) {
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

    /* CallLogAdapter */

    private final LayoutInflater layoutInflater;
    private final OnCallActionListener listener;

    final int colorIncoming;
    final int colorOutgoing;
    final int colorMissed;
    final int colorBlocked;

    private static final DiffUtil.ItemCallback<CallLogEntity> DIFF_CALLBACK = new DiffUtil.ItemCallback<CallLogEntity>() {
        @Override
        public boolean areItemsTheSame( @NonNull CallLogEntity a, @NonNull CallLogEntity b ) {
            return a.getId() == b.getId();
        }

        @Override
        public boolean areContentsTheSame( @NonNull CallLogEntity a, @NonNull CallLogEntity b ) {
            return a.getPhoneNumber().equals( b.getPhoneNumber() )
                && a.getTimestamp() == b.getTimestamp()
                && a.getCallType() == b.getCallType();
        }
    };

    public CallLogAdapter( @NonNull Context context, OnCallActionListener listener ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
        this.listener = listener;
        this.colorIncoming = ContextCompat.getColor( context, R.color.color_incoming );
        this.colorOutgoing = ContextCompat.getColor( context, R.color.color_outgoing );
        this.colorMissed   = ContextCompat.getColor( context, R.color.color_missed );
        this.colorBlocked  = ContextCompat.getColor( context, R.color.color_blocked );
    }

    @NonNull
    @Override
    public CallLogViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        final ItemCallLogBinding binding = ItemCallLogBinding.inflate( layoutInflater, parent, false );
        return new CallLogViewHolder( binding );
    }

    @Override
    public void onBindViewHolder( @NonNull CallLogViewHolder holder, int position ) {
        holder.bind( getItem( position ), position, getItemCount() );
    }
}
