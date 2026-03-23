package io.github.lugf027.mytinkerdemo.ui.settings;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import io.github.lugf027.mytinkerdemo.databinding.FragmentSettingsBinding;
import io.github.lugf027.mytinkerdemo.ui.settings.SettingsViewModel.PatchSourceState;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SettingsViewModel viewModel;

    // ── 文件选择器（SAF） ──────────────────────────────────────────────────────
    private final ActivityResultLauncher<String[]> pickFileLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    viewModel.onLocalFileSelected(uri);
                }
            });

    // ── Fragment 生命周期 ──────────────────────────────────────────────────────

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
            ViewGroup container, Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
        binding = FragmentSettingsBinding.inflate(inflater, container, false);

        setupObservers();
        setupClickListeners();

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // ── Observer ──────────────────────────────────────────────────────────────

    private void setupObservers() {
        // Tinker 状态
        viewModel.getPatchInfo().observe(getViewLifecycleOwner(),
                info -> binding.textPatchInfo.setText(info));

        // 原始来源标签
        viewModel.getSourceLabel().observe(getViewLifecycleOwner(), label -> {
            if (!TextUtils.isEmpty(label)) {
                binding.textSourcePath.setText(label);
            }
        });

        // 缓存路径
        viewModel.getCachedPatchPath().observe(getViewLifecycleOwner(), path -> {
            if (!TextUtils.isEmpty(path)) {
                binding.textCachedPath.setText(path);
            }
        });

        // 来源状态机
        viewModel.getSourceState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state == PatchSourceState.LOADING;
            boolean ready   = state == PatchSourceState.READY;

            // 进度条
            binding.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);

            // 信息卡片
            boolean showCard = state == PatchSourceState.READY
                    || state == PatchSourceState.ERROR
                    || state == PatchSourceState.LOADING;
            binding.cardPatchInfo.setVisibility(showCard ? View.VISIBLE : View.GONE);

            // 就绪 badge
            binding.textReadyBadge.setVisibility(ready ? View.VISIBLE : View.GONE);

            // 应用补丁按钮
            binding.btnApplyPatch.setEnabled(ready);
        });

        // 错误消息
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (!TextUtils.isEmpty(msg)) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ── Click listeners ───────────────────────────────────────────────────────

    private void setupClickListeners() {

        // 从本地文件系统选择
        binding.btnPickFile.setOnClickListener(v -> {
            hideUrlInput();
            // 打开系统文件选择器，筛选 .apk 文件
            pickFileLauncher.launch(new String[]{"application/vnd.android.package-archive",
                    "application/octet-stream"});
        });

        // 展开 / 收起 URL 输入框
        binding.btnEnterUrl.setOnClickListener(v -> toggleUrlInput());

        // 确认下载
        binding.btnConfirmUrl.setOnClickListener(v -> {
            String url = getUrlText();
            if (TextUtils.isEmpty(url)) {
                Toast.makeText(requireContext(), "请输入 URL", Toast.LENGTH_SHORT).show();
                return;
            }
            hideUrlInput();
            viewModel.onUrlEntered(url);
        });

        // 应用补丁
        binding.btnApplyPatch.setOnClickListener(v -> viewModel.applyPatch());

        // 清除补丁
        binding.btnCleanPatch.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("清除补丁")
                    .setMessage("确认清除所有已合成补丁？重启后恢复原始版本。")
                    .setPositiveButton("清除", (d, w) -> viewModel.cleanPatches())
                    .setNegativeButton("取消", null)
                    .show();
        });

        // 刷新状态
        binding.btnRefreshStatus.setOnClickListener(v -> viewModel.refreshPatchInfo());
    }

    // ── URL 输入框辅助 ────────────────────────────────────────────────────────

    private void toggleUrlInput() {
        boolean visible = binding.layoutUrlInput.getVisibility() == View.VISIBLE;
        if (visible) {
            hideUrlInput();
        } else {
            binding.layoutUrlInput.setVisibility(View.VISIBLE);
            binding.btnConfirmUrl.setVisibility(View.VISIBLE);
            binding.editUrl.requestFocus();
        }
    }

    private void hideUrlInput() {
        binding.layoutUrlInput.setVisibility(View.GONE);
        binding.btnConfirmUrl.setVisibility(View.GONE);
    }

    private String getUrlText() {
        if (binding.editUrl.getText() == null) return "";
        return binding.editUrl.getText().toString().trim();
    }
}
