package ua.cv.westward.smscallblocker.ui.smslist;

import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;
import static com.google.android.material.listitem.SwipeableListItem.STATE_SWIPE_PRIMARY_ACTION;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemViewHolder;
import com.google.android.material.listitem.RevealableListItem;

import java.util.Calendar;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.SmsItemBinding;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.ui.component.ContactInitialsDrawable;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class SmsAdapter extends ListAdapter<SmsListItem, SmsAdapter.ViewHolder> {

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

        void bind( @NonNull SmsListItem item ) {
            // Update corners appearance
            binding.listItemLayout.updateAppearance( item.position );
            // Update content
            binding.sender.setText( item.entity.sender );
            binding.smsDateTime.setText( DateUtils.formatSmartTimestamp( now, item.entity.timestamp ));
            binding.smsBody.setText( item.entity.body );
            // Build the initials avatar
            final String initials = ContactInitialsDrawable.extractInitials( item.entity.sender );
            final ContactInitialsDrawable initialsDrawable = new ContactInitialsDrawable( avatarTextColor, avatarBgColor, initials );
            binding.avatar.setImageDrawable( initialsDrawable );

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
    private final int avatarTextColor;
    private final int avatarBgColor;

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
        this.avatarTextColor = ContextCompat.getColor( context, R.color.contact_initials );
        this.avatarBgColor = ContextCompat.getColor( context, R.color.contact_background );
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
