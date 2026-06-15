package ua.cv.westward.blocker.ui.rules;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.RulesListFragmentBinding;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;

public class RulesListFragment extends Fragment implements RulesAdapter.OnRuleActionListener {

    private static final String ARG_TYPE = "type";

    private RulesListFragmentBinding binding;
    private RulesViewModel viewModel;
    private RulesAdapter adapter;
    private int type;

    public static RulesListFragment newInstance( int type ) {
        Bundle args = new Bundle();
        args.putInt( ARG_TYPE, type );
        RulesListFragment fragment = new RulesListFragment();
        fragment.setArguments( args );
        return fragment;
    }

    @Override
    public void onCreate( @Nullable Bundle savedInstanceState ) {
        super.onCreate( savedInstanceState );
        if( getArguments() != null ) {
            type = getArguments().getInt( ARG_TYPE );
        }
    }

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = RulesListFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        adapter = new RulesAdapter( requireContext(), this );
        binding.rulesList.setLayoutManager( new LinearLayoutManager( requireContext() ));
        binding.rulesList.addItemDecoration( new SegmentedListDecoration( requireContext() ));
        binding.rulesList.setAdapter( adapter );

        viewModel = new ViewModelProvider( requireParentFragment() ).get( RulesViewModel.class );
        viewModel.getRules( type ).observe( getViewLifecycleOwner(), list -> {
            adapter.submitList( list );
            binding.emptyView.setVisibility( (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE );
            binding.emptyView.setText( type == RuleEntity.TYPE_BLACKLIST 
                ? ua.cv.westward.blocker.R.string.no_blacklist_entries 
                : ua.cv.westward.blocker.R.string.no_whitelist_entries );
            binding.emptyView.setCompoundDrawablesWithIntrinsicBounds( 0, type == RuleEntity.TYPE_BLACKLIST
                ? R.drawable.ic_block_empty
                : R.drawable.ic_call_empty, 0, 0 );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onRuleEdit( @NonNull RuleEntity rule ) {
        ((RulesFragment) requireParentFragment()).showAddOrEditDialog( rule );
    }

    @Override
    public void onItemRemove( @NonNull RuleEntity rule ) {
        viewModel.post( ua.cv.westward.blocker.R.id.action_delete_number, rule );
    }
}
