package ua.cv.westward.smscallblocker.ui.blacklist;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.FragmentBlacklistBinding;
import ua.cv.westward.smscallblocker.model.BlacklistEntry;
import ua.cv.westward.smscallblocker.viewmodel.BlacklistViewModel;

@AndroidEntryPoint
public class BlacklistFragment extends Fragment implements BlacklistAdapter.OnBlacklistActionListener {

    private FragmentBlacklistBinding binding;
    private BlacklistViewModel viewModel;
    private BlacklistAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBlacklistBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(BlacklistViewModel.class);

        adapter = new BlacklistAdapter(this);
        binding.rvBlacklist.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvBlacklist.setAdapter(adapter);

        viewModel.blacklist.observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            binding.tvEmptyBlacklist.setVisibility(
                    (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE);
        });

        binding.fabAddBlacklist.setOnClickListener(v -> showAddOrEditDialog(null));
    }

    private void showAddOrEditDialog(@Nullable BlacklistEntry existing) {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_add_blacklist, null);

        EditText        etNumber = dialogView.findViewById(R.id.etBlacklistNumber);
        EditText        etNote   = dialogView.findViewById(R.id.etBlacklistNote);
        MaterialCheckBox cbCalls = dialogView.findViewById(R.id.cbBlockCalls);
        MaterialCheckBox cbSms   = dialogView.findViewById(R.id.cbBlockSms);

        if (existing != null) {
            etNumber.setText(existing.getPhoneNumber());
            etNote.setText(existing.getNote());
            cbCalls.setChecked(existing.isBlockCalls());
            cbSms.setChecked(existing.isBlockSms());
        } else {
            cbCalls.setChecked(true);
            cbSms.setChecked(true);
        }

        int titleRes   = existing == null ? R.string.add_to_blacklist : R.string.edit_blacklist_entry;
        int confirmRes = existing == null ? R.string.add              : R.string.save;

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(titleRes)
                .setView(dialogView)
                .setPositiveButton(confirmRes, (d, w) -> {
                    String number = etNumber.getText().toString().trim();
                    if (TextUtils.isEmpty(number)) {
                        Snackbar.make(binding.getRoot(),
                                R.string.error_number_empty, Snackbar.LENGTH_SHORT).show();
                        return;
                    }
                    String  note       = etNote.getText().toString().trim();
                    boolean blockCalls = cbCalls.isChecked();
                    boolean blockSms   = cbSms.isChecked();

                    if (existing == null) {
                        viewModel.addEntry(number, blockCalls, blockSms, note);
                        Snackbar.make(binding.getRoot(),
                                getString(R.string.number_blocked, number),
                                Snackbar.LENGTH_SHORT).show();
                    } else {
                        existing.phoneNumber = number;
                        existing.blockCalls  = blockCalls;
                        existing.blockSms    = blockSms;
                        existing.note        = note;
                        viewModel.updateEntry(existing);
                        Snackbar.make(binding.getRoot(),
                                R.string.blacklist_updated, Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onEdit(BlacklistEntry entry)   { showAddOrEditDialog(entry); }

    @Override
    public void onRemove(BlacklistEntry entry) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_remove_title)
                .setMessage(getString(R.string.dialog_remove_message, entry.getPhoneNumber()))
                .setPositiveButton(R.string.remove, (d, w) -> {
                    viewModel.removeEntry(entry);
                    Snackbar.make(binding.getRoot(),
                            R.string.number_removed, Snackbar.LENGTH_SHORT).show();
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
