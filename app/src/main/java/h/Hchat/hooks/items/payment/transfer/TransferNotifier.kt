package h.Hchat.hooks.items.payment.transfer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import java.io.File

class TransferNotifier(
    private val context: Context,
    private val tag: String,
    private val channelId: String,
    private val channelName: String
) {
    fun sendNotice(
        title: String,
        text: String,
        toastText: String,
        talker: String?,
        nativeUrl: String?,
        idSalt: Int,
        system: Boolean,
        toast: Boolean,
        sound: Boolean,
        vibrate: Boolean,
        soundUri: String
    ) {
        if (toast && toastText.isNotBlank()) {
            runCatching { Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show() }
        }
        if (!system) return
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= 24 && !manager.areNotificationsEnabled()) {
                h.Hchat.utils.HLog.e("$tag 通知失败: 微信通知权限已关闭")
                return
            }
            val id = "${channelId}_v${if (vibrate) 1 else 0}"
            if (Build.VERSION.SDK_INT >= 26) {
                val channel = NotificationChannel(id, channelName, NotificationManager.IMPORTANCE_HIGH).apply {
                    enableVibration(vibrate)
                    vibrationPattern = if (vibrate) longArrayOf(0, 180, 80, 180) else null
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
                if (manager.getNotificationChannel(id)?.importance == NotificationManager.IMPORTANCE_NONE) {
                    h.Hchat.utils.HLog.e("$tag 通知失败: $channelName 通知渠道已关闭")
                    return
                }
            }
            val icon = context.applicationInfo.icon.takeIf { it != 0 } ?: android.R.drawable.ic_dialog_info
            val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, id) else Notification.Builder(context)
            builder.setSmallIcon(icon)
                .setContentTitle(title)
                .setContentText(text)
                .setTicker(text)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setAutoCancel(true)
                .setPriority(Notification.PRIORITY_HIGH)
                .setDefaults(if (vibrate) Notification.DEFAULT_VIBRATE else 0)
            if (Build.VERSION.SDK_INT < 26) {
                builder.setSound(if (sound) resolveSoundUri(soundUri) else null)
                if (vibrate) builder.setVibrate(longArrayOf(0, 180, 80, 180))
            }
            buildChatIntent(talker)?.let(builder::setContentIntent)
            manager.notify(notificationId(nativeUrl, idSalt), builder.build())
            if (Build.VERSION.SDK_INT >= 26 && sound) {
                val ringtone = RingtoneManager.getRingtone(context, resolveSoundUri(soundUri))
                ringtone?.let {
                    it.play()
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                        { runCatching { if (it.isPlaying) it.stop() } },
                        3500L
                    )
                }
            }
        }.onFailure { h.Hchat.utils.HLog.e("$tag 通知失败: ${it.message}", it) }
    }

    private fun buildChatIntent(talker: String?): PendingIntent? {
        val home = Intent().setComponent(ComponentName(context.packageName, "com.tencent.mm.ui.LauncherUI"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val intents = if (!talker.isNullOrBlank()) {
            val chat = Intent().setComponent(ComponentName(context.packageName, "com.tencent.mm.ui.chatting.ChattingUI"))
                .putExtra("Chat_User", talker)
                .putExtra("Chat_Mode", 1)
                .putExtra("finish_direct", true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            arrayOf(home, chat)
        } else {
            arrayOf(home)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getActivities(context, notificationId(talker, 1), intents, flags)
    }

    private fun resolveSoundUri(value: String): Uri = runCatching {
        if (value.isBlank()) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        else if (value.contains("://")) Uri.parse(value) else Uri.fromFile(File(value))
    }.getOrElse { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) }

    private fun notificationId(value: String?, salt: Int): Int =
        ((value?.hashCode() ?: System.currentTimeMillis().toInt()) * 31 + salt) and 0x7fffffff
}
