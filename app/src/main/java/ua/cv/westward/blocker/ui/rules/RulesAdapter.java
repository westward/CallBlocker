package ua.cv.westward.blocker.ui.rules;

import static android.view.View.GONE;
import static android.view.View.INVISIBLE;
import static android.view.View.VISIBLE;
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
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemViewHolder;
import com.google.android.material.listitem.RevealableListItem;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.RuleItemBinding;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.ui.component.ContactInitialsDrawable;
import ua.cv.westward.blocker.utils.DateUtils;

public class RulesAdapter extends ListAdapter<RuleEntity, RulesAdapter.ViewHolder> {

    public interface OnRuleActionListener {
        void onRuleEdit( @NonNull RuleEntity rule );
        void onItemRemove( @NonNull RuleEntity rule );
    }

    /* ViewHolder */

    public class ViewHolder extends ListItemViewHolder {
        private final RuleItemBinding binding;

        ViewHolder( @NonNull RuleItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
            // Click on card to edit
            binding.itemCardView.setOnClickListener( v -> shortClickListener() );
            binding.itemCardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
                @Override
                public void onSwipe( int swipeOffset ) {
                    // no-op
                }

                @Override
                public <T extends View & RevealableListItem> void onSwipeStateChanged( int newState, @NonNull T listItem, int revealGravity ) {
                    swipeStateListener( newState, revealGravity );
                }
            });
        }

        void bind( @NonNull RuleEntity rule, int position, int count ) {
            super.bind( position, count );
            // Icon
            final String initials = ContactInitialsDrawable.extractInitials( rule.phoneNumber );
            final ContactInitialsDrawable drawable = new ContactInitialsDrawable( iconTextColor, iconBgColor, initials );
            binding.ruleIcon.setImageDrawable( drawable );
            // Phone number / sender name
            binding.phoneNumber.setText( rule.phoneNumber );
            // Timestamp
            final String ts = DateUtils.formatDateTime( rule.addedAt );
            binding.ruleAddedAt.setText( rule.type == RuleEntity.TYPE_BLACKLIST
                ? context.getString( R.string.blacklist_blocked_at, ts )
                : ts );

            // Indicators (only for Blacklist)
            if( rule.type == RuleEntity.TYPE_BLACKLIST ) {
                binding.indicatorSms.setVisibility( rule.blockSms ? VISIBLE : INVISIBLE );
                binding.indicatorCalls.setVisibility( rule.blockCalls ? VISIBLE : INVISIBLE );
            } else {
                binding.indicatorSms.setVisibility( GONE );
                binding.indicatorCalls.setVisibility( GONE );
            }

            // Swipe delete button
            binding.ruleDeleteBtn.setOnClickListener( v -> listener.onItemRemove( rule ));
        }

        private void shortClickListener() {
            final RuleEntity rule = getItem( getBindingAdapterPosition() );
            listener.onRuleEdit( rule );
        }

        private void swipeStateListener( int newState, int revealGravity ) {
            if( newState == STATE_SWIPE_PRIMARY_ACTION ) {
                final int position = getBindingAdapterPosition();
                if( position != RecyclerView.NO_POSITION ) {
                    final RuleEntity rule = getItem( position );
                    if( revealGravity == Gravity.END ) {
                        listener.onItemRemove( rule );
                    }
                }
                itemView.postDelayed( () -> binding.itemLayout.setSwipeState( STATE_CLOSED, revealGravity ), 500 );
            }
        }
    }

    /* Adapter */

    private static final DiffUtil.ItemCallback<RuleEntity> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull RuleEntity a, @NonNull RuleEntity b ) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame( @NonNull RuleEntity a, @NonNull RuleEntity b ) {
            return a.phoneNumber.equals( b.phoneNumber )
                && a.type == b.type
                && a.blockCalls == b.blockCalls
                && a.blockSms == b.blockSms
                && a.addedAt == b.addedAt;
        }
    };

    private final Context context;
    private final LayoutInflater layoutInflater;
    private final OnRuleActionListener listener;

    private final int iconTextColor;
    private final int iconBgColor;

    public RulesAdapter( @NonNull Context context, OnRuleActionListener listener ) {
        super( DIFF_CALLBACK );
        this.context = context;
        this.layoutInflater = LayoutInflater.from( context );
        this.listener = listener;
        this.iconTextColor = ContextCompat.getColor( context, R.color.contact_initials );
        this.iconBgColor = ContextCompat.getColor( context, R.color.contact_background );
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType) {
        return new ViewHolder( RuleItemBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull ViewHolder holder, int position ) {
        holder.bind( getItem(position), position, getItemCount() );
    }
}
