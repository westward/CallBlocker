package ua.cv.westward.blocker.ui.calllog;

import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;
import static com.google.android.material.listitem.SwipeableListItem.STATE_SWIPE_PRIMARY_ACTION;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemViewHolder;
import com.google.android.material.listitem.RevealableListItem;

import org.apache.commons.lang3.Strings;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.CallLogHeaderBinding;
import ua.cv.westward.blocker.databinding.CallLogItemBinding;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.ui.component.ContactInitialsDrawable;
import ua.cv.westward.blocker.utils.DateUtils;

public class CallLogAdapter extends ListAdapter<CallDisplayItem, RecyclerView.ViewHolder> {

    /* OnCallActionListener */

    public interface OnCallActionListener {
        void onItemAction( int actionId, @NonNull CallLogEntity entry );
    }

    /* ---- DateHeaderViewHolder ---- */

    static class DateHeaderViewHolder extends RecyclerView.ViewHolder {
        private final CallLogHeaderBinding binding;

        DateHeaderViewHolder( @NonNull CallLogHeaderBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull CallDisplayItem.Date header ) {
            binding.headerDateText.setText( header.dateLabel );
        }
    }

    /* ---- CallLogViewHolder ---- */

    class CallLogViewHolder extends ListItemViewHolder {
        private final CallLogItemBinding binding;

        CallLogViewHolder( @NonNull CallLogItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;

            binding.cardView.setOnClickListener( v -> shortClickListener() );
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
            binding.itemLayout.setOnClickListener( this::showPopupMenu );
        }

        void bind( @NonNull CallLogEntity entry ) {
            super.bind( entry.indexInSection, entry.sectionCount );
            binding.callNumber.setText( entry.phoneNumber );
            binding.callDateTime.setText( DateUtils.formatTime( entry.timestamp ));

            // Call duration
            if( entry.duration > 0 ) {
                binding.callDuration.setVisibility( View.VISIBLE );
                binding.callDuration.setText( DateUtils.formatDuration( entry.duration ) );
            } else {
                binding.callDuration.setVisibility( View.GONE );
            }

            // Avatar
            final String initials = ContactInitialsDrawable.extractInitials( entry.phoneNumber );
            final ContactInitialsDrawable drawable = new ContactInitialsDrawable( avatarTextColor, avatarBgColor, initials );
            binding.avatar.setImageDrawable( drawable );

            switch( entry.callType ) {
                case CallLogEntity.TYPE_INCOMING:
                    binding.callTypeIcon.setImageResource( R.drawable.outline_phone_callback_24 );
                    binding.callTypeLabel.setText( R.string.call_type_incoming );
                    binding.callTypeLabel.setTextColor( colorIncoming );
                    break;
                case CallLogEntity.TYPE_OUTGOING:
                    binding.callTypeIcon.setImageResource( R.drawable.outline_phone_forwarded_24 );
                    binding.callTypeLabel.setText( R.string.call_type_outgoing );
                    binding.callTypeLabel.setTextColor( colorOutgoing );
                    break;
                case CallLogEntity.TYPE_MISSED:
                    binding.callTypeIcon.setImageResource( R.drawable.outline_phone_missed_24 );
                    binding.callTypeLabel.setText( R.string.call_type_missed );
                    binding.callTypeLabel.setTextColor( colorMissed );
                    break;
                case CallLogEntity.TYPE_BLOCKED:
                    binding.callTypeIcon.setImageResource( R.drawable.outline_phone_cancel_24 );
                    binding.callTypeLabel.setText( R.string.call_type_blocked );
                    binding.callTypeLabel.setTextColor( colorBlocked );
                    break;
            }
        }

        private void shortClickListener() {
            final CallDisplayItem item = getItem( getBindingAdapterPosition() );
            if( !( item instanceof CallDisplayItem.Call)) return;

            final CallLogEntity entity = ((CallDisplayItem.Call) item ).entity;
            listener.onItemAction( R.id.action_block_number, entity );
        }

