package ua.cv.westward.smscallblocker.ui.smslist;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.database.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class SmsAdapter extends ListAdapter<SmsMessageEntity, SmsAdapter.SmsViewHolder> {

    public interface OnSmsActionListener {
        void onDelete( SmsMessageEntity msg);
        void onBlock( SmsMessageEntity msg);
    }

    private final OnSmsActionListener listener;

    public SmsAdapter(OnSmsActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<SmsMessageEntity> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<SmsMessageEntity>() {
                @Override
                public boolean areItemsTheSame( @NonNull SmsMessageEntity a, @NonNull SmsMessageEntity b) {
                    return a.getId() == b.getId();
                }
                @Override
                public boolean areContentsTheSame( @NonNull SmsMessageEntity a, @NonNull SmsMessageEntity b) {
                    return a.getSender().equals(b.getSender())
                            && a.getBody().equals(b.getBody())
                            && a.getTimestamp() == b.getTimestamp();
                }
            };

    @NonNull
    @Override
    public SmsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_sms, parent, false);
        return new SmsViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull SmsViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class SmsViewHolder extends RecyclerView.ViewHolder {
        private final TextView    tvSender;
        private final TextView    tvDate;
        private final TextView    tvTime;
        private final TextView    tvBody;
        private final ImageButton btnBlock;
        private final ImageButton btnDelete;

        SmsViewHolder(@NonNull View v) {
            super(v);
            tvSender  = v.findViewById(R.id.tvSmsSender);
            tvDate    = v.findViewById(R.id.tvSmsDate);
            tvTime    = v.findViewById(R.id.tvSmsTime);
            tvBody    = v.findViewById(R.id.tvSmsBody);
            btnBlock  = v.findViewById(R.id.btnSmsBlock);
            btnDelete = v.findViewById(R.id.btnSmsDelete);
        }

        void bind( SmsMessageEntity msg, OnSmsActionListener listener) {
            tvSender.setText(msg.getSender());
            tvDate.setText(DateUtils.formatDate(msg.getTimestamp()));
            tvTime.setText(DateUtils.formatTime(msg.getTimestamp()));
            tvBody.setText(msg.getBody());
            btnBlock.setOnClickListener(v  -> listener.onBlock(msg));
            btnDelete.setOnClickListener(v -> listener.onDelete(msg));
        }
    }
}
