package ua.cv.westward.smscallblocker.ui.smslist;

import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;
import static com.google.android.material.listitem.SwipeableListItem.STATE_SWIPE_PRIMARY_ACTION;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemViewHolder;
import com.google.android.material.listitem.RevealableListItem;

import java.util.Calendar;

import ua.cv.westward.smscallblocker.databinding.SmsItemBinding;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class SmsAdapter extends ListAdapter<SmsMessageEntity, SmsAdapter.ViewHolder> {

    public interface OnSmsActionListener {
        void onDelete( @NonNull SmsMessageEntity msg, boolean confirm );
        void onBlock( @NonNull SmsMessageEntity msg );
        void onSwipe( @NonNull SmsMessageEntity msg );
    }

    /* ---- ViewHolder ---- */

    public class ViewHolder extends ListItemViewHolder {
        private final SmsItemBinding binding;

        ViewHolder( @NonNull SmsItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull SmsMessageEntity msg, int position, int count ) {
            super.bind( position, count );
            binding.sender.setText( msg.sender );
            binding.smsDateTime.setText( DateUtils.formatSmartTimestamp( now, msg.timestamp ));
            binding.smsBody.setText( msg.body );

            // Set up click listeners for block and delete buttons
            binding.smsBlockBtn.setOnClickListener( v -> {
                listener.onBlock( msg );
                binding.listItemLayout.setSwipeState( STATE_CLOSED, Gravity.END );
            });
            binding.smsDeleteBtn.setOnClickListener( v -> {
                listener.onDelete( msg, true );
                binding.listItemLayout.setSwipeState( STATE_CLOSED, Gravity.END );
            });

            // Set up swipe callback for the item card view
            binding.itemCardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
                @Override
                public void onSwipe( int swipeOffset ) {
                    // no-op
                }

                @Override
                public <T extends View & RevealableListItem> void onSwipeStateChanged( int newState, @NonNull T listItem, int revealGravity ) {
                    if( newState == STATE_CLOSED ) {
                        listener.onSwipe( msg );
                    } else if( newState == STATE_SWIPE_PRIMARY_ACTION ) {
                        listener.onDelete( msg, false );
                        if( revealGravity == Gravity.END ) {
                            itemView.postDelayed( () -> binding.listItemLayout.setSwipeState( STATE_CLOSED, revealGravity ), 500 );
                        }
                    }
                }
            });
        }
    }

    /* ---- Adapter ---- */

    private final LayoutInflater layoutInflater;
    private final OnSmsActionListener listener;
    private final Calendar now = Calendar.getInstance();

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
    public ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        return new ViewHolder( SmsItemBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull ViewHolder holder, int position ) {
        final SmsMessageEntity item = getItem( position );
        holder.bind( item, position, getItemCount() );
    }
}