        private void swipeStateListener( int newState, int revealGravity ) {
            if( newState == STATE_SWIPE_PRIMARY_ACTION ) {
                final int position = getBindingAdapterPosition();
                if( position != RecyclerView.NO_POSITION ) {
                    final CallDisplayItem displayItem = getItem( position );

                    if( displayItem instanceof CallDisplayItem.Call ) {
                        final CallDisplayItem.Call item = (CallDisplayItem.Call) displayItem;
                        if( revealGravity == Gravity.START ) {
                            listener.onItemAction( R.id.action_block_number, item.entity );
                        } else if( revealGravity == Gravity.END ) {
                            listener.onItemAction( R.id.action_delete_number, item.entity );
                        }
                    }
                }
                itemView.postDelayed( () -> binding.itemLayout.setSwipeState( STATE_CLOSED, revealGravity ), 500 );
            }
        }

        private void showPopupMenu( View v ) {
            final int position = getBindingAdapterPosition();
            if( position == RecyclerView.NO_POSITION ) return;
            if( position >= CallLogAdapter.this.getItemCount() ) return;

            final CallDisplayItem item = CallLogAdapter.this.getCurrentList().get( position );
            if( !(item instanceof CallDisplayItem.Call) ) return;
            final CallLogEntity entity = ((CallDisplayItem.Call) item ).entity;

            final PopupMenu popup = new PopupMenu( v.getContext(), v );
            popup.getMenuInflater().inflate( R.menu.menu_call_log_context, popup.getMenu() );
            popup.setOnMenuItemClickListener(menuItem -> {
                listener.onItemAction( menuItem.getItemId(), entity );
                return true;
            });
            popup.show();
        }
    }

    /* ---- DiffUtil ---- */

    private static final DiffUtil.ItemCallback<CallDisplayItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull CallDisplayItem a, @NonNull CallDisplayItem b ) {
            if( a.getItemType() != b.getItemType() ) return false;
            if( a instanceof CallDisplayItem.Date ) {
                return a.getLabel().equals( b.getLabel() );
            } else {
                return ((CallDisplayItem.Call) a).entity.id == ((CallDisplayItem.Call) b).entity.id;
            }
        }

        @Override
        public boolean areContentsTheSame( @NonNull CallDisplayItem a, @NonNull CallDisplayItem b ) {
            if( a instanceof CallDisplayItem.Date ) {
                return a.getLabel().equals( b.getLabel() );
            } else {
                final CallLogEntity ea = ((CallDisplayItem.Call) a).entity;
                final CallLogEntity eb = ((CallDisplayItem.Call) b).entity;
                return Strings.CS.equals( ea.phoneNumber, eb.phoneNumber )
                    && ea.timestamp == eb.timestamp
                    && ea.callType == eb.callType
                    && ea.indexInSection == eb.indexInSection
                    && ea.sectionCount == eb.sectionCount;
            }
        }
    };

    /* ---- Adapter ---- */

    private final LayoutInflater layoutInflater;
    private final OnCallActionListener listener;

    final int colorIncoming;
    final int colorOutgoing;
    final int colorMissed;
    final int colorBlocked;
    final int avatarTextColor;
    final int avatarBgColor;

    public CallLogAdapter( @NonNull Context context, OnCallActionListener listener ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
        this.listener       = listener;
        this.colorIncoming  = ContextCompat.getColor( context, R.color.color_incoming );
        this.colorOutgoing  = ContextCompat.getColor( context, R.color.color_outgoing );
        this.colorMissed    = ContextCompat.getColor( context, R.color.color_missed );
        this.colorBlocked   = ContextCompat.getColor( context, R.color.color_blocked );
        this.avatarTextColor = ContextCompat.getColor( context, R.color.contact_initials );
        this.avatarBgColor = ContextCompat.getColor( context, R.color.contact_background );
    }

    @Override
    public int getItemViewType( int position ) {
        return getItem( position ).getItemType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        return viewType == CallDisplayItem.TYPE_HEADER
            ? new DateHeaderViewHolder( CallLogHeaderBinding.inflate( layoutInflater, parent, false ))
            : new CallLogViewHolder( CallLogItemBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull RecyclerView.ViewHolder holder, int position ) {
        final CallDisplayItem item = getItem( position );
        if( holder instanceof DateHeaderViewHolder ) {
            ( (DateHeaderViewHolder) holder ).bind( (CallDisplayItem.Date) item );
        } else {
            ( (CallLogViewHolder) holder ).bind( ((CallDisplayItem.Call) item ).entity );
        }
    }
}
