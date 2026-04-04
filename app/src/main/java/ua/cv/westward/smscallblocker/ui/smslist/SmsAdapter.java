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

public class SmsAdapter extends ListAdapter<SmsListItem, SmsAdapter.ViewHolder> {

    public interface OnSmsActionListener {
        void onDelete( @NonNull SmsMessageEntity msg, boolean confirm );
        void onBlock( @NonNull SmsMessageEntity msg );
        void onSwipe( @NonNull SmsMessageEntity msg );
    }

    // to-do
    // 1. Avatar with 1/2 letters of sender name

    // 2. ??? If we're on top the list and have a new SMS, the list should scroll to show it.
    // But if user scrolled down and new SMS arrives, the list should not scroll to top,
    // because it can be annoying. So we need to track if user is on top of the list or not and
    // scroll to top only if user is already there.

    // 3. Show badge on the SMS bottom sheet with number of new SMS messages that arrived
    // while user was away from top of the list. And when user clicks on it, scroll to top and
    // hide the badge.
    // Or when user scrolls to the top, hide the badge as well.

    // When sms sender is from our contacts, show the contact's avatar.
    // Otherwise, show a default avatar with the first letter of the sender's name.

    /* ---- ViewHolder ---- */

    public class ViewHolder extends ListItemViewHolder {
        private final SmsItemBinding binding;

        ViewHolder( @NonNull SmsItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull SmsListItem item ) {
            // Update corners appearance
            binding.listItemLayout.updateAppearance( item.position );
            // Update content
            binding.sender.setText( item.entity.sender );
            binding.smsDateTime.setText( DateUtils.formatSmartTimestamp( now, item.entity.timestamp ));
            binding.smsBody.setText( item.entity.body );

            // Set up click listeners for block and delete buttons
            binding.smsBlockBtn.setOnClickListener( v -> {
                listener.onBlock( item.entity );
                binding.listItemLayout.setSwipeState( STATE_CLOSED, Gravity.END );
            });
            binding.smsDeleteBtn.setOnClickListener( v -> {
                listener.onDelete( item.entity, true );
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
                        listener.onSwipe( item.entity );
                    } else if( newState == STATE_SWIPE_PRIMARY_ACTION ) {
                        listener.onDelete( item.entity, false );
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

    private static final DiffUtil.ItemCallback<SmsListItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull SmsListItem a, @NonNull SmsListItem b ) {
            return a.entity.id == b.entity.id;
        }

        @Override
        public boolean areContentsTheSame( @NonNull SmsListItem a, @NonNull SmsListItem b ) {
            return a.entity.sender.equals( b.entity.sender )
                && a.entity.body.equals( b.entity.body )
                && a.entity.timestamp == b.entity.timestamp
                && a.entity.isBlocked == b.entity.isBlocked
                && a.position == b.position;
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
        final SmsListItem item = getItem( position );
        holder.bind( item );
    }
}
