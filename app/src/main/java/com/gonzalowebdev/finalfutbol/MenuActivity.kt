package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MenuActivity : Activity() {

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(HeaderBar(this, "Final Fútbol", "ELEGÍ UN MODO DE JUEGO", null),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(12), dp(6), dp(12), dp(12))

        // Cancha con la formación + panel de opciones (como la pantalla de equipo de PES)
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL

        val left = LinearLayout(this)
        left.orientation = LinearLayout.VERTICAL
        left.addView(PitchView(this), LinearLayout.LayoutParams(dp(150), dp(100)))
        left.addView(formationRow())
        top.addView(left, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.background = Ui.infoBg(this)
        panel.setPadding(dp(8), dp(4), dp(8), dp(4))
        panel.addView(Chooser(this, "Dificultad", listOf("FÁCIL", "MEDIO", "DIFÍCIL"), Settings.level(this) - 1) {
            Settings.setLevel(this, it + 1)
        })
        panel.addView(divider())
        panel.addView(Chooser(this, "Jugadores", listOf("ACTUALES", "LEYENDAS", "TODOS"), Settings.POOLS.indexOf(Settings.pool(this))) {
            Settings.setPool(this, Settings.POOLS[it])
        })
        panel.addView(divider())
        panel.addView(Chooser(this, "Alcance", listOf("MUNDO", "ARGENTINO"), Settings.SCOPES.indexOf(Settings.scope(this))) {
            Settings.setScope(this, Settings.SCOPES[it])
        })
        val plp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        plp.leftMargin = dp(10)
        top.addView(panel, plp)
        content.addView(top)

        // Lista de modos
        val modes = LinearLayout(this)
        modes.orientation = LinearLayout.VERTICAL
        modes.addView(modeRow(1, "¿QUIÉN ES?", "Adiviná al jugador por su foto", "FOTO", Ui.posColor("GK"), MainActivity::class.java))
        modes.addView(modeRow(2, "TRAYECTORIA", "Adiviná al jugador por los escudos de sus clubes", "CLUBES", Ui.posColor("CB"), CareerActivity::class.java))
        modes.addView(modeRow(3, "CONTEXTO FUTBOLERO", "Encontrá al jugador secreto por cercanía", "RANKING", Ui.posColor("CF"), ContextoActivity::class.java))
        val mlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        mlp.topMargin = dp(12)
        content.addView(modes, mlp)

        val foot = TextView(this)
        foot.text = "LAS OPCIONES DE ARRIBA VALEN PARA LOS TRES MODOS"
        foot.typeface = Ui.body
        foot.textSize = 12f
        foot.setTextColor(Ui.CAPTION)
        foot.gravity = Gravity.CENTER
        foot.setPadding(0, dp(12), 0, 0)
        content.addView(foot)

        root.addView(ScrollView(this).apply { addView(content) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(Ui.screen(this, root))
    }

    private fun divider(): View {
        val v = View(this)
        v.setBackgroundColor(Color.parseColor("#27303C"))
        v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        return v
    }

    /** Puntos de colores de la formación + "4-2-2-2" bajo la cancha. */
    private fun formationRow(): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(2), dp(6), 0, 0)
        val colors = listOf("#E6B93C") + List(4) { "#4DA3F0" } + List(4) { "#62C94E" } + List(2) { "#E5483C" }
        colors.forEach {
            val d = View(this)
            val g = GradientDrawable()
            g.setShape(GradientDrawable.OVAL)
            g.setColor(Color.parseColor(it))
            g.setStroke(1, Color.parseColor("#13210F"))
            d.background = g
            val lp = LinearLayout.LayoutParams(dp(7), dp(7))
            lp.rightMargin = dp(2)
            row.addView(d, lp)
        }
        val t = TextView(this)
        t.text = "4-2-2-2"
        t.typeface = Ui.title
        t.textSize = 13f
        t.setTextColor(Color.WHITE)
        t.setPadding(dp(6), 0, 0, 0)
        row.addView(t)
        return row
    }

    private fun modeRow(n: Int, name: String, desc: String, tag: String, color: Int, target: Class<*>): View {
        val row = ModeRow(this, n, name, desc, tag, color)
        row.setOnClickListener { startActivity(Intent(this, target)) }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(4)
        row.layoutParams = lp
        return row
    }
}
