package ua.cv.westward.smscallblocker.ui.calllog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.database.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class CallLogAdapter extends ListAdapter<CallLogEntity, CallLogAdapter.CallLogViewHolder> {

    public interface OnCallActionListener {
        void onDelete( CallLogEntity entry);
        void onBlock( CallLogEntity entry);
    }

    private final OnCallActionListener listener;

    public CallLogAdapter(OnCallActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<CallLogEntity> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<CallLogEntity>() {
                @Override
                public boolean areItemsTheSame( @NonNull CallLogEntity a, @NonNull CallLogEntity b) {
                    return a.getId() == b.getId();
                }
                @Override
                public boolean areContentsTheSame( @NonNull CallLogEntity a, @NonNull CallLogEntity b) {
                    return a.getPhoneNumber().equals(b.getPhoneNumber())
                            && a.getTimestamp() == b.getTimestamp()
                            && a.getCallType()  == b.getCallType();
                }
            };

    @NonNull
    @Override
    public CallLogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_call_log, parent, false);
        return new CallLogViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull CallLogViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class CallLogViewHolder extends RecyclerView.ViewHolder {
        private final TextView    tvNumber;
        private final TextView    tvDateTime;
        private final TextView    tvDuration;
        private final TextView    tvCallType;
        private final ImageView   ivCallIcon;
        private final ImageButton btnBlock;
        private final ImageButton btnDelete;

        CallLogViewHolder(@NonNull View v) {
            super(v);
            tvNumber   = v.findViewById(R.id.tvCallNumber);
            tvDateTime = v.findViewById(R.id.tvCallDateTime);
            tvDuration = v.findViewById(R.id.tvCallDuration);
            tvCallType = v.findViewById(R.id.tvCallType);
            ivCallIcon = v.findViewById(R.id.ivCallTypeIcon);
            btnBlock   = v.findViewById(R.id.btnCallBlock);
            btnDelete  = v.findViewById(R.id.btnCallDelete);
        }

        void bind( CallLogEntity entry, OnCallActionListener listener) {
            Context ctx = itemView.getContext();
            tvNumber.setText(entry.getPhoneNumber());
            tvDateTime.setText(DateUtils.formatDateTime(entry.getTimestamp()));
            tvDuration.setText(DateUtils.formatDuration(entry.getDuration()));

            switch (entry.getCallType()) {
                case CallLogEntity.TYPE_INCOMING:
                    tvCallType.setText(R.string.call_type_incoming);
                    ivCallIcon.setImageResource(R.drawable.ic_call_incoming);
                    ivCallIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.color_incoming));
                    tvCallType.setTextColor(ContextCompat.getColor(ctx, R.color.color_incoming));
                    break;
                case CallLogEntity.TYPE_OUTGOING:
                    tvCallType.setText(R.string.call_type_outgoing);
                    ivCallIcon.setImageResource(R.drawable.ic_call_outgoing);
                    ivCallIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.color_outgoing));
                    tvCallType.setTextColor(ContextCompat.getColor(ctx, R.color.color_outgoing));
                    break;
                case CallLogEntity.TYPE_MISSED:
                    tvCallType.setText(R.string.call_type_missed);
                    ivCallIcon.setImageResource(R.drawable.ic_call_missed);
                    ivCallIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.color_missed));
                    tvCallType.setTextColor(ContextCompat.getColor(ctx, R.color.color_missed));
                    break;
                case CallLogEntity.TYPE_BLOCKED:
                    tvCallType.setText(R.string.call_type_blocked);
                    ivCallIcon.setImageResource(R.drawable.ic_block);
                    ivCallIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.color_blocked));
                    tvCallType.setTextColor(ContextCompat.getColor(ctx, R.color.color_blocked));
                    break;
            }

            btnBlock.setOnClickListener(v  -> listener.onBlock(entry));
            btnDelete.setOnClickListener(v -> listener.onDelete(entry));
        }
    }
}
