package ua.cv.westward.smscallblocker.ui.smslist;

import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemViewHolder;
import com.google.android.material.listitem.RevealableListItem;
import com.google.android.material.listitem.SwipeableListItem;

import ua.cv.westward.smscallblocker.databinding.SmsItemBinding;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class SmsAdapter extends ListAdapter<SmsMessageEntity, RecyclerView.ViewHolder> {

    public interface OnSmsActionListener {
        void onDelete( @NonNull SmsMessageEntity msg );
        void onBlock( @NonNull SmsMessageEntity msg );
        void onSwipe( @NonNull SmsMessageEntity msg, @SwipeableListItem.SwipeState int newState );
    }

    /* ---- SmsViewHolder ---- */

    class SmsViewHolder extends ListItemViewHolder {
        private final SmsItemBinding binding;

        SmsViewHolder( @NonNull SmsItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull SmsMessageEntity msg, int position, int count ) {
            super.bind( position, count );
            binding.sender.setText( msg.sender );
            binding.smsDate.setText( DateUtils.formatDate( msg.timestamp ));
            binding.smsTime.setText( DateUtils.formatTime( msg.timestamp ));
            binding.smsBody.setText( msg.body );

            binding.smsBlockBtn.setOnClickListener( v -> listener.onBlock( msg ));
            binding.smsDeleteBtn.setOnClickListener( v -> listener.onDelete( msg ));
            binding.itemCardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
                @Override
                public void onSwipe( int swipeOffset ) {
                    // no-op
                }

                @Override
                public <T extends View & RevealableListItem> void onSwipeStateChanged( int newState, @NonNull T listItem, int revealGravity ) {
                    if( newState == STATE_CLOSED ) {
                        listener.onSwipe( msg, newState );
                    }
                }
            });
        }
    }

    /* ---- Adapter ---- */

    private final LayoutInflater layoutInflater;
    private final OnSmsActionListener listener;

    private static final DiffUtil.ItemCallback<SmsMessageEntity> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull SmsMessageEntity a, @NonNull SmsMessageEntity b ) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame( @NonNull SmsMessageEntity a, @NonNull SmsMessageEntity b ) {
            return a.sender.equals( b.sender )
                && a.body.equals( b.body )
                && a.timestamp == b.timestamp;
        }
    };

    public SmsAdapter( @NonNull Context context, OnSmsActionListener listener ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
        this.listener = listener;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        return new SmsViewHolder( SmsItemBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull RecyclerView.ViewHolder holder, int position ) {
        final SmsMessageEntity item = getItem( position );
        ((SmsViewHolder) holder).bind( item, position, getItemCount() );
    }
}
