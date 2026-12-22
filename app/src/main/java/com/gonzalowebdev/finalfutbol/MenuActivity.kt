package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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
        val target: Class<*>
    )

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun dpf(v: Float) = Ui.dpf(this, v).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)
    }

    override fun onResume() {
        super.onResume()
        Ui.init(this)
        Ui.window(this)
        setContentView(Ui.screen(this, build()))
    }

    private fun items() = listOf(
        Item(Scores.PHOTO, "¿QUIÉN ES?", "Adiviná por la foto",
            "Mirá la foto y elegí entre tres nombres. Cada acierto suma puntos y rachas.",
            R.drawable.ic_mode_photo, MainActivity::class.java),
        Item(Scores.CAREER, "TRAYECTORIA", "Adiviná por los clubes",
            "Mirá los escudos de los clubes donde jugó y elegí al jugador.",
            R.drawable.ic_mode_clubs, CareerActivity::class.java),
        Item(Scores.CONTEXTO, "CONTEXTO FUTBOLERO", "Encontrá al jugador secreto",
            "Probá jugadores: cuanto más cerca del secreto, más caliente.",
            R.drawable.ic_mode_heat, ContextoActivity::class.java),
        Item(Scores.ONEBYONE, "1 X 1", "Nombrá todo el plantel",
            "Te toca un plantel, como Milan 08/09: nombrá a los que recuerdes y al tocar LISTO ves aciertos y errores.",
            R.drawable.ic_mode_squad, OneByOneActivity::class.java),
        Item("pyramid", "PIRÁMIDE", "Siete pistas, ganá puntos",
            "Te doy 7 compañeros del jugador oculto, del más difícil al más fácil. Cuanto antes lo adivines, más puntos.",
            R.drawable.ic_mode_pyramid, PyramidActivity::class.java),
        Item("farewell", "PARTIDO DESPEDIDA", "Armá el once de sus ex compañeros",
            "Te nombro un jugador: armá un once con compañeros de toda su carrera. Cuanto menos conocidos, más puntos.",
            R.drawable.ic_mode_farewell, FarewellActivity::class.java),
        Item("database", "BASE DE DATOS", "Carrera completa de un jugador",
            "Escribí un jugador y mirá su carrera: cada club con sus años.",
            R.drawable.ic_mode_database, DatabaseActivity::class.java),
        Item("ranking", "RANKING", "Tus mejores puntajes",
            "Tus mejores partidas en cada modalidad.",
            R.drawable.ic_mode_top, RankingActivity::class.java),
        Item("achievements", "LOGROS", "Medallas y XP extra",
            "Cumplí desafíos para desbloquear logros y ganar XP extra.",
            R.drawable.ic_mode_trophy, AchievementsActivity::class.java),
        Item("options", "OPCIONES", "Dificultad, paleta y sonido",
            "Elegí la dificultad, el tipo de jugadores, la paleta de colores y el sonido, o borrá tu ranking.",
            R.drawable.ic_mode_settings, OptionsActivity::class.java)
    )

    private fun build(): View {
        val all = items()
        val last = Settings.lastMode(this)
        val selected = all.firstOrNull { it.key == last } ?: all[0]
        val pal = Theme.p

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(16), dp(12), dp(14))

        val header = HomeHeader(this, "ELEGÍ UN MODO DE JUEGO")
        val hlp = LinearLayout.LayoutParams(MATCH, dp(134))
        hlp.bottomMargin = dp(6)
        root.addView(header, hlp)

        val xp = Progress.xp(this)
        val lvl = Progress.levelFor(xp)
        val start = Progress.levelStart(lvl)
        val need = Progress.levelStart(lvl + 1) - start
        val got = xp - start
        val pill = XpPill(this, got.toFloat() / need, "NIVEL " + lvl + " · " + Progress.title(lvl), got.toString() + "/" + need + " XP")
        val plp = LinearLayout.LayoutParams(MATCH, dp(38))
        plp.rightMargin = dp(4)
        plp.bottomMargin = dp(10)
        root.addView(pill, plp)

        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        all.forEachIndexed { i, item ->
            val card = ModeCard(this, i, item.title, item.short, item.icon, item.key == selected.key)
            card.setOnClickListener {
                if (item.key in MODES) Settings.setLastMode(this, item.key)
                startActivity(Intent(this, item.target))
            }
            val clp = LinearLayout.LayoutParams(MATCH, dp(64))
            clp.bottomMargin = dp(4)
            list.addView(card, clp)
        }
        val scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(list)
        val slp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        slp.bottomMargin = dp(2)
        root.addView(scroll, slp)

        val desc = LinearLayout(this)
        desc.orientation = LinearLayout.VERTICAL
        desc.gravity = Gravity.CENTER_HORIZONTAL
        desc.background = Ui.badge(this, pal.badge, 14f, 3f, 3f)
        desc.setPadding(dp(15), dp(11), dp(15), dp(14))
        val line = TextView(this)
        line.text = selected.long
        line.typeface = Ui.body
        line.includeFontPadding = false
        Ui.sizeDp(line, 13f)
        line.setLineSpacing(0f, 1.3f)
        line.gravity = Gravity.CENTER
        line.setTextColor(pal.ink)
        desc.addView(line)
        val best = Scores.best(this, selected.key)
        if (best != null) {
            val b = TextView(this)
            b.text = "TU MEJOR: " + best + " " + Scores.unit(selected.key)
            b.typeface = Ui.title
            b.includeFontPadding = false
            Ui.sizeDp(b, 13f)
            b.setLineSpacing(0f, 1.3f)
            b.gravity = Gravity.CENTER
            b.setTextColor(pal.best)
            desc.addView(b)
        }
        val dlp = LinearLayout.LayoutParams(MATCH, WRAP)
        dlp.rightMargin = dp(1)
        dlp.bottomMargin = dp(7)
        root.addView(desc, dlp)

        val scopes = LinearLayout(this)
        scopes.orientation = LinearLayout.HORIZONTAL
        val a = LinearLayout.LayoutParams(0, dp(47), 1f)
        a.rightMargin = dp(5)
        scopes.addView(scopeButton("TODO EL MUNDO", "world"), a)
        scopes.addView(scopeButton("FÚTBOL ARGENTINO", "ar"), LinearLayout.LayoutParams(0, dp(47), 1f))
        val splp = LinearLayout.LayoutParams(MATCH, dp(47))
        splp.rightMargin = dp(1)
        root.addView(scopes, splp)
        return root
    }

    private fun scopeButton(label: String, value: String): TextView {
        val on = Settings.scope(this) == value
        val pal = Theme.p
        val tv = TextView(this)
        tv.text = label
        tv.typeface = Ui.title
        tv.includeFontPadding = false
        Ui.sizeDp(tv, 13f)
        tv.gravity = Gravity.CENTER
        tv.isClickable = true
        tv.setPadding(0, 0, 0, dp(3))
        tv.background = Ui.badge(this, if (on) pal.scopeBg else pal.badge, 12f, 3.5f, 3f)
        tv.setTextColor(if (on) pal.scopeText else pal.ink)
        tv.setOnClickListener {
            Settings.setScope(this, value)
            setContentView(Ui.screen(this, build()))
        }
        return tv
    }
}
