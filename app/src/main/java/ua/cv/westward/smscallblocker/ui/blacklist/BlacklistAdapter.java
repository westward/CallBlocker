package ua.cv.westward.smscallblocker.ui.blacklist;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.database.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class BlacklistAdapter extends ListAdapter<BlacklistEntity, BlacklistAdapter.BlacklistViewHolder> {

    public interface OnBlacklistActionListener {
        void onEdit( BlacklistEntity entry);
        void onRemove( BlacklistEntity entry);
    }

    private final OnBlacklistActionListener listener;

    public BlacklistAdapter(OnBlacklistActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<BlacklistEntity> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<BlacklistEntity>() {
                @Override
                public boolean areItemsTheSame( @NonNull BlacklistEntity a, @NonNull BlacklistEntity b) {
                    return a.getId() == b.getId();
                }
                @Override
                public boolean areContentsTheSame( @NonNull BlacklistEntity a, @NonNull BlacklistEntity b) {
                    return a.getPhoneNumber().equals(b.getPhoneNumber())
                            && a.isBlockCalls() == b.isBlockCalls()
                            && a.isBlockSms()   == b.isBlockSms();
                }
            };

    @NonNull
    @Override
    public BlacklistViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_blacklist, parent, false);
        return new BlacklistViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull BlacklistViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class BlacklistViewHolder extends RecyclerView.ViewHolder {
        private final TextView    tvNumber;
        private final TextView    tvAddedDate;
        private final TextView    tvNote;
        private final Chip        chipCalls;
        private final Chip        chipSms;
        private final ImageButton btnEdit;
        private final ImageButton btnRemove;

        BlacklistViewHolder(@NonNull View v) {
            super(v);
            tvNumber    = v.findViewById(R.id.tvBlacklistNumber);
            tvAddedDate = v.findViewById(R.id.tvBlacklistDate);
            tvNote      = v.findViewById(R.id.tvBlacklistNote);
            chipCalls   = v.findViewById(R.id.chipBlockCalls);
            chipSms     = v.findViewById(R.id.chipBlockSms);
            btnEdit     = v.findViewById(R.id.btnBlacklistEdit);
            btnRemove   = v.findViewById(R.id.btnBlacklistRemove);
        }

        void bind( BlacklistEntity entry, OnBlacklistActionListener listener) {
            tvNumber.setText(entry.getPhoneNumber());
            tvAddedDate.setText(DateUtils.formatDateTime(entry.getAddedAt()));

            String note = entry.getNote();
            if (note != null && !note.isEmpty()) {
                tvNote.setVisibility(View.VISIBLE);
                tvNote.setText(note);
            } else {
                tvNote.setVisibility(View.GONE);
            }

            chipCalls.setChecked(entry.isBlockCalls());
            chipSms.setChecked(entry.isBlockSms());

            btnEdit.setOnClickListener(v   -> listener.onEdit(entry));
            btnRemove.setOnClickListener(v -> listener.onRemove(entry));
        }
    }
}
