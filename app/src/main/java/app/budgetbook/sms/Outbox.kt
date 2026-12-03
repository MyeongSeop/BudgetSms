package app.budgetbook.sms

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

// Messages waiting to reach the server. Kept on disk so nothing is lost while offline or after a reboot.
object Outbox {
    private const val JOB_ID = 1

    private fun store(ctx: Context) = ctx.getSharedPreferences("outbox", Context.MODE_PRIVATE)

    private fun queue(ctx: Context): MutableList<String> {
        val a = JSONArray(store(ctx).getString("queue", "[]"))
        return MutableList(a.length()) { a.getString(it) }
    }

    private fun saveQueue(ctx: Context, q: List<String>) = store(ctx).edit().putString("queue", JSONArray(q).toString()).commit()

    @Synchronized
    fun add(ctx: Context, sender: String, text: String, receivedAt: Long): Boolean {
        val s = store(ctx)
        val o = JSONObject(s.getString("seen", "{}")!!)
        val seen = o.keys().asSequence().associateWith { o.getLong(it) }.toMutableMap()
        if (!Rules.remember(seen, "$sender\n$text", System.currentTimeMillis())) return false
        s.edit().putString("seen", JSONObject(seen as Map<*, *>).toString()).commit()
        saveQueue(ctx, queue(ctx) + Rules.format(sender, text, receivedAt))
        schedule(ctx)
        return true
    }

    @Synchronized
    fun size(ctx: Context) = queue(ctx).size

    @Synchronized
    private fun drop(ctx: Context, body: String) {
        val q = queue(ctx)
        q.remove(body)
        saveQueue(ctx, q)
    }

    fun lastResult(ctx: Context): String = store(ctx).getString("last", "아직 보낸 적 없음")!!

    private fun setLast(ctx: Context, s: String) = store(ctx).edit().putString("last", s).apply()

    // Sends everything queued, oldest first. Returns true when the queue is empty.
    // Runs on a background thread (SendJob); only one job runs at a time, so no double sends.
    fun flush(ctx: Context): Boolean {
        val url = Prefs(ctx).url
        if (url.isBlank()) return false
        for (body in synchronized(this) { queue(ctx) }) {
            val code = post(url, body)
            setLast(ctx, "${java.text.DateFormat.getDateTimeInstance().format(System.currentTimeMillis())} · ${describe(code)}")
            if (!Rules.done(code)) return false
            drop(ctx, body)
        }
        return true
    }

    fun describe(code: Int) = when {
        code in 200..299 -> "성공"
        code == 404 -> "실패: 주소나 비밀 문자열을 확인하세요 (404)"
        code < 0 -> "실패: 네트워크 오류, 나중에 다시 보내요"
        else -> "실패 ($code)"
    }

    // Returns the HTTP status, or -1 when the request never completed.
    fun post(url: String, body: String): Int = try {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 15_000
            c.readTimeout = 15_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            c.responseCode
        } finally {
            c.disconnect()
        }
    } catch (e: IOException) {
        -1
    } catch (e: IllegalArgumentException) {
        -1 // malformed URL in settings
    }

    // Runs SendJob once the network is up; the system retries with backoff while it reports failure.
    fun schedule(ctx: Context) {
        val job = JobInfo.Builder(JOB_ID, ComponentName(ctx, SendJob::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true)
            .build()
        ctx.getSystemService(JobScheduler::class.java).schedule(job)
    }
}
