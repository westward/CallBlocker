package ua.cv.westward.smscallblocker.ui.calllog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.FragmentCallLogBinding;
import ua.cv.westward.smscallblocker.model.CallLogEntry;
import ua.cv.westward.smscallblocker.viewmodel.CallLogViewModel;

@AndroidEntryPoint
public class CallLogFragment extends Fragment implements CallLogAdapter.OnCallActionListener {

    private FragmentCallLogBinding binding;
    private CallLogViewModel viewModel;
    private CallLogAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCallLogBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(CallLogViewModel.class);

        adapter = new CallLogAdapter(this);
        binding.rvCallLog.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCallLog.setAdapter(adapter);

        viewModel.allCalls.observe(getViewLifecycleOwner(), calls -> {
            adapter.submitList(calls);
            binding.tvEmptyCallLog.setVisibility(
                    (calls == null || calls.isEmpty()) ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public void onDelete(CallLogEntry entry) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_title)
                .setMessage(R.string.dialog_delete_call_message)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    viewModel.deleteCall(entry);
                    Snackbar.make(binding.getRoot(),
                            R.string.call_deleted, Snackbar.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onBlock(CallLogEntry entry) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_block_title)
                .setMessage(getString(R.string.dialog_block_message, entry.getPhoneNumber()))
                .setPositiveButton(R.string.block, (d, w) -> {
                    viewModel.blockCaller(entry.getPhoneNumber());
                    Snackbar.make(binding.getRoot(),
                            getString(R.string.number_blocked, entry.getPhoneNumber()),
                            Snackbar.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
