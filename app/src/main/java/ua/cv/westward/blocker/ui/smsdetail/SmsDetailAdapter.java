package ua.cv.westward.blocker.ui.smsdetail;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import ua.cv.westward.blocker.databinding.SmsDetailItemBinding;
import ua.cv.westward.blocker.ui.smslist.SmsListItem;
import ua.cv.westward.blocker.utils.DateUtils;
public class SmsDetailAdapter extends ListAdapter<SmsListItem, SmsDetailAdapter.ViewHolder> {
    /* ---- ViewHolder ---- */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final SmsDetailItemBinding binding;
        ViewHolder(@NonNull SmsDetailItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
        void bind(@NonNull SmsListItem item) {
            binding.itemLayout.updateAppearance(item.position);
            binding.smsDateTime.setText(DateUtils.formatDateTime(item.entity.timestamp));
            binding.smsBody.setText(item.entity.body);
            binding.cardView.setAlpha(item.entity.isUnread ? 1f : 0.75f);
        }
    }
    /* ---- Adapter ---- */
    private static final DiffUtil.ItemCallback<SmsListItem> DIFF_CALLBACK =
        new DiffUtil.ItemCallback<>() {
            @Override
            public boolean areItemsTheSame(@NonNull SmsListItem a, @NonNull SmsListItem b) {
                return a.entity.id == b.entity.id;
            }
            @Override
            public boolean areContentsTheSame(@NonNull SmsListItem a, @NonNull SmsListItem b) {
                return a.entity.body.equals(b.entity.body)
                    && a.entity.timestamp == b.entity.timestamp
                    && a.entity.isUnread  == b.entity.isUnread
                    && a.position         == b.position;
            }
        };
    private final LayoutInflater layoutInflater;
    public SmsDetailAdapter(@NonNull Context context) {
        super(DIFF_CALLBACK);
        this.layoutInflater = LayoutInflater.from(context);
    }
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(SmsDetailItemBinding.inflate(layoutInflater, parent, false));
    }
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }
}
