package io.github.lugf027.mytinkerdemo.ui.settings;

import android.app.Application;
import android.os.Environment;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tencent.tinker.lib.tinker.Tinker;

import java.io.File;

import io.github.lugf027.mytinkerdemo.TinkerManager;

public class SettingsViewModel extends AndroidViewModel {

    /** 默认演示用补丁路径（放在外部存储根目录，方便 adb push） */
    public static final String DEFAULT_PATCH_PATH =
            Environment.getExternalStorageDirectory().getAbsolutePath() + "/patch_signed.apk";

    private final MutableLiveData<String> mPatchInfo = new MutableLiveData<>();
    private final MutableLiveData<String> mPatchPath = new MutableLiveData<>(DEFAULT_PATCH_PATH);

    public SettingsViewModel(@NonNull Application application) {
        super(application);
        refreshPatchInfo();
    }

    public LiveData<String> getPatchInfo() {
        return mPatchInfo;
    }

    public LiveData<String> getPatchPath() {
        return mPatchPath;
    }

    public void setPatchPath(String path) {
        mPatchPath.setValue(path);
    }

    /** 刷新补丁状态文本 */
    public void refreshPatchInfo() {
        mPatchInfo.setValue(TinkerManager.getPatchInfo(getApplication()));
    }

    /** 应用补丁 */
    public void applyPatch() {
        String path = mPatchPath.getValue();
        TinkerManager.applyPatch(getApplication(), path != null ? path : DEFAULT_PATCH_PATH);
        refreshPatchInfo();
    }

    /** 清除补丁 */
    public void cleanPatches() {
        TinkerManager.cleanPatches(getApplication());
        refreshPatchInfo();
    }
}
