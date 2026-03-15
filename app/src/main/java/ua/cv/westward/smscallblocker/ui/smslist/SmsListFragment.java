package ua.cv.westward.smscallblocker.ui.smslist;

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
import ua.cv.westward.smscallblocker.databinding.FragmentSmsListBinding;
import ua.cv.westward.smscallblocker.model.SmsMessage;
import ua.cv.westward.smscallblocker.viewmodel.SmsViewModel;

@AndroidEntryPoint
public class SmsListFragment extends Fragment implements SmsAdapter.OnSmsActionListener {

    private FragmentSmsListBinding binding;
    private SmsViewModel viewModel;
    private SmsAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSmsListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Hilt creates & injects the ViewModel automatically
        viewModel = new ViewModelProvider(this).get(SmsViewModel.class);

        adapter = new SmsAdapter(this);
        binding.rvSmsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSmsList.setAdapter(adapter);

        viewModel.receivedSms.observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            binding.tvEmptySms.setVisibility(
                    (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public void onDelete(SmsMessage msg) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_title)
                .setMessage(R.string.dialog_delete_sms_message)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    viewModel.deleteSms(msg);
                    Snackbar.make(binding.getRoot(), R.string.sms_deleted, Snackbar.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onBlock(SmsMessage msg) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_block_title)
                .setMessage(getString(R.string.dialog_block_message, msg.getSender()))
                .setPositiveButton(R.string.block, (d, w) -> {
                    viewModel.blockSender(msg.getSender());
                    Snackbar.make(binding.getRoot(),
                            getString(R.string.number_blocked, msg.getSender()),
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
