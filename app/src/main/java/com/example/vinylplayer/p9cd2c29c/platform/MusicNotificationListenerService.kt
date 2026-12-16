package com.example.vinylplayer.p9cd2c29c.platform

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.widget.RemoteViews
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationLyricPayload(
    val packageName: String,
    val title: String,
    val text: String,
    val ticker: String,
    val remoteStrings: List<String> = emptyList(),
    val album: String = "",
    val coverBitmap: Bitmap? = null,
    val timestampMs: Long = System.currentTimeMillis(),
)

class MusicNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        refreshActiveMusicNotifications()
    }

    override fun onListenerDisconnected() {
        _isConnected.value = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null && isMediaOrSupportedNotification(sbn)) {
            extractLyricPayload(sbn)?.let { payload ->
                _latestLyricPayload.value = payload
            }
        }
    }

    private fun refreshActiveMusicNotifications() {
        runCatching {
            activeNotifications?.firstOrNull { isMediaOrSupportedNotification(it) }
                ?.let { sbn ->
                    extractLyricPayload(sbn)?.let { _latestLyricPayload.value = it }
                }
        }
    }

    private fun isMediaOrSupportedNotification(sbn: StatusBarNotification): Boolean {
        if (isSupportedMusicPackage(sbn.packageName)) return true
        val notification = sbn.notification ?: return false
        val extras = notification.extras
        val hasMediaSession = extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
        return hasMediaSession || notification.category == Notification.CATEGORY_TRANSPORT
    }

    private fun extractLyricPayload(sbn: StatusBarNotification): NotificationLyricPayload? {
        val notification = sbn.notification ?: return null
        val extras = notification.extras

        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty().trim()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty().trim()
        val ticker = notification.tickerText?.toString().orEmpty().trim()

        val remoteStrings = mutableListOf<String>()
        extractStringsFromRemoteViews(notification.contentView, remoteStrings)
        extractStringsFromRemoteViews(notification.bigContentView, remoteStrings)
        extractStringsFromRemoteViews(notification.headsUpContentView, remoteStrings)
        extractStringsFromRemoteViews(notification.tickerView, remoteStrings)

        val displayText = when {
            bigText.isNotBlank() && bigText != text -> bigText
            text.isNotBlank() -> text
            subText.isNotBlank() -> subText
            else -> ""
        }

        val coverBitmap = runCatching {
            (extras?.getParcelable(Notification.EXTRA_LARGE_ICON) as? Bitmap)
                ?: (extras?.getParcelable(Notification.EXTRA_LARGE_ICON_BIG) as? Bitmap)
                ?: (extras?.getParcelable(Notification.EXTRA_PICTURE) as? Bitmap)
                ?: notification.getLargeIcon()?.loadDrawable(this)?.let { drawable ->
                    if (drawable is BitmapDrawable) {
                        drawable.bitmap
                    } else {
                        val bmp = Bitmap.createBitmap(
                            drawable.intrinsicWidth.coerceAtLeast(1),
                            drawable.intrinsicHeight.coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888,
                        )
                        val c = android.graphics.Canvas(bmp)
                        drawable.setBounds(0, 0, c.width, c.height)
                        drawable.draw(c)
                        bmp
                    }
                }
        }.getOrNull()

        if (title.isBlank() && displayText.isBlank() && ticker.isBlank() && remoteStrings.isEmpty() && coverBitmap == null) {
            return null
        }

        return NotificationLyricPayload(
            packageName = sbn.packageName,
            title = title,
            text = displayText,
            ticker = ticker,
            remoteStrings = remoteStrings,
            album = subText,
            coverBitmap = coverBitmap,
            timestampMs = sbn.postTime,
        )
    }

    private fun extractStringsFromRemoteViews(rv: RemoteViews?, outList: MutableList<String>) {
        if (rv == null) return
        runCatching {
            val actionsField = RemoteViews::class.java.getDeclaredField("mActions")
            actionsField.isAccessible = true
            val actions = actionsField.get(rv) as? List<*> ?: return@runCatching
            for (action in actions) {
                if (action == null) continue
                val actionClass = action.javaClass
                for (field in actionClass.declaredFields) {
                    field.isAccessible = true
                    val value = field.get(action)
                    if (value is CharSequence) {
                        val s = value.toString().trim()
                        if (s.length in 2..100 && !outList.contains(s)) {
                            outList.add(s)
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val NETEASE_PACKAGE = "com.netease.cloudmusic"
        const val QQ_MUSIC_PACKAGE = "com.tencent.qqmusic"
        const val SODA_MUSIC_PACKAGE = "com.luna.music"

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _latestLyricPayload = MutableStateFlow<NotificationLyricPayload?>(null)
        val latestLyricPayload: StateFlow<NotificationLyricPayload?> = _latestLyricPayload.asStateFlow()

        fun isSupportedMusicPackage(packageName: String?): Boolean {
            return packageName == NETEASE_PACKAGE ||
                packageName == QQ_MUSIC_PACKAGE ||
                packageName == SODA_MUSIC_PACKAGE
        }

        fun componentName(context: Context): ComponentName {
            return ComponentName(context, MusicNotificationListenerService::class.java)
        }
    }
}
