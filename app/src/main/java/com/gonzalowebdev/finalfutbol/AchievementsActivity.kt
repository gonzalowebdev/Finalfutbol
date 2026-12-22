package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class AchievementsActivity : Activity() {

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)

        val have = Progress.unlockedIds(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(HeaderBar(this, "Logros", "${have.size} DE ${Progress.ACHS.size} DESBLOQUEADOS", null), LinearLayout.LayoutParams(MATCH, WRAP))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(8), dp(12), dp(8))
        Progress.ACHS.forEach { a ->
            val lp = LinearLayout.LayoutParams(MATCH, WRAP)
            lp.bottomMargin = dp(6)
            body.addView(row(a, a.id in have), lp)
        }

        val scroll = ScrollView(this)
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val back = Ui.button(this, "VOLVER")
        back.setOnClickListener { finish() }
        val blp = LinearLayout.LayoutParams(MATCH, WRAP)
        blp.setMargins(dp(12), dp(4), dp(12), dp(12))
        root.addView(back, blp)
        setContentView(Ui.screen(this, root))
    }

    private fun label(text: String, size: Float, color: Int): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.typeface = Ui.body
        tv.includeFontPadding = false
        tv.textSize = size
        tv.setTextColor(color)
        return tv
    }

    private fun row(a: Progress.Ach, done: Boolean): LinearLayout {
        val fg = if (done) Ui.INK_DARK else Ui.TEXT
        val soft = if (done) Ui.SEL_SUB else Ui.INK_SOFT
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.minimumHeight = dp(58)
        row.setPadding(dp(18), dp(9), dp(22), dp(13))
        row.background = if (done) Ui.rowSelected(this) else Ui.rowNormal(this)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.addView(label(a.title, 19f, fg))
        col.addView(label(a.desc, 13f, soft))
        row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))

        val right = if (done) "✓" else Math.min(Progress.stat(this, a.stat), a.goal).toString() + "/" + a.goal
        val r = label(right, if (done) 26f else 17f, soft)
        r.gravity = Gravity.END
        row.addView(r, LinearLayout.LayoutParams(WRAP, WRAP))
        return row
    }
}
