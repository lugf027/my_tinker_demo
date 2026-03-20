package io.github.lugf027.mytinkerdemo;

import android.util.Log;

import com.tencent.tinker.lib.service.DefaultTinkerResultService;
import com.tencent.tinker.lib.service.PatchResult;

/**
 * 补丁合成结果回调 Service（运行于独立 :tinker_patch 进程）。
 *
 * <p>Tinker 在独立进程中完成 dex/res 合成后，通过此 Service 将结果通知主进程。
 * 在此可实现自动重启、上报合成结果到服务端等业务逻辑。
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
            // 补丁合成成功，删除临时原始补丁文件（节省存储）
            deleteRawPatchFile(new java.io.File(result.rawPatchFilePath));

            // 合成成功后杀死进程，App 重启后即加载新补丁
            // 生产环境可改为「下次启动生效」，避免打断用户操作
            if (checkIfNeedKill(result)) {
                android.os.Process.killProcess(android.os.Process.myPid());
            }

            Log.i(TAG, "Patch applied successfully, killing process to restart.");
        } else {
            Log.e(TAG, "Patch apply failed: " + result.e);
        }
    }
}
