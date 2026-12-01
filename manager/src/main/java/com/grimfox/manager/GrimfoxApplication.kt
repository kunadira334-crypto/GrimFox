package com.grimfox.manager

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import coil.Coil
import coil.ImageLoader
import com.topjohnwu.superuser.Shell
import com.grimfox.adb.AdbPairingService
import com.grimfox.api.Grimfox
import com.grimfox.api.core.GrimfoxSettings
import com.grimfox.shell.GrimBroker
import com.grimfox.manager.adb.AdbStarter
import com.grimfox.manager.adb.AdbStateInfo
import com.grimfox.manager.data.GrimshLauncher
import kotlin.concurrent.thread
import com.grimfox.api.core.Engine
import com.grimfox.manager.ui.util.RawAppIconFetcher
import com.grimfox.manager.ui.util.RawAppIconKeyer
import com.grimfox.manager.ui.util.createShellBuilder
import okhttp3.Cache
import okhttp3.OkHttpClient
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.io.File
import java.util.Locale

class GrimfoxApplication : Engine() {
    companion object {
        lateinit var grimfoxApp: GrimfoxApplication

        init {
//            logd("ShizukuApplication", "init")
            Shell.enableLegacyStderrRedirection = true
            Shell.enableVerboseLogging = BuildConfig.DEBUG

            if (Build.VERSION.SDK_INT >= 28) {
                HiddenApiBypass.setHiddenApiExemptions("")
            }
        }
    }

    lateinit var okhttpClient: OkHttpClient

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        grimfoxApp = this
        GrimfoxSettings.initialize(grimfoxApp)
        // The default shell runs our libgrimsh.so (found through applicationInfo, so not before
        // this point). Its broker hands out the binder we already hold, never a broadcast to
        // ourselves, which could wait behind a main thread blocked on that same shell.
        GrimBroker.start(this) { Grimfox.getBinder() }
        Shell.setDefaultBuilder(createShellBuilder())
        // The server writes /sdcard/grimfox/grimsh for us; with it back after an update, the
        // launcher gets the new libgrimsh.so path before anyone opens the card that offers it.
        Grimfox.addBinderReceivedListenerSticky {
            thread(name = "grimsh-launcher") { GrimshLauncher.ensure(this) }
        }
    }

    @SuppressLint("ResourceType")
    override fun onCreate() {
        super.onCreate()

        val context = this
        // Activation from the pairing notification takes the same steps as from the app.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            AdbPairingService.starter = { ctx, port ->
                var info: AdbStateInfo? = null
                AdbStarter.startAdbClient(ctx, port) { info = it }
                if (info is AdbStateInfo.Success) Result.success(Unit)
                else Result.failure(IllegalStateException(info?.message))
            }
        }

        // App icons load raw from each APK's resources (same engine as AXGC).
        Coil.setImageLoader(
            ImageLoader.Builder(context)
                .components {
                    add(RawAppIconKeyer())
                    add(RawAppIconFetcher.Factory())
                }
                .build()
        )


        okhttpClient =
            OkHttpClient.Builder().cache(Cache(File(cacheDir, "okhttp"), 10 * 1024 * 1024))
                .addInterceptor { block ->
                    block.proceed(
                        block.request().newBuilder()
                            .header("User-Agent", "GrimFox/${BuildConfig.VERSION_CODE}")
                            .header("Accept-Language", Locale.getDefault().toLanguageTag()).build()
                    )
                }.build()
    }
}