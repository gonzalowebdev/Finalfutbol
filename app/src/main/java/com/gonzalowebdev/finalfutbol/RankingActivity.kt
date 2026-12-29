package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class RankingActivity : Activity() {

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(HeaderBar(this, "Ranking", "TUS MEJORES PARTIDAS", null), LinearLayout.LayoutParams(MATCH, WRAP))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(4), dp(12), dp(8))
        section(body, "¿QUIÉN ES?", Scores.PHOTO)
        section(body, "TRAYECTORIA", Scores.CAREER)
        section(body, "CONTEXTO FUTBOLERO", Scores.CONTEXTO)
        section(body, "1 X 1", Scores.ONEBYONE)
        section(body, "TEAMMATES", Scores.PYRAMID)
        section(body, "PARTIDO DESPEDIDA", Scores.FAREWELL)
        section(body, "DOBLE CASACA", Scores.DOUBLE)
        section(body, "4 3 3", Scores.FORMATION)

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

    private fun section(body: LinearLayout, title: String, mode: String) {
        val head = Ui.sectionHead(this, title, Ui.ACCENT)
        val hlp = LinearLayout.LayoutParams(MATCH, WRAP)
        hlp.topMargin = dp(10)
        hlp.bottomMargin = dp(6)
        body.addView(head, hlp)
        val entries = Scores.list(this, mode)
        if (entries.isEmpty()) {
            val none = label("SIN PARTIDAS TODAVÍA", 14f, Ui.CAPTION)
            none.gravity = Gravity.CENTER
            none.setPadding(dp(8), dp(14), dp(8), dp(14))
            none.background = Ui.infoBg(this)
            body.addView(none, LinearLayout.LayoutParams(MATCH, WRAP))
            return
        }
        entries.forEachIndexed { i, e ->
            val lp = LinearLayout.LayoutParams(MATCH, WRAP)
            lp.bottomMargin = dp(4)
            body.addView(entryRow(i + 1, e, mode), lp)
        }
    }

    private fun levelColor(level: Int): Int = when (level) {
        1 -> Ui.posColor("DMF")
        3 -> Ui.posColor("CF")
        else -> Ui.posColor("GK")
    }

    private fun entryRow(n: Int, e: Scores.Entry, mode: String): View {
        val top = n == 1
        val fg = if (top) Ui.INK_DARK else Ui.TEXT
        val soft = if (top) Ui.SEL_SUB else Ui.INK_SOFT

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.minimumHeight = dp(46)
        row.setPadding(dp(18), dp(7), dp(22), dp(11))
        row.background = if (top) Ui.rowSelected(this) else Ui.rowNormal(this)

        val num = label(n.toString(), 20f, soft)
        num.gravity = Gravity.START
        row.addView(num, LinearLayout.LayoutParams(dp(26), WRAP))

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.addView(label(e.score.toString() + " " + Scores.unit(mode), 21f, fg))
        col.addView(label(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(e.ts)), 12f, soft))
        row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))

        row.addView(Ui.tag(this, Settings.levelName(e.level), levelColor(e.level), 66, 12f), LinearLayout.LayoutParams(WRAP, WRAP))
        return row
    }
}
