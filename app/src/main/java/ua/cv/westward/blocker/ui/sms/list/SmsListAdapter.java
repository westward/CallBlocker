package ua.cv.westward.blocker.ui.sms.list;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.google.android.material.listitem.RevealableListItem.PRIMARY_ACTION_SWIPE_DISABLED;
import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;
import static com.google.android.material.listitem.SwipeableListItem.STATE_SWIPE_PRIMARY_ACTION;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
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

import java.util.Collections;
import java.util.List;
import java.util.Set;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.SmsListItemBinding;
import ua.cv.westward.blocker.databinding.SmsSectionHeaderBinding;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.component.ContactAvatarLoader;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem.Header;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem.Sms;
import ua.cv.westward.blocker.utils.Utils;

public class SmsListAdapter extends ListAdapter<SmsDisplayItem, RecyclerView.ViewHolder> {

    public interface OnSmsActionListener {
        void onItemBlock( @NonNull SmsEntity entity );
        void onItemWhitelist( @NonNull SmsEntity entity );
        void onItemDelete( @NonNull SmsEntity entity );
        /** Called when the user taps a group item outside selection mode to open the detail view. */
        void onItemOpen( @NonNull SmsDisplayItem.Sms item );
        /** Called when the user clicks a selected item or long-presses any item. */
        void onToggleSelection( @NonNull SmsEntity entity );
    }

    /* ---- HeaderViewHolder ---- */

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final SmsSectionHeaderBinding binding;

