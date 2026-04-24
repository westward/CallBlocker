package ua.cv.westward.blocker.ui.smslist;

import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;
import static com.google.android.material.listitem.SwipeableListItem.STATE_SWIPE_PRIMARY_ACTION;

import android.content.Context;
import android.graphics.Typeface;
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
import java.util.Collections;
import java.util.List;
import java.util.Set;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.SmsItemBinding;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.component.ContactInitialsDrawable;
import ua.cv.westward.blocker.utils.DateUtils;

public class SmsAdapter extends ListAdapter<SmsListItem, SmsAdapter.ViewHolder> {

    public interface OnSmsActionListener {
        void onItemBlock( @NonNull SmsEntity entity );
        void onItemDelete( @NonNull SmsEntity entity );
        /** Called when the user taps a group item outside selection mode to open the detail view. */
        void onItemOpen( @NonNull SmsEntity entity );
        /** Called when the user clicks a selected item or long-presses any item. */
        void onToggleSelection( @NonNull SmsEntity entity );
    }

    /* ---- ViewHolder ---- */

    public class ViewHolder extends ListItemViewHolder {

        private final SmsItemBinding binding;

        ViewHolder( @NonNull SmsItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;

            // Set up click/long-click for selection
            binding.cardView.setOnClickListener( v -> {
                final SmsListItem item = getItem( getBindingAdapterPosition() );
                if( isSelectionMode() ) {
                    listener.onToggleSelection( item.entity );
                } else {
                    listener.onItemOpen( item.entity );
                }
            });
            binding.cardView.setOnLongClickListener( v -> {
                final SmsListItem item = getItem( getBindingAdapterPosition() );
                listener.onToggleSelection( item.entity );
                return true;
            });
            // Set up swipe callback for block/delete actions
            this.binding.cardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
                @Override
                public void onSwipe( int swipeOffset ) {
                    // no-op
                }

                @Override
                public <T extends View & RevealableListItem> void onSwipeStateChanged( int newState, @NonNull T listItem, int revealGravity ) {
                    // Use newState == STATE_CLOSED if you need to listen for the end of the swipe
                    final SmsListItem item = getItem( getBindingAdapterPosition() );
                    if( newState == STATE_SWIPE_PRIMARY_ACTION ) {
                        if( revealGravity == Gravity.START ) {
                            listener.onItemBlock( item.entity );
                        } else if( revealGravity == Gravity.END ) {
                            listener.onItemDelete( item.entity );
                        }
                        itemView.postDelayed( () -> binding.itemLayout.setSwipeState( STATE_CLOSED, revealGravity ), 500 );
                    }
                }
            });
        }

        void bind( @NonNull SmsListItem item, boolean isSelected ) {
            // Update corners appearance
            binding.itemLayout.updateAppearance( item.position );
            // Update content
            binding.sender.setText( item.entity.sender );
            binding.sender.setTypeface( null, item.entity.isUnread ? Typeface.BOLD : Typeface.NORMAL );
            binding.dateTime.setText( DateUtils.formatSmartTimestamp( now, item.entity.timestamp ));
            binding.smsBody.setText( item.entity.body );
            binding.status.setVisibility( item.entity.isBlocked ? View.VISIBLE : View.GONE );
            // Message count badge: show when there are multiple messages from this sender
            if( item.totalCount > 1 ) {
                binding.messageCount.setVisibility( View.VISIBLE );
                binding.messageCount.setText( String.valueOf( item.totalCount ));
            } else {
                binding.messageCount.setVisibility( View.GONE );
            }
            // Avatar icon: show check mark if selected, otherwise initials avatar
            if( isSelected ) {
                binding.avatar.setImageResource( R.drawable.ic_check_circle );
                binding.cardView.setChecked( true );
            } else {
                final String initials = ContactInitialsDrawable.extractInitials( item.entity.sender );
                final ContactInitialsDrawable initialsDrawable = new ContactInitialsDrawable( avatarTextColor, avatarBgColor, initials );
                binding.avatar.setImageDrawable( initialsDrawable );
                binding.cardView.setChecked( false );
            }
        }
    }

    /* ---- Adapter ---- */

    private final LayoutInflater layoutInflater;
    private final SmsAdapter.OnSmsActionListener listener;
    private final Calendar now = Calendar.getInstance();
    private final int avatarTextColor;
    private final int avatarBgColor;

    // Current selection state, pushed from the ViewModel
    private Set<SmsEntity> selection = Collections.emptySet();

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
                && a.position == b.position
                && a.totalCount == b.totalCount
                && a.unreadCount == b.unreadCount;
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
        holder.bind( item, isSelected( item.entity ));
    }

    /**
     * Pushes selection state from the ViewModel into the adapter.
     * The adapter will rebind items that changed selection status.
     */
    public void setSelectionState( @NonNull Set<SmsEntity> selection ) {
        final Set<SmsEntity> old = this.selection;
        this.selection = selection;
        // Rebind only items whose selection status actually changed.
        final List<SmsListItem> list = getCurrentList();
        for( int i = 0; i < list.size(); i++ ) {
            final SmsEntity item = list.get( i ).entity;
            final boolean wasSelected = old.contains( item );
            final boolean isNowSelected = this.selection.contains( item );
            if( wasSelected != isNowSelected ) {
                notifyItemChanged( i );
            }
        }
    }

    public boolean isSelectionMode() {
        return !selection.isEmpty();
    }

    /* Internal */

    private boolean isSelected( @NonNull SmsEntity item ) {
        return selection.contains( item );
    }
}
