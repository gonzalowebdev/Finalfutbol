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

    private val MODES = setOf(Scores.PHOTO, Scores.CAREER, Scores.CONTEXTO, Scores.ONEBYONE, Scores.PYRAMID, Scores.FAREWELL, "database")

    private class Item(
        val key: String,
        val title: String,
        val short: String,
        val long: String,
        val icon: Int,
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
            "Mirá la foto y elegí entre tres nombres. Cada acierto suma puntos y rachas.",
            R.drawable.ic_mode_photo, Ui.posColor("GK"), MainActivity::class.java),
        Item(Scores.CAREER, "TRAYECTORIA", "Adiviná por los clubes",
            "Mirá los escudos de los clubes donde jugó y elegí al jugador.",
            R.drawable.ic_mode_clubs, Ui.posColor("CB"), CareerActivity::class.java),
        Item(Scores.CONTEXTO, "CONTEXTO FUTBOLERO", "Encontrá al jugador secreto",
            "Probá jugadores: cuanto más cerca del secreto, más caliente.",
            R.drawable.ic_mode_heat, Ui.posColor("CF"), ContextoActivity::class.java),
        Item(Scores.ONEBYONE, "1 X 1", "Nombrá todo el plantel",
            "Te toca un plantel, como Milan 08/09: nombrá a los que recuerdes y al tocar LISTO ves aciertos y errores.",
            R.drawable.ic_mode_squad, Ui.posColor("LB"), OneByOneActivity::class.java),
        Item("pyramid", "PIRÁMIDE", "Siete pistas, ganá puntos",
            "Te doy 7 compañeros del jugador oculto, del más difícil al más fácil. Cuanto antes lo adivines, más puntos.",
            R.drawable.ic_mode_pyramid, Ui.posColor("RW"), PyramidActivity::class.java),
        Item("farewell", "PARTIDO DESPEDIDA", "Armá el once de sus ex compañeros",
            "Te nombro un jugador: armá un once con compañeros de toda su carrera. Cada uno tiene que haber compartido club con él.",
            R.drawable.ic_mode_farewell, Ui.posColor("AM"), FarewellActivity::class.java),
        Item("database", "BASE DE DATOS", "Carrera completa de un jugador",
            "Escribí un jugador y mirá su carrera: cada club con sus años.",
            R.drawable.ic_mode_database, Ui.posColor("CM"), DatabaseActivity::class.java),
        Item("ranking", "RANKING", "Tus mejores puntajes",
            "Tus mejores partidas en cada modalidad.",
            R.drawable.ic_mode_top, Ui.GOLD, RankingActivity::class.java),
        Item("achievements", "LOGROS", "Medallas y XP extra",
            "Cumplí desafíos para desbloquear logros y ganar XP extra.",
            R.drawable.ic_mode_trophy, Ui.posColor("DMF"), AchievementsActivity::class.java),
        Item("options", "OPCIONES", "Dificultad, jugadores y sonido",
            "Elegí la dificultad, el tipo de jugadores y el sonido, o borrá tu ranking.",
            R.drawable.ic_mode_settings, Ui.CAPTION, OptionsActivity::class.java)
    )

    private fun build(): View {
        val all = items()
        val last = Settings.lastMode(this)
        val selected = all.firstOrNull { it.key == last } ?: all[0]

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(HeaderBar(this, "Final Fútbol", "ELEGÍ UN MODO DE JUEGO", null),
            LinearLayout.LayoutParams(MATCH, WRAP))

        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        list.setPadding(dp(12), dp(4), dp(12), dp(4))
        list.addView(levelBar(), LinearLayout.LayoutParams(MATCH, WRAP))
        all.forEach { item -> list.addView(row(item, item.key == selected.key)) }
        val scroll = ScrollView(this)
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val bottom = LinearLayout(this)
        bottom.orientation = LinearLayout.VERTICAL
        bottom.setPadding(dp(12), dp(4), dp(12), dp(14))

        val bar = Ui.messageBar(this)
        bar.textSize = 14f
        val best = Scores.best(this, selected.key)
        bar.text = if (best == null) selected.long
            else selected.long + "\nTU MEJOR: " + best + " " + Scores.unit(selected.key)
        bottom.addView(bar, LinearLayout.LayoutParams(MATCH, WRAP))

        val scopes = LinearLayout(this)
        scopes.orientation = LinearLayout.HORIZONTAL
        val a = LinearLayout.LayoutParams(0, WRAP, 1f)
        a.rightMargin = dp(6)
        scopes.addView(scopeButton("TODO EL MUNDO", "world"), a)
        scopes.addView(scopeButton("FÚTBOL ARGENTINO", "ar"), LinearLayout.LayoutParams(0, WRAP, 1f))
        val slp = LinearLayout.LayoutParams(MATCH, WRAP)
        slp.topMargin = dp(8)
        bottom.addView(scopes, slp)

        root.addView(bottom, LinearLayout.LayoutParams(MATCH, WRAP))
        return root
    }

    private fun levelBar(): View {
        val xp = Progress.xp(this)
        val l = Progress.levelFor(xp)
        val start = Progress.levelStart(l)
        val need = Progress.levelStart(l + 1) - start
        val got = xp - start

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(4), dp(2), dp(4), dp(10))

        val line = LinearLayout(this)
        line.orientation = LinearLayout.HORIZONTAL
        val left = TextView(this)
        left.text = "NIVEL " + l + " · " + Progress.title(l)
        left.typeface = Ui.title
        left.textSize = 15f
        left.setTextColor(Color.WHITE)
        line.addView(left, LinearLayout.LayoutParams(0, WRAP, 1f))
        val right = TextView(this)
        right.text = got.toString() + "/" + need + " XP"
        right.typeface = Ui.body
        right.textSize = 13f
        right.setTextColor(Ui.CAPTION)
        right.gravity = Gravity.END
        line.addView(right, LinearLayout.LayoutParams(WRAP, WRAP))
        box.addView(line)

        val pct = (got * 100 / need).coerceIn(2, 100)
        val blp = LinearLayout.LayoutParams(MATCH, dp(8))
        blp.topMargin = dp(4)
        box.addView(BarView(this, pct, Ui.GOLD), blp)
        return box
    }

    private fun row(item: Item, selected: Boolean): View {
        val r = ModeRow(this, item.title, item.short, item.icon, item.color, selected)
        r.minimumHeight = dp(68)
        r.setOnClickListener {
            if (item.key in MODES) {
                Settings.setLastMode(this, item.key)
            }
            startActivity(Intent(this, item.target))
        }
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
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
