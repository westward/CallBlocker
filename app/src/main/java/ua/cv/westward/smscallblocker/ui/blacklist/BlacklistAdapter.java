package ua.cv.westward.smscallblocker.ui.blacklist;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;

import com.google.android.material.listitem.ListItemViewHolder;

import ua.cv.westward.smscallblocker.databinding.BlacklistItemBinding;
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class BlacklistAdapter extends ListAdapter<BlacklistEntity, BlacklistAdapter.ViewHolder> {

    public interface OnBlacklistActionListener {
        void onEdit( BlacklistEntity entry );
        void onRemove( BlacklistEntity entry );
    }

    /* ViewHolder */

    public class ViewHolder extends ListItemViewHolder {
        private final BlacklistItemBinding binding;

        ViewHolder( @NonNull BlacklistItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( BlacklistEntity entry, int position, int count ) {
            super.bind( position, count );

            binding.phoneNumber.setText( entry.phoneNumber );
            binding.blockedAt.setText( DateUtils.formatDateTime( entry.addedAt ));

            String note = entry.note;
            if( note != null && !note.isEmpty() ) {
                binding.blacklistNote.setVisibility( View.VISIBLE );
                binding.blacklistNote.setText( note );
            } else {
                binding.blacklistNote.setVisibility( View.GONE );
            }

            binding.chipBlockCalls.setChecked( entry.blockCalls );
            binding.chipBlockSms.setChecked( entry.blockSms );

            binding.editBtn.setOnClickListener(v   -> listener.onEdit( entry ));
            binding.removeBtn.setOnClickListener(v -> listener.onRemove( entry ));
        }
    }

    /* Adapter */

    private final LayoutInflater layoutInflater;
    private final OnBlacklistActionListener listener;

    private static final DiffUtil.ItemCallback<BlacklistEntity> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull BlacklistEntity a, @NonNull BlacklistEntity b ) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame( @NonNull BlacklistEntity a, @NonNull BlacklistEntity b ) {
            return a.phoneNumber.equals( b.phoneNumber )
                && a.blockCalls == b.blockCalls
                && a.blockSms == b.blockSms;
        }
    };

    public BlacklistAdapter( @NonNull Context context, OnBlacklistActionListener listener ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType) {
        return new ViewHolder( BlacklistItemBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull ViewHolder holder, int position ) {
        holder.bind( getItem(position), position, getItemCount() );
    }
}
