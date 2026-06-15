package ua.cv.westward.blocker.ui.rules;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import ua.cv.westward.blocker.model.entity.RuleEntity;

public class RulesPagerAdapter extends FragmentStateAdapter {

    public RulesPagerAdapter( @NonNull Fragment fragment ) {
        super( fragment );
    }

    @NonNull
    @Override
    public Fragment createFragment( int position ) {
        return RulesListFragment.newInstance( position == 0
            ? RuleEntity.TYPE_BLACKLIST
            : RuleEntity.TYPE_WHITELIST );
    }

    @Override
    public int getItemCount() {
        return 2;
    }
}
