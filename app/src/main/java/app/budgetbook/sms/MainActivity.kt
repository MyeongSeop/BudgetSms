package app.budgetbook.sms

import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var prefs: Prefs
    private val url by lazy { findViewById<EditText>(R.id.url) }
    private val packages by lazy { findViewById<EditText>(R.id.packages) }
    private val keywords by lazy { findViewById<EditText>(R.id.keywords) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        // targetSdk 35 draws edge-to-edge; keep content clear of the status bar, nav bar and keyboard.
        findViewById<android.view.View>(R.id.root).setOnApplyWindowInsetsListener { v, insets ->
            val b = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsets.CONSUMED
        }

        url.setText(prefs.url)
        packages.setText(prefs.packages)
        keywords.setText(prefs.keywords)

        findViewById<Button>(R.id.access).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        findViewById<Button>(R.id.save).setOnClickListener { save() }
        findViewById<Button>(R.id.test).setOnClickListener { test() }
        findViewById<Button>(R.id.flush).setOnClickListener {
            Outbox.schedule(this)
            toast("네트워크가 연결되면 보내요")
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun save(): Boolean {
        val u = url.text.toString().trim()
        if (u.isNotEmpty() && !u.startsWith("https://")) {
            toast("주소는 https:// 로 시작해야 해요")
            return false
        }
        prefs.url = u
        prefs.packages = packages.text.toString().trim()
        prefs.keywords = keywords.text.toString().trim()
        if (Outbox.size(this) > 0) Outbox.schedule(this)
        toast("저장했어요")
        refresh()
        return true
    }

    // Sends one obvious non-payment message straight away; Claude will mark it skipped.
    private fun test() {
        if (!save() || prefs.url.isBlank()) return
        val target = prefs.url
        thread {
            val code = Outbox.post(target, "[연결 테스트] 가계부 문자 앱 연결 확인용이에요. 결제 문자가 아니니 skip 처리하세요.")
            runOnUiThread { toast("연결 테스트: ${Outbox.describe(code)}") }
        }
    }

    private fun refresh() {
        val granted = getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(ComponentName(this, PaymentListener::class.java))
        findViewById<TextView>(R.id.status).text = buildString {
            appendLine(if (granted) "✅ 알림 접근 허용됨" else "⚠️ 알림 접근을 허용해야 문자를 읽을 수 있어요")
            appendLine(if (prefs.url.isBlank()) "⚠️ 서버 주소를 입력하세요" else "✅ 서버 주소 설정됨")
            appendLine("대기 중: ${Outbox.size(this@MainActivity)}건")
            append("마지막 전송: ${Outbox.lastResult(this@MainActivity)}")
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
