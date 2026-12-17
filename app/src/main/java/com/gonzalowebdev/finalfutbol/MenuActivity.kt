package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class MenuActivity : Activity() {

    private class Item(
        val key: String,
        val title: String,
        val short: String,
        val long: String,
        val tag: String,
        val color: Int,
        val target: Class<*>
    )

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)
    }

    override fun onResume() {
        super.onResume()
        setContentView(Ui.screen(this, build()))
    }

    private fun items() = listOf(
        Item(Scores.PHOTO, "¿QUIÉN ES?", "Adiviná por la foto",
            "Mirá la foto y elegí entre tres nombres. Cada acierto suma puntos.",
            "FOTO", Ui.posColor("GK"), MainActivity::class.java),
        Item(Scores.CAREER, "TRAYECTORIA", "Adiviná por los clubes",
            "Mirá los escudos de los clubes donde jugó y elegí al jugador.",
            "CLUBES", Ui.posColor("CB"), CareerActivity::class.java),
        Item(Scores.CONTEXTO, "CONTEXTO FUTBOLERO", "Encontrá al jugador secreto",
            "Probá jugadores: cuanto más cerca del secreto, más caliente.",
            "CALOR", Ui.posColor("CF"), ContextoActivity::class.java),
        Item("ranking", "RANKING", "Tus mejores puntajes",
            "Tus mejores partidas en cada modalidad.",
            "TOP", Ui.GOLD, RankingActivity::class.java),
        Item("options", "OPCIONES", "Dificultad y jugadores",
            "Elegí la dificultad y el tipo de jugadores, o borrá tu ranking.",
            "AJUSTES", Ui.CAPTION, OptionsActivity::class.java)
    )

    private fun build(): View {
        val all = items()
        val last = Settings.lastMode(this)
        val selected = all.first { it.key == last }

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(HeaderBar(this, "Final Fútbol", "ELEGÍ UN MODO DE JUEGO", null),
            LinearLayout.LayoutParams(MATCH, WRAP))

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(12), dp(6), dp(12), dp(14))

        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        all.forEachIndexed { i, it -> list.addView(row(i + 1, it, it.key == last)) }
        content.addView(list, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val bar = Ui.messageBar(this)
        bar.textSize = 14f
        val best = Scores.best(this, selected.key)
        bar.text = if (best == null) selected.long
            else selected.long + "\nTU MEJOR: " + best + " " + Scores.unit(selected.key)
        val blp = LinearLayout.LayoutParams(MATCH, WRAP)
        blp.topMargin = dp(8)
        content.addView(bar, blp)

        val scopes = LinearLayout(this)
        scopes.orientation = LinearLayout.HORIZONTAL
        val a = LinearLayout.LayoutParams(0, WRAP, 1f)
        a.rightMargin = dp(6)
        scopes.addView(scopeButton("TODO EL MUNDO", "world"), a)
        scopes.addView(scopeButton("FÚTBOL ARGENTINO", "ar"), LinearLayout.LayoutParams(0, WRAP, 1f))
        val slp = LinearLayout.LayoutParams(MATCH, WRAP)
        slp.topMargin = dp(8)
        content.addView(scopes, slp)

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.addView(content, FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        return root
    }

    private fun row(n: Int, item: Item, selected: Boolean): View {
        val r = ModeRow(this, n, item.title, item.short, item.tag, item.color, selected)
        r.minimumHeight = dp(64)
        r.setOnClickListener {
            if (item.key == Scores.PHOTO || item.key == Scores.CAREER || item.key == Scores.CONTEXTO) {
                Settings.setLastMode(this, item.key)
            }
            startActivity(Intent(this, item.target))
        }
        val lp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        lp.bottomMargin = dp(6)
        r.layoutParams = lp
        return r
    }

    private fun scopeButton(label: String, value: String): TextView {
        val on = Settings.scope(this) == value
        val tv = TextView(this)
        tv.text = label
        tv.typeface = Ui.title
        tv.textSize = 14f
        tv.gravity = Gravity.CENTER
        tv.isClickable = true
        tv.setPadding(dp(8), dp(11), dp(8), dp(11))
        tv.background = if (on) Ui.rowSelected(this) else Ui.rowNormal(this)
        tv.setTextColor(if (on) Ui.INK_DARK else Color.WHITE)
        tv.setOnClickListener {
            Settings.setScope(this, value)
            setContentView(Ui.screen(this, build()))
        }
        return tv
    }
}
