package app.budgetbook.sms

import android.app.Notification
import android.os.Bundle
import android.os.Parcelable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

// Forwards new message-app notifications that look like payment SMS.
class PaymentListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val prefs = Prefs(this)
        if (sbn.packageName !in Rules.parseList(prefs.packages)) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return // summary repeats the child notifications
        val (sender, text) = latestMessage(n.extras) ?: return
        if (!Rules.matches(text, Rules.parseList(prefs.keywords))) return
        Outbox.add(this, sender, text, sbn.postTime)
    }

    // Conversation-style notifications carry the whole thread; only the newest message is new.
    private fun latestMessage(ex: Bundle): Pair<String, String>? {
        val title = ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) ?: ex.getCharSequence(Notification.EXTRA_TITLE)
        val bundles = ex.getParcelableArray(Notification.EXTRA_MESSAGES, Parcelable::class.java)
        if (!bundles.isNullOrEmpty()) {
            val last = Notification.MessagingStyle.Message.getMessagesFromBundleArray(bundles).lastOrNull()
            val text = last?.text
            if (!text.isNullOrBlank()) return (last.senderPerson?.name ?: title ?: "").toString() to text.toString()
        }
        val text = ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT)
        if (text.isNullOrBlank()) return null
        return (title ?: "").toString() to text.toString()
    }
}
