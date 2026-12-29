package h.Hchat.hooks.core

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import h.Hchat.hooks.api.message.WeChatMessageApi
import h.Hchat.hooks.items.conversationtabs.ConversationTabsRuntime
import h.Hchat.hooks.items.customnotify.CustomNotificationRuntime
import h.Hchat.hooks.items.keywordnotify.KeywordNotificationRuntime
import h.Hchat.ui.miuix.AvatarMemoryCache
import java.lang.ref.WeakReference

internal object HchatMemoryTrimmer {
    private var appRef: WeakReference<Application>? = null
    private var callbacks: ComponentCallbacks2? = null

    @JvmStatic
    @Synchronized
    fun install(application: Application?) {
        if (application == null) return
        if (callbacks != null && appRef?.get() === application) return
        uninstall()
        val cb = object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                // 仅在进程退到后台或真正低内存时清理，避免前台使用期间反复清缓存造成解码抖动。
                if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
                    trimCaches()
                }
            }

            override fun onConfigurationChanged(newConfig: Configuration) = Unit

            override fun onLowMemory() {
                trimCaches()
            }
        }
        application.registerComponentCallbacks(cb)
        appRef = WeakReference(application)
        callbacks = cb
    }

    @JvmStatic
    @Synchronized
    fun uninstall() {
        val cb = callbacks ?: return
        callbacks = null
        val app = appRef?.get()
        appRef = null
        if (app != null) {
            runCatching { app.unregisterComponentCallbacks(cb) }
        }
    }

    @JvmStatic
    fun trimCaches() {
        runCatching { AvatarMemoryCache.clear() }
        runCatching { CustomNotificationRuntime.clearAvatarCache() }
        runCatching { KeywordNotificationRuntime.clearAvatarCache() }
        runCatching { ConversationTabsRuntime.clearBitmapCache() }
        runCatching { WeChatMessageApi.clearThumbCache() }
    }
}
