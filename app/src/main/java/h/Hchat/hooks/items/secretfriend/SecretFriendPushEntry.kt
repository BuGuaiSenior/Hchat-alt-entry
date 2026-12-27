package h.Hchat.hooks.items.secretfriend

import android.app.Application
import h.Hchat.hooks.core.HookRegistry
import h.Hchat.utils.KavaReflector

/**
 * :push 进程的轻量入口。Hchat 的普通 Feature 只在主进程加载，但密友的
 * 消息通知抑制必须同时挂在 :push 进程；这里只安装这一个最小通道。
 */
object SecretFriendPushEntry {
    private const val TAG = "[Hchat:SecretFriendPush]"

    @JvmStatic
    fun install(processName: String, hostClassLoader: ClassLoader) {
        if (!processName.contains(":push")) return
        runCatching {
            val onCreate = KavaReflector.findDeclaredMethod(Application::class.java, "onCreate")
                ?: error("Application#onCreate 未找到")
            HookRegistry.get().intercept(
                onCreate,
                "entry.secret_friend.push.app_create"
            ) { chain ->
                val result = chain.proceed()
                val app = chain.getThisObject() as? Application
                if (app != null) {
                    runCatching {
                        SecretFriendRuntime.init(app)
                        SecretFriendNotify.install(hostClassLoader)
                    }.onFailure {
                        SecretFriendLog.e("$TAG 通知抑制安装失败", it)
                    }
                }
                result
            }
        }.onFailure {
            SecretFriendLog.e("$TAG Application Hook 安装失败", it)
        }
    }
}
