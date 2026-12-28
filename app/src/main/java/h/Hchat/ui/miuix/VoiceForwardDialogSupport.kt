package h.Hchat.ui.miuix

import android.app.Activity

/** 等对话框关闭后的下一帧再继续上层操作，兼容上游视频转语音的调用方式。 */
internal fun postAfterDialogClose(activity: Activity, action: () -> Unit) {
    val decor = activity.window?.decorView ?: return
    decor.postOnAnimation {
        if (!activity.isFinishing && !activity.isDestroyed) action()
    }
}
