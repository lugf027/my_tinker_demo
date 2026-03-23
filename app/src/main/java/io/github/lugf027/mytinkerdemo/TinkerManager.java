package io.github.lugf027.mytinkerdemo;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.tencent.tinker.lib.listener.DefaultPatchListener;
import com.tencent.tinker.lib.patch.AbstractPatch;
import com.tencent.tinker.lib.patch.UpgradePatch;
import com.tencent.tinker.lib.reporter.DefaultLoadReporter;
import com.tencent.tinker.lib.reporter.DefaultPatchReporter;
import com.tencent.tinker.lib.tinker.Tinker;
import com.tencent.tinker.lib.tinker.TinkerApplicationHelper;
import com.tencent.tinker.lib.tinker.TinkerInstaller;
import com.tencent.tinker.lib.util.TinkerLog;
import com.tencent.tinker.entry.DefaultApplicationLike;

import java.io.File;

/**
 * Tinker 安装与补丁管理工具类。
 *
 * <p>功能清单：
 * <ul>
 *   <li>{@link #installTinker}  — 在 ApplicationLike 初始化阶段调用，完成 Tinker 注册</li>
 *   <li>{@link #applyPatch}     — 加载本地补丁文件（.apk）并触发合成流程</li>
 *   <li>{@link #cleanPatches}   — 清除所有已下发补丁，恢复原始版本</li>
 *   <li>{@link #getPatchInfo}   — 获取当前补丁状态摘要，用于 UI 展示</li>
 * </ul>
 */
public final class TinkerManager {

    private static final String TAG = "TinkerManager";

    private TinkerManager() {
    }

    // ── 安装 ──────────────────────────────────────────────────────────────

    /**
     * 初始化并安装 Tinker，需在 {@link MyApplicationLike#onBaseContextAttached} 中调用。
     */
    public static void installTinker(DefaultApplicationLike appLike) {
        if (Tinker.isTinkerInstalled()) {
            TinkerLog.w(TAG, "Tinker already installed, skip.");
            return;
        }
        TinkerInstaller.install(
                appLike,
                new DefaultLoadReporter(appLike.getApplication()),
                new DefaultPatchReporter(appLike.getApplication()),
                new DefaultPatchListener(appLike.getApplication()),
                ResultServiceImpl.class,
                new UpgradePatch()
        );
    }

    // ── 应用补丁 ──────────────────────────────────────────────────────────

    /**
     * 应用指定路径的补丁包。
     *
     * <p>补丁合成在独立进程中异步进行，合成成功后需要重启 App 才能生效。
     * 可通过 {@link ResultServiceImpl} 监听结果。
     *
     * @param context Context
     * @param patchPath 补丁 .apk 文件的绝对路径
     */
    public static void applyPatch(Context context, String patchPath) {
        if (!Tinker.isTinkerInstalled()) {
            showToast(context, "Tinker 未安装，无法应用补丁");
            Log.e(TAG, "applyPatch: Tinker not installed.");
            return;
        }
        File patchFile = new File(patchPath);
        if (!patchFile.exists()) {
            showToast(context, "补丁文件不存在：" + patchPath);
            Log.e(TAG, "applyPatch: patch file not found at " + patchPath);
            return;
        }
        Log.i(TAG, "applyPatch: " + patchFile.getAbsolutePath());
        TinkerInstaller.onReceiveUpgradePatch(context, patchPath);
        showToast(context, "补丁加载中，合成成功后重启即可生效");
    }

    // ── 清除补丁 ──────────────────────────────────────────────────────────

    /**
     * 清除所有已合成的补丁，恢复至原始 APK 状态。
     * 需要重启 App 后彻底生效。
     */
    public static void cleanPatches(Context context) {
        Tinker tinker = Tinker.with(context);
        if (tinker == null || !tinker.isTinkerLoaded()) {
            showToast(context, "当前无已加载的补丁");
            return;
        }
        tinker.cleanPatch();
        showToast(context, "补丁已清除，重启 App 后生效");
    }

    // ── 状态查询 ──────────────────────────────────────────────────────────

    /**
     * 返回当前补丁状态的可读摘要，适合直接展示在 UI 上。
     */
    public static String getPatchInfo(Context context) {
        if (!Tinker.isTinkerInstalled()) {
            Log.w(TAG, "getPatchInfo invalid: !Tinker.isTinkerInstalled()");
            return "Tinker 未安装";
        }
        Tinker tinker = Tinker.with(context);
        if (tinker == null) {
            Log.w(TAG, "getPatchInfo invalid: Tinker.with(context) == null");
            return "Tinker 实例为 null";
        }
        Log.i(TAG, "getPatchInfo isTinkerLoaded: " + tinker.isTinkerLoaded() +
                " PatchDirectory: " + tinker.getPatchDirectory() +
                " PatchInfoFile: " + tinker.getPatchInfoFile());

        StringBuilder sb = new StringBuilder();
        sb.append("Tinker 已安装\n");
        sb.append("补丁已加载：").append(tinker.isTinkerLoaded()).append("\n");
        if (tinker.isTinkerLoaded()) {
            sb.append("补丁目录：").append(tinker.getPatchDirectory()).append("\n");
        }
        return sb.toString().trim();
    }

    // ── 私有辅助 ──────────────────────────────────────────────────────────

    private static void showToast(Context context, String msg) {
        Toast.makeText(context.getApplicationContext(), msg, Toast.LENGTH_LONG).show();
    }
}
