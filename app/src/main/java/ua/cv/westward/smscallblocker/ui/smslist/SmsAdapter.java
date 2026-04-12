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
import com.google.android.material.listitem.SwipeableListItem;

import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        /** Called when the user clicks a selected item or long-presses any item. */
        void onToggleSelection( long id );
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
            binding.itemLayout.updateAppearance( item.position );
            // Update content
            binding.sender.setText( item.entity.sender );
            binding.smsDateTime.setText( DateUtils.formatSmartTimestamp( now, item.entity.timestamp ));
            binding.smsBody.setText( item.entity.body );
            // Avatar: show check mark if selected, otherwise initials avatar
            if( isSelected( item.entity.id )) {
                binding.avatar.setImageResource( R.drawable.ic_check_circle );
                binding.cardView.setChecked( true );
            } else {
                final String initials = ContactInitialsDrawable.extractInitials( item.entity.sender );
                final ContactInitialsDrawable initialsDrawable = new ContactInitialsDrawable( avatarTextColor, avatarBgColor, initials );
                binding.avatar.setImageDrawable( initialsDrawable );
                binding.cardView.setChecked( false );
            }
            // Set up click/long-click for selection
            binding.cardView.setOnClickListener( v -> handleItemClick( item, binding.itemLayout.getSwipeState() ));
            binding.cardView.setOnLongClickListener( v -> handleItemLongClick( item, binding.itemLayout.getSwipeState() ));

            // Set up click listeners for swipe-to-reveal block and delete buttons
            binding.smsBlockBtn.setOnClickListener( v -> {
                listener.onBlock( item.entity );
                binding.itemLayout.setSwipeState( STATE_CLOSED, Gravity.END );
            });
            binding.smsDeleteBtn.setOnClickListener( v -> {
                listener.onDelete( item.entity, true );
                binding.itemLayout.setSwipeState( STATE_CLOSED, Gravity.END );
            });

            // Set up swipe callback for the item card view
            binding.cardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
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
                            itemView.postDelayed( () -> binding.itemLayout.setSwipeState( STATE_CLOSED, revealGravity ), 500 );
                        }
                    }
                }
            });
        }
    }

    /* ---- Adapter ---- */

    private final LayoutInflater layoutInflater;
    private final SmsAdapter.OnSmsActionListener listener;
    private final Calendar now = Calendar.getInstance();
    private final int avatarTextColor;
    private final int avatarBgColor;
    private Set<Long> selectedIds = Collections.emptySet();     // Current selection state, pushed from the ViewModel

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

    public SmsAdapter( @NonNull Context context, SmsAdapter.OnSmsActionListener listener ) {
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

    /**
     * Pushes selection state from the ViewModel into the adapter.
     * The adapter will rebind items that changed selection status.
     */
    public void setSelectionState( @NonNull Set<Long> newSelectedIds ) {
        final Set<Long> old = this.selectedIds;
        this.selectedIds = new HashSet<>( newSelectedIds );
        // Rebind only items whose selection status actually changed.
        final List<SmsListItem> list = getCurrentList();
        for( int i = 0; i < list.size(); i++ ) {
            final long itemId = list.get(i).entity.id;
            final boolean wasSelected = old.contains( itemId );
            final boolean isNowSelected = this.selectedIds.contains( itemId );
            if( wasSelected != isNowSelected ) {
                notifyItemChanged( i );
            }
        }
    }

    public boolean isSelectionMode() {
        return !selectedIds.isEmpty();
    }

    /* Internal */

    private void handleItemClick( @NonNull SmsListItem item, @SwipeableListItem.SwipeState int swipeState ) {
        if( isSelectionMode() && swipeState == STATE_CLOSED ) {
            listener.onToggleSelection( item.entity.id );
        }
        // Normal click when not in selection mode: reserved for future SMS viewer
    }

    private boolean handleItemLongClick( @NonNull SmsListItem item, @SwipeableListItem.SwipeState int swipeState ) {
        // Don't toggle selection if the long click was on an already swiped item, to avoid conflicts with swipe actions
        if( swipeState == STATE_CLOSED ) {
            listener.onToggleSelection( item.entity.id );
            return true;
        }
        return false;
    }

    private boolean isSelected( long id ) {
        return selectedIds.contains( id );
    }
}
