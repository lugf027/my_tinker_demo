package io.github.lugf027.mytinkerdemo;

import android.os.Build;
import android.util.Log;

import com.tencent.tinker.lib.service.DefaultTinkerResultService;
import com.tencent.tinker.lib.service.PatchResult;

/**
 * 补丁合成结果回调 Service（运行于独立 :tinker_patch 进程）。
 *
 * <p>Tinker 在独立进程中完成 dex/res 合成后，通过此 Service 将结果通知主进程。
 * 在此可实现自动重启、上报合成结果到服务端等业务逻辑。
 *
 * <p><b>dexopt 失败的特殊处理：</b><br>
 * Android 10+ 的 Hidden API 限制会导致 {@code TinkerDexOptimizer} 在尝试调用
 * {@code IPackageManager$Stub#performDexOptSecondary} 时抛出
 * {@code IllegalStateException}，进而使 {@code result.isSuccess = false}。<br>
 * 但 Android 5.0+（ART 运行时）并不需要 {@code .odex} 预优化，{@code .dex}
 * 文件可由 ART 直接 JIT 编译执行。因此在 ART 设备上，即使 dexopt 失败，
 * 仍应重启进程，让 Tinker 在下次启动时加载已合成的 dex 差分结果。
 */
public class ResultServiceImpl extends DefaultTinkerResultService {

    private static final String TAG = "TinkerResult";

    @Override
    public void onPatchResult(PatchResult result) {
        if (result == null) {
            Log.e(TAG, "onPatchResult: result is null");
            return;
        }

        Log.i(TAG, "onPatchResult: " + result.toString());

        if (result.isSuccess) {
            // 补丁合成完全成功：删除临时原始补丁文件并重启
            deleteRawPatchFile(new java.io.File(result.rawPatchFilePath));
            Log.i(TAG, "Patch applied successfully, killing process to restart.");
            if (checkIfNeedKill(result)) {
                android.os.Process.killProcess(android.os.Process.myPid());
            }
        } else {
            // 合成失败
            Log.e(TAG, "Patch apply reported failure: " + result.e);

            // ART（Android 5.0 / API 21+）不依赖 dexopt 预编译，.dex 文件可直接
            // 由 ART JIT 加载。Android 10+ Hidden API 限制会误报 dexopt 失败，
            // 但 dex 差分文件实际已写入磁盘。此处主动重启，让 Tinker 在下次
            // 冷启动时重新尝试加载补丁；若补丁真正损坏，Tinker 安全模式会在
            // 连续失败 3 次后自动回退，不会造成崩溃循环。
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                Log.w(TAG, "ART runtime detected: restarting anyway so Tinker can "
                        + "attempt to load the patch on next cold start.");
                if (checkIfNeedKill(result)) {
                    android.os.Process.killProcess(android.os.Process.myPid());
                } else {
                    // checkIfNeedKill 返回 false 说明无需杀进程，直接忽略
                    Log.w(TAG, "checkIfNeedKill returned false; skipping restart.");
                }
            }
        }
    }
}
