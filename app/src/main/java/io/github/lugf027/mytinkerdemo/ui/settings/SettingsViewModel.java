package io.github.lugf027.mytinkerdemo.ui.settings;

import android.app.Application;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.lugf027.mytinkerdemo.TinkerManager;

public class SettingsViewModel extends AndroidViewModel {

    private static final String TAG = "SettingsViewModel";
    private static final String PATCH_CACHE_FILENAME = "patch_signed.apk";

    /** 下载/拷贝状态 */
    public enum PatchSourceState {
        IDLE,        // 未选择
        LOADING,     // 下载/拷贝中
        READY,       // 已就绪，cachedPatchFile 有效
        ERROR        // 失败
    }

    // ── LiveData ──────────────────────────────────────────────────────────────

    /** 当前补丁状态文本（Tinker 是否安装、是否加载） */
    private final MutableLiveData<String> mPatchInfo = new MutableLiveData<>();

    /** 原始补丁来源描述（本地路径 或 远程 URL），仅用于展示 */
    private final MutableLiveData<String> mSourceLabel = new MutableLiveData<>("");

    /** App 缓存目录中的补丁文件路径，下载/拷贝完成后更新 */
    private final MutableLiveData<String> mCachedPatchPath = new MutableLiveData<>("");

    /** 来源状态（用于控制进度条和按钮可用性） */
    private final MutableLiveData<PatchSourceState> mSourceState =
            new MutableLiveData<>(PatchSourceState.IDLE);

    /** 错误消息（LOADING→ERROR 时写入） */
    private final MutableLiveData<String> mErrorMessage = new MutableLiveData<>();

    // ── 内部状态 ──────────────────────────────────────────────────────────────

    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();

    public SettingsViewModel(@NonNull Application application) {
        super(application);
        refreshPatchInfo();
    }

    // ── 对外 LiveData ─────────────────────────────────────────────────────────

    public LiveData<String> getPatchInfo()      { return mPatchInfo; }
    public LiveData<String> getSourceLabel()    { return mSourceLabel; }
    public LiveData<String> getCachedPatchPath(){ return mCachedPatchPath; }
    public LiveData<PatchSourceState> getSourceState() { return mSourceState; }
    public LiveData<String> getErrorMessage()   { return mErrorMessage; }

    // ── 选择来源 ──────────────────────────────────────────────────────────────

    /**
     * 用户从系统文件选择器选中了本地文件（content:// URI）。
     * 将文件拷贝至 App 缓存目录后更新状态。
     */
    public void onLocalFileSelected(Uri uri) {
        String displayPath = uri.toString();
        // 尝试取更可读的 path 部分
        if (uri.getPath() != null) displayPath = uri.getPath();

        mSourceLabel.setValue(displayPath);
        mCachedPatchPath.setValue("");
        mSourceState.setValue(PatchSourceState.LOADING);

        final Uri finalUri = uri;
        mExecutor.execute(() -> {
            try {
                File dest = getCacheFile();
                copyUriToFile(finalUri, dest);
                postReady(dest.getAbsolutePath());
            } catch (IOException e) {
                Log.e(TAG, "copyUri failed", e);
                postError("拷贝文件失败：" + e.getMessage());
            }
        });
    }

    /**
     * 用户粘贴了远程 URL（http/https）。
     * 下载至 App 缓存目录后更新状态。
     */
    public void onUrlEntered(String rawUrl) {
        String url = rawUrl.trim();
        if (url.isEmpty()) {
            mErrorMessage.setValue("URL 不能为空");
            return;
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            mErrorMessage.setValue("仅支持 http / https 链接");
            return;
        }

        mSourceLabel.setValue(url);
        mCachedPatchPath.setValue("");
        mSourceState.setValue(PatchSourceState.LOADING);

        mExecutor.execute(() -> {
            try {
                File dest = getCacheFile();
                downloadToFile(url, dest);
                postReady(dest.getAbsolutePath());
            } catch (IOException e) {
                Log.e(TAG, "download failed", e);
                postError("下载失败：" + e.getMessage());
            }
        });
    }

    // ── Tinker 操作 ───────────────────────────────────────────────────────────

    /** 刷新 Tinker 状态 */
    public void refreshPatchInfo() {
        mPatchInfo.setValue(TinkerManager.getPatchInfo(getApplication()));
    }

    /** 应用缓存目录中的补丁 */
    public void applyPatch() {
        String path = mCachedPatchPath.getValue();
        if (path == null || path.isEmpty()) {
            mErrorMessage.setValue("请先选择补丁文件");
            return;
        }
        TinkerManager.applyPatch(getApplication(), path);
        refreshPatchInfo();
    }

    /** 清除已合成的补丁 */
    public void cleanPatches() {
        TinkerManager.cleanPatches(getApplication());
        refreshPatchInfo();
    }

    // ── 内部辅助 ──────────────────────────────────────────────────────────────

    /** 返回缓存目录中补丁文件的 File 对象 */
    private File getCacheFile() {
        return new File(getApplication().getCacheDir(), PATCH_CACHE_FILENAME);
    }

    /** 将 content:// URI 拷贝到目标文件 */
    private void copyUriToFile(Uri uri, File dest) throws IOException {
        try (InputStream in = getApplication().getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) throw new IOException("无法打开 URI 输入流");
            pipe(in, out);
        }
    }

    /** 从 HTTP/HTTPS URL 下载文件 */
    private void downloadToFile(String urlStr, File dest) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(15_000);
        conn.setReadTimeout(30_000);
        conn.setInstanceFollowRedirects(true);
        try {
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code);
            }
            try (InputStream in = conn.getInputStream();
                 OutputStream out = new FileOutputStream(dest)) {
                pipe(in, out);
            }
        } finally {
            conn.disconnect();
        }
    }

    /** 字节流管道 */
    private static void pipe(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[8192];
        int len;
        while ((len = in.read(buf)) != -1) {
            out.write(buf, 0, len);
        }
    }

    private void postReady(String path) {
        mCachedPatchPath.postValue(path);
        mSourceState.postValue(PatchSourceState.READY);
    }

    private void postError(String message) {
        mErrorMessage.postValue(message);
        mSourceState.postValue(PatchSourceState.ERROR);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        mExecutor.shutdown();
    }
}
