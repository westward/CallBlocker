package ua.cv.westward.smscallblocker.ui.calllog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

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

    public static class CallLogViewHolder extends RecyclerView.ViewHolder {

        private final ItemCallLogBinding binding;

        CallLogViewHolder( @NonNull ItemCallLogBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( CallLogEntity entry, OnCallActionListener listener ) {
            Context ctx = itemView.getContext();
            binding.callNumberText.setText( entry.getPhoneNumber() );
            binding.callDateTimeText.setText( DateUtils.formatDateTime( entry.getTimestamp() ) );
            binding.callDurationText.setText( DateUtils.formatDuration( entry.getDuration() ) );

            switch( entry.getCallType() ) {
                case CallLogEntity.TYPE_INCOMING:
                    binding.callTypeText.setText( R.string.call_type_incoming );
                    binding.callTypeIcon.setImageResource( R.drawable.ic_call_incoming );
                    binding.callTypeIcon.setColorFilter( ContextCompat.getColor( ctx, R.color.color_incoming ) );
                    binding.callTypeText.setTextColor( ContextCompat.getColor( ctx, R.color.color_incoming ) );
                    break;
                case CallLogEntity.TYPE_OUTGOING:
                    binding.callTypeText.setText( R.string.call_type_outgoing );
                    binding.callTypeIcon.setImageResource( R.drawable.ic_call_outgoing );
                    binding.callTypeIcon.setColorFilter( ContextCompat.getColor( ctx, R.color.color_outgoing ) );
                    binding.callTypeText.setTextColor( ContextCompat.getColor( ctx, R.color.color_outgoing ) );
                    break;
                case CallLogEntity.TYPE_MISSED:
                    binding.callTypeText.setText( R.string.call_type_missed );
                    binding.callTypeIcon.setImageResource( R.drawable.ic_call_missed );
                    binding.callTypeIcon.setColorFilter( ContextCompat.getColor( ctx, R.color.color_missed ) );
                    binding.callTypeText.setTextColor( ContextCompat.getColor( ctx, R.color.color_missed ) );
                    break;
                case CallLogEntity.TYPE_BLOCKED:
                    binding.callTypeText.setText( R.string.call_type_blocked );
                    binding.callTypeIcon.setImageResource( R.drawable.ic_block );
                    binding.callTypeIcon.setColorFilter( ContextCompat.getColor( ctx, R.color.color_blocked ) );
                    binding.callTypeText.setTextColor( ContextCompat.getColor( ctx, R.color.color_blocked ) );
                    break;
            }

            binding.callBlockBtn.setOnClickListener( v -> listener.onBlock( entry ) );
            binding.callDeleteBtn.setOnClickListener( v -> listener.onDelete( entry ) );
        }
    }

    /* CallLogAdapter */

    private final LayoutInflater layoutInflater;
    private final OnCallActionListener listener;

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
    }

    @NonNull
    @Override
    public CallLogViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        final ItemCallLogBinding binding = ItemCallLogBinding.inflate( layoutInflater, parent, false );
        return new CallLogViewHolder( binding );
    }

    @Override
    public void onBindViewHolder( @NonNull CallLogViewHolder holder, int position ) {
        holder.bind( getItem( position ), listener );
    }
}
