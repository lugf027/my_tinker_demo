package io.github.lugf027.mytinkerdemo.ui.settings;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import io.github.lugf027.mytinkerdemo.databinding.FragmentSettingsBinding;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SettingsViewModel viewModel;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) viewModel.applyPatch();
            });

    public View onCreateView(@NonNull LayoutInflater inflater,
            ViewGroup container, Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);

        binding = FragmentSettingsBinding.inflate(inflater, container, false);

        // 绑定补丁状态文本
        viewModel.getPatchInfo().observe(getViewLifecycleOwner(),
                info -> binding.textPatchInfo.setText(info));

        // 绑定补丁路径输入框
        viewModel.getPatchPath().observe(getViewLifecycleOwner(), path -> {
            if (!path.equals(binding.editPatchPath.getText().toString())) {
                binding.editPatchPath.setText(path);
            }
        });
        binding.editPatchPath.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                viewModel.setPatchPath(s.toString());
            }
        });

        // 应用补丁按钮
        binding.btnApplyPatch.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                    ContextCompat.checkSelfPermission(requireContext(),
                            Manifest.permission.READ_EXTERNAL_STORAGE)
                            != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
            } else {
                viewModel.applyPatch();
            }
        });

        // 清除补丁按钮
        binding.btnCleanPatch.setOnClickListener(v -> viewModel.cleanPatches());

        // 刷新状态按钮
        binding.btnRefreshStatus.setOnClickListener(v -> viewModel.refreshPatchInfo());

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
