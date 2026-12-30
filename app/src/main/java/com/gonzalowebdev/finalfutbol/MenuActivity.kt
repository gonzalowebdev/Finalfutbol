package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class MenuActivity : Activity() {

    private val MODES = setOf(Scores.PHOTO, Scores.CAREER, Scores.CONTEXTO, Scores.ONEBYONE, Scores.PYRAMID, Scores.FAREWELL, Scores.DOUBLE, Scores.FORMATION, "database")

    /** `howTo` vacío = el modo se abre directo, sin modal de instrucciones. */
    private class Item(
        val key: String,
        val title: String,
        val short: String,
        val howTo: String,
        val icon: Int,
        val target: Class<*>
    )

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this, Theme.p.headBg)
    }

    override fun onResume() {
        super.onResume()
        Ui.init(this)
        Ui.window(this, Theme.p.headBg)
        setContentView(Ui.screen(this, build()))
    }

    private fun items() = listOf(
        Item(Scores.PHOTO, "¿QUIÉN ES?", "Adiviná por la foto",
            "Te muestro la foto de un jugador y elegís su nombre entre tres opciones.\n\nCada acierto suma puntos y las rachas los multiplican: x1,5 desde 3 seguidos, x2 desde 6 y x3 desde 10. Un error corta la racha.\n\nEn dificultad difícil cada ronda tiene tiempo límite.",
            R.drawable.ic_mode_photo, MainActivity::class.java),
        Item(Scores.CAREER, "TRAYECTORIA", "Adiviná por los clubes",
            "Te muestro los escudos de los clubes por los que pasó un jugador, en orden. Elegí su nombre entre tres opciones.\n\nSumás puntos por cada acierto, con rachas y multiplicadores como en ¿Quién es?. En dificultad difícil hay tiempo límite.",
            R.drawable.ic_mode_clubs, CareerActivity::class.java),
        Item(Scores.CONTEXTO, "CONTEXTO FUTBOLERO", "Encontrá al jugador secreto",
            "Hay un jugador secreto. Escribí jugadores y elegilos de la lista: el número es el ranking de parecido, #1 es el más cercano.\n\nLos íconos se encienden si coincide la nacionalidad, la posición, la liga o los clubes (con la cantidad). La flecha indica si el secreto es mayor o menor.\n\nGanás al encontrarlo: cuantos menos intentos, mejor.",
            R.drawable.ic_mode_heat, ContextoActivity::class.java),
        Item(Scores.ONEBYONE, "1 X 1", "Nombrá todo el plantel",
            "Te toca un plantel, por ejemplo Milan 08/09. Nombrá a todos los jugadores que recuerdes: escribí y elegí de la lista.\n\nCuando termines tocá LISTO y te muestro los aciertos, los errores y los que faltaron.",
            R.drawable.ic_mode_squad, OneByOneActivity::class.java),
        Item("pyramid", "TEAMMATES", "Siete pistas, ganá puntos",
            "Hay un jugador oculto. Te doy 7 compañeros suyos, uno por vez, del más difícil al más fácil.\n\nAdiviná quién es: si fallás, aparece la siguiente pista. La primera vale 70 puntos y cada pista siguiente baja 10.",
            R.drawable.ic_mode_pyramid, PyramidActivity::class.java),
        Item("farewell", "PARTIDO DESPEDIDA", "Armá el once de sus ex compañeros",
            "Te nombro un jugador y armás un once (4-3-3) con compañeros de toda su carrera: cada uno tiene que haber compartido club con él.\n\nSumás más puntos si lo ponés en su puesto y cuanto menos conocido sea. Al terminar ves el once ideal.",
            R.drawable.ic_mode_farewell, FarewellActivity::class.java),
        Item("double", "DOBLE CASACA", "Un jugador que pasó por los dos",
            "Te muestro dos clubes. Escribí un jugador que haya pasado por ambos.\n\nCada acierto suma puntos, más si el jugador es poco conocido, y pasás a otro par de clubes. Los pares empiezan con clubes y jugadores muy conocidos y se van complicando.\n\nTenés 3 vidas: un error o pasar un par te cuesta una.",
            R.drawable.ic_mode_double, DoubleActivity::class.java),
        Item("formation", "4 3 3", "Cumplí condiciones, subí de formación",
            "Tenés que nombrar 4 jugadores que cumplan una condición, luego 3 que cumplan otra y 3 más con una tercera: es la formación 4-3-3.\n\nSi la completás pasás a otra formación, por ejemplo 5-3-2, con condiciones nuevas. Las condiciones empiezan fáciles y se van complicando.\n\nTenés 3 vidas: cada error te quita una y al completar una formación recuperás una.",
            R.drawable.ic_mode_formation, FormationActivity::class.java),
        Item("database", "BASE DE DATOS", "Carrera completa de un jugador", "",
            R.drawable.ic_mode_database, DatabaseActivity::class.java),
        Item("ranking", "RANKING", "Tus mejores puntajes", "",
            R.drawable.ic_mode_top, RankingActivity::class.java),
        Item("achievements", "LOGROS", "Medallas y XP extra", "",
            R.drawable.ic_mode_trophy, AchievementsActivity::class.java),
        Item("options", "OPCIONES", "Dificultad, paleta y sonido", "",
            R.drawable.ic_mode_settings, OptionsActivity::class.java)
    )

    private fun build(): View {
        val all = items()
        val last = Settings.lastMode(this)
        val selected = all.firstOrNull { it.key == last } ?: all[0]

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(HomeNav(this), LinearLayout.LayoutParams(MATCH, WRAP))

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(16), dp(12), dp(12), dp(14))

        val xp = Progress.xp(this)
        val lvl = Progress.levelFor(xp)
        val start = Progress.levelStart(lvl)
        val need = Progress.levelStart(lvl + 1) - start
        val got = xp - start
        val pill = XpPill(this, got.toFloat() / need, "NIVEL " + lvl + " · " + Progress.title(lvl), got.toString() + "/" + need + " XP")
        val plp = LinearLayout.LayoutParams(MATCH, dp(38))
        plp.rightMargin = dp(4)
        plp.bottomMargin = dp(10)
        content.addView(pill, plp)

        val scopes = LinearLayout(this)
        scopes.orientation = LinearLayout.HORIZONTAL
        val a = LinearLayout.LayoutParams(0, dp(47), 1f)
        a.rightMargin = dp(5)
        scopes.addView(scopeButton("TODO EL MUNDO", "world"), a)
        scopes.addView(scopeButton("FÚTBOL ARGENTINO", "ar"), LinearLayout.LayoutParams(0, dp(47), 1f))
        val splp = LinearLayout.LayoutParams(MATCH, dp(47))
        splp.rightMargin = dp(1)
        splp.bottomMargin = dp(10)
        content.addView(scopes, splp)

        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        all.forEachIndexed { i, item ->
            val card = ModeCard(this, i, item.title, item.short, item.icon, item.key == selected.key)
            card.setOnClickListener { open(item) }
            val clp = LinearLayout.LayoutParams(MATCH, dp(64))
            clp.bottomMargin = dp(4)
            list.addView(card, clp)
        }
        val scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(list)
        content.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))

        root.addView(content, LinearLayout.LayoutParams(MATCH, 0, 1f))
        return root
    }

    private fun launch(item: Item) {
        if (item.key in MODES) Settings.setLastMode(this, item.key)
        startActivity(Intent(this, item.target))
    }

    private fun open(item: Item) {
        if (item.howTo.isEmpty()) launch(item) else showHowTo(item)
    }

    /** Modal con las instrucciones del modo y el botón JUGAR. */
    private fun showHowTo(item: Item) {
        val pal = Theme.p
        val d = Dialog(this)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val wrap = FrameLayout(this)
        wrap.setPadding(dp(24), dp(24), dp(24), dp(24))

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = Ui.panel(this)
        card.setPadding(dp(22), dp(20), dp(26), dp(26))

        val cap = TextView(this)
        cap.text = "CÓMO SE JUEGA"
        cap.typeface = Ui.bold
        cap.includeFontPadding = false
        Ui.sizeDp(cap, 11f)
        cap.letterSpacing = 0.12f
        cap.setTextColor(pal.sub)
        card.addView(cap)

        val title = TextView(this)
        title.text = item.title
        title.typeface = Ui.title
        title.includeFontPadding = false
        Ui.sizeDp(title, 22f)
        title.setTextColor(pal.ink)
        val tlp = LinearLayout.LayoutParams(MATCH, WRAP)
        tlp.topMargin = dp(6)
        tlp.bottomMargin = dp(12)
        card.addView(title, tlp)

        val body = TextView(this)
        body.text = item.howTo
        body.typeface = Ui.body
        Ui.sizeDp(body, 14f)
        body.setLineSpacing(0f, 1.3f)
        body.setTextColor(pal.ink)
        card.addView(body)

        val best = Scores.best(this, item.key)
        if (best != null) {
            val b = TextView(this)
            b.text = "TU MEJOR: " + best + " " + Scores.unit(item.key)
            b.typeface = Ui.title
            b.includeFontPadding = false
            Ui.sizeDp(b, 13f)
            b.setTextColor(pal.best)
            val blp = LinearLayout.LayoutParams(MATCH, WRAP)
            blp.topMargin = dp(14)
            card.addView(b, blp)
        }

        val play = TextView(this)
        play.text = "JUGAR"
        play.typeface = Ui.title
        play.includeFontPadding = false
        Ui.sizeDp(play, 16f)
        play.gravity = Gravity.CENTER
        play.isClickable = true
        play.setPadding(0, dp(14), 0, dp(17))
        val st = StateListDrawable()
        st.addState(intArrayOf(android.R.attr.state_pressed), Ui.badge(this, Ui.blend(pal.selBg, pal.line, 0.2f), 12f, 3.5f, 3f))
        st.addState(intArrayOf(), Ui.badge(this, pal.selBg, 12f, 3.5f, 3f))
        play.background = st
        play.setTextColor(pal.selText)
        play.setOnClickListener {
            d.dismiss()
            launch(item)
        }
        val plp = LinearLayout.LayoutParams(MATCH, WRAP)
        plp.topMargin = dp(18)
        card.addView(play, plp)

        wrap.addView(card, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.CENTER))
        d.setContentView(wrap)
        d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        d.window?.setLayout(MATCH, WRAP)
        d.show()
    }

    private fun scopeButton(label: String, value: String): TextView {
        val on = Settings.scope(this) == value
        val pal = Theme.p
        val tv = TextView(this)
        tv.text = label
        tv.typeface = Ui.title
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
