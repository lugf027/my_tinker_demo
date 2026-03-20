package io.github.lugf027.mytinkerdemo;

import android.app.Application;
import android.content.Context;
import android.content.Intent;

import com.tencent.tinker.anno.DefaultLifeCycle;
import com.tencent.tinker.lib.tinker.Tinker;
import com.tencent.tinker.lib.tinker.TinkerInstaller;
import com.tencent.tinker.entry.DefaultApplicationLike;
import com.tencent.tinker.loader.shareutil.ShareConstants;

/**
 * 应用的真实逻辑入口（替代传统 Application 子类）。
 *
 * <p>Tinker 要求将 Application 逻辑迁移到此类，由注解处理器自动生成壳
 * {@link MyApplication}（不要手动创建同名文件）。
 *
 * <p>{@link DefaultLifeCycle} 注解参数说明：
 * <ul>
 *   <li>application — 自动生成的壳 Application 全限定类名，必须与 AndroidManifest 中一致</li>
 *   <li>flags       — 启用的热修复能力，{@code TINKER_ENABLE_ALL} 表示全量支持</li>
 * </ul>
 */
@DefaultLifeCycle(
        application = "io.github.lugf027.mytinkerdemo.MyApplication",
        flags = ShareConstants.TINKER_ENABLE_ALL
)
public class MyApplicationLike extends DefaultApplicationLike {

    public MyApplicationLike(
            Application application,
            int tinkerFlags,
            boolean tinkerLoadVerifyFlag,
            long applicationStartElapsedTime,
            long applicationStartMillisTime,
            Intent tinkerResultIntent) {
        super(application, tinkerFlags, tinkerLoadVerifyFlag,
                applicationStartElapsedTime, applicationStartMillisTime, tinkerResultIntent);
    }

    /**
     * 在 {@link Application#onCreate()} 之后调用，所有原本在 Application.onCreate() 中的
     * 初始化逻辑均应迁移至此。
     */
    @Override
    public void onBaseContextAttached(Context base) {
        super.onBaseContextAttached(base);
        // 必须在 onBaseContextAttached 中安装，此时 MultiDex 尚未完成
        // 如使用了 MultiDex，改为 TinkerInstaller.installWithAsyncDexOpt(...)
        TinkerManager.installTinker(this);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // 在此处添加你的应用初始化逻辑（SDK 初始化、日志框架等）
    }

    /** 获取当前 Tinker 是否已成功安装 */
    public static boolean isTinkerInstalled() {
        return Tinker.isTinkerInstalled();
    }
}
