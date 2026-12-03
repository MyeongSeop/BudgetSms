package app.budgetbook.sms

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Pure decisions, kept free of Android classes so they run in plain JVM unit tests.
object Rules {
    private const val DEDUPE_MS = 24 * 60 * 60 * 1000L

    fun parseList(s: String): List<String> = s.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    // No keywords means forward everything from the message apps.
    fun matches(text: String, keywords: List<String>) = keywords.isEmpty() || keywords.any { text.contains(it) }

    // What the server stores; the receive time helps Claude when the SMS itself has no date.
    fun format(sender: String, text: String, receivedAt: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zone).format(Instant.ofEpochMilli(receivedAt))
        return "$sender\n$text\n(수신 $time)"
    }

    // Message apps re-post the same notification (grouping, read state). Returns false if seen in the last day.
    fun remember(seen: MutableMap<String, Long>, key: String, now: Long): Boolean {
        seen.entries.removeIf { now - it.value > DEDUPE_MS }
        if (key in seen) return false
        seen[key] = now
        return true
    }

    // 2xx = stored; 400/413 = server will never accept it, so drop instead of retrying forever.
    fun done(code: Int) = code in 200..299 || code == 400 || code == 413
}