        HeaderViewHolder( @NonNull SmsSectionHeaderBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull Header header ) {
            binding.headerTitleText.setText( header.title );
        }
    }

    /* ---- SmsViewHolder ---- */

    class SmsViewHolder extends ListItemViewHolder {
        private final SmsListItemBinding binding;

        SmsViewHolder( @NonNull SmsListItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;

            binding.cardView.setOnClickListener( v -> shortClickListener() );
            binding.cardView.setOnLongClickListener( v -> longClickListener() );
            binding.cardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
                @Override
                public void onSwipe( int swipeOffset ) {
                    // no-op
                }
                @Override
                public <T extends View & RevealableListItem> void onSwipeStateChanged( int newState, @NonNull T listItem, int revealGravity ) {
                    swipeStateListener( newState, revealGravity );
                }
            });

            binding.smsBlockBtn.setOnClickListener( v -> {
                final int position = getBindingAdapterPosition();
                if( position != RecyclerView.NO_POSITION ) {
                    final SmsDisplayItem displayItem = getItem( position );
                    if( displayItem instanceof Sms ) {
                        listener.onItemBlock( ((Sms) displayItem).entity );
                        binding.itemLayout.setSwipeState( STATE_CLOSED, Gravity.START );
                    }
                }
            });

            binding.smsWhitelistBtn.setOnClickListener( v -> {
                final int position = getBindingAdapterPosition();
                if( position != RecyclerView.NO_POSITION ) {
                    final SmsDisplayItem displayItem = getItem( position );
                    if( displayItem instanceof Sms ) {
                        listener.onItemWhitelist( ((Sms) displayItem).entity );
                        binding.itemLayout.setSwipeState( STATE_CLOSED, Gravity.START );
                    }
                }
            });

            binding.smsDeleteBtn.setOnClickListener( v -> {
                final int position = getBindingAdapterPosition();
                if( position != RecyclerView.NO_POSITION ) {
                    final SmsDisplayItem displayItem = getItem( position );
                    if( displayItem instanceof Sms ) {
                        listener.onItemDelete( ((Sms) displayItem).entity );
                        binding.itemLayout.setSwipeState( STATE_CLOSED, Gravity.END );
                    }
                }
            });
        }

        void bind( @NonNull Sms item, boolean isSelected ) {
            // Update corners appearance
            binding.itemLayout.updateAppearance( item.position );

            // Update content
            binding.dateTime.setText( timeFormatter.formatTimestamp( item.entity.timestamp ));
            binding.smsBody.setText( item.entity.body );

            // Blacklisted items: show status and block leading swipe (it's already blacklisted)
            if( item.entity.isBlacklisted ) {
                binding.status.setVisibility( VISIBLE );
                binding.status.setText( R.string.sms_blacklist );
                binding.status.setBackgroundResource( R.drawable.sms_status_blacklist );
                binding.status.setTextColor( Utils.resolveColor( itemView.getContext(), com.google.android.material.R.attr.colorOnErrorContainer ));
                binding.leadingActions.setVisibility( GONE );
                binding.leadingActions.setPrimaryActionSwipeMode( PRIMARY_ACTION_SWIPE_DISABLED );
            }
            // Whitelisted items
            else if( item.entity.isWhitelisted ) {
                binding.status.setVisibility( VISIBLE );
                binding.status.setText( R.string.sms_whitelist );
                binding.status.setBackgroundResource( R.drawable.sms_status_whitelist );
                binding.status.setTextColor( Utils.resolveColor( itemView.getContext(), com.google.android.material.R.attr.colorOnTertiaryContainer ));
                binding.leadingActions.setVisibility( GONE );
                binding.leadingActions.setPrimaryActionSwipeMode( PRIMARY_ACTION_SWIPE_DISABLED );
            }
            // Regular items
            else {
                binding.leadingActions.setVisibility( VISIBLE );
                binding.leadingActions.setPrimaryActionSwipeMode( PRIMARY_ACTION_SWIPE_DISABLED );
                // Sender-level, not message-level: the row represents every message from this
                // sender, so the chip must agree with the Blocked filter. entity.isBlocked
                // describes only the latest message, which made an Allowed row wear a Blocked chip.
                if( item.entity.blockedCount > 0 ) {
                    binding.status.setVisibility( VISIBLE );
                    binding.status.setText( R.string.sms_blocked );
                    binding.status.setBackgroundResource( R.drawable.sms_status_blacklist );
                    binding.status.setTextColor( Utils.resolveColor( itemView.getContext(), com.google.android.material.R.attr.colorOnErrorContainer ));
                }
                else {
                    binding.status.setVisibility( GONE );
                }
            }

            // Message count badge: show when there are multiple messages from this sender
            if( item.entity.totalCount > 1 ) {
                binding.messageCount.setVisibility( VISIBLE );
                binding.messageCount.setText( String.valueOf( item.entity.totalCount ));
            } else {
                binding.messageCount.setVisibility( GONE );
            }

            // Display name
            final String displayName = item.getDisplayName();
            binding.sender.setText( displayName );
            binding.sender.setTypeface( null, item.entity.isUnread ? Typeface.BOLD : Typeface.NORMAL );

            // Avatar: show check mark when selected, otherwise load contact photo or initials
            if( isSelected ) {
                binding.avatar.setImageResource( R.drawable.ic_check_circle );
                binding.cardView.setChecked( true );
            } else {
                avatarLoader.load( binding.avatar, displayName, item.getPhotoUriString() );
                binding.cardView.setChecked( false );
            }
        }

        private void shortClickListener() {
            final SmsDisplayItem displayItem = getItem( getBindingAdapterPosition() );
            if( !(displayItem instanceof Sms) ) return;

            final Sms item = (Sms) displayItem;
            if( isSelectionMode() ) {
                listener.onToggleSelection( item.entity );
            } else {
                listener.onItemOpen( item );
            }
        }

        private boolean longClickListener() {
            final SmsDisplayItem displayItem = getItem( getBindingAdapterPosition() );
            if( !(displayItem instanceof Sms) ) return false;

            final Sms item = (Sms) displayItem;
            listener.onToggleSelection( item.entity );
            return true;
        }

        private void swipeStateListener( int newState, int revealGravity ) {
            if( newState == STATE_SWIPE_PRIMARY_ACTION ) {
                final int position = getBindingAdapterPosition();
                if( position != RecyclerView.NO_POSITION ) {
                    final SmsDisplayItem displayItem = getItem( position );

                    if( displayItem instanceof Sms ) {
                        final Sms item = (Sms) displayItem;
                        if( revealGravity == Gravity.START ) {
                            listener.onItemBlock( item.entity );
                        } else if( revealGravity == Gravity.END ) {
                            listener.onItemDelete( item.entity );
                        }
                    }
                }
                itemView.postDelayed( () -> binding.itemLayout.setSwipeState( STATE_CLOSED, revealGravity ), 500 );
            }
        }
    }

    /* ---- DiffUtil ---- */

    private static final DiffUtil.ItemCallback<SmsDisplayItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull SmsDisplayItem a, @NonNull SmsDisplayItem b ) {
            if( a.getItemType() != b.getItemType() ) return false;
            if( a instanceof Header ) {
                return a.getLabel().equals( b.getLabel() );
            } else {
                return ((Sms) a).entity.id == ((Sms) b).entity.id;
            }
        }

        @Override
        public boolean areContentsTheSame( @NonNull SmsDisplayItem a, @NonNull SmsDisplayItem b ) {
            if( a instanceof Header ) {
                return a.getLabel().equals( b.getLabel() );
            }
            final Sms ia = (Sms) a;
            final Sms ib = (Sms) b;
            return ia.entity.sender.equals( ib.entity.sender )
                && ia.entity.body.equals( ib.entity.body )
                && ia.entity.timestamp == ib.entity.timestamp
                && ia.entity.isBlocked == ib.entity.isBlocked
                && ia.entity.isBlacklisted == ib.entity.isBlacklisted
                && ia.entity.isWhitelisted == ib.entity.isWhitelisted
                && ia.position == ib.position
                && ia.entity.totalCount == ib.entity.totalCount
                && ia.entity.unreadCount == ib.entity.unreadCount
                && ia.entity.blockedCount == ib.entity.blockedCount;
        }
    };

    /* ---- Adapter ---- */

    private final LayoutInflater layoutInflater;
    private final TimeFormatter timeFormatter = new TimeFormatter();
    private final ContactAvatarLoader avatarLoader;
    private final SmsListAdapter.OnSmsActionListener listener;

    // Current selection state, pushed from the ViewModel
    private Set<SmsEntity> selection = Collections.emptySet();

    public SmsListAdapter( @NonNull Context context, SmsListAdapter.OnSmsActionListener listener ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
        this.avatarLoader = new ContactAvatarLoader( context );
        this.listener = listener;
    }

    @Override
    public int getItemViewType( int position ) {
        return getItem( position ).getItemType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        return viewType == SmsDisplayItem.TYPE_HEADER
            ? new HeaderViewHolder( SmsSectionHeaderBinding.inflate( layoutInflater, parent, false ))
            : new SmsViewHolder( SmsListItemBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull RecyclerView.ViewHolder holder, int position ) {
        final SmsDisplayItem displayItem = getItem( position );
        if( holder instanceof HeaderViewHolder ) {
            ((HeaderViewHolder) holder).bind( (Header) displayItem );
        } else {
            final Sms item = (Sms) displayItem;
            ((SmsViewHolder) holder).bind( item, isSelected( item.entity ));
        }
    }

    /**
     * Pushes selection state from the ViewModel into the adapter.
     * The adapter will rebind items that changed selection status.
     */
    public void setSelectionState( @NonNull Set<SmsEntity> selection ) {
        final Set<SmsEntity> old = this.selection;
        this.selection = selection;
        // Rebind only items whose selection status actually changed.
        final List<SmsDisplayItem> list = getCurrentList();
        for( int i = 0; i < list.size(); i++ ) {
            final SmsDisplayItem displayItem = list.get( i );
            if( !(displayItem instanceof Sms) ) continue;

            final SmsEntity entity = ((Sms) displayItem).entity;
            final boolean wasSelected = old.contains( entity );
            final boolean isNowSelected = this.selection.contains( entity );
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
