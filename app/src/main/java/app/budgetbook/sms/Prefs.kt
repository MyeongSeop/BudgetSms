package app.budgetbook.sms

import android.content.Context

class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var url: String
        get() = p.getString("url", "")!!
        set(v) = p.edit().putString("url", v).apply()

    var packages: String
        get() = p.getString("packages", "com.samsung.android.messaging,com.google.android.apps.messaging")!!
        set(v) = p.edit().putString("packages", v).apply()

    var keywords: String
        get() = p.getString("keywords", "승인,취소")!!
        set(v) = p.edit().putString("keywords", v).apply()
}
