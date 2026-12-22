package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

class OptionsActivity : Activity() {

    private var armed = false

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(HeaderBar(this, "Opciones", "AJUSTÁ TU PARTIDA", null), LinearLayout.LayoutParams(MATCH, WRAP))

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(12), dp(6), dp(12), dp(12))

        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.background = Ui.infoBg(this)
        panel.setPadding(dp(12), dp(8), dp(12), dp(8))
        panel.addView(Chooser(this, "Dificultad", listOf("FÁCIL", "MEDIO", "DIFÍCIL"), Settings.level(this) - 1,
            { i -> if (i == 2 && Progress.maxDifficulty(this) < 3) "DIFÍCIL SE DESBLOQUEA EN EL NIVEL 3" else null }) {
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
        panel.addView(divider())
        panel.addView(Chooser(this, "Sonido", listOf("ACTIVADO", "APAGADO"), if (Settings.sound(this)) 0 else 1) {
            Settings.setSound(this, it == 0)
        })
        panel.addView(divider())
        panel.addView(Chooser(this, "Paleta de colores", Theme.palettes.map { it.name }, Settings.palette(this)) {
            Settings.setPalette(this, it)
            Theme.load(this)
            recreate()
        })
        content.addView(panel, LinearLayout.LayoutParams(MATCH, WRAP))

        val info = Ui.messageBar(this)
        info.textSize = 13f
        info.text = "Más dificultad, más puntos por acierto: 10, 15 o 20. Difícil tiene tiempo límite por ronda y se desbloquea en el nivel 3."
        val ilp = LinearLayout.LayoutParams(MATCH, WRAP)
        ilp.topMargin = dp(10)
        content.addView(info, ilp)

        content.addView(View(this), LinearLayout.LayoutParams(MATCH, 0, 1f))

        val clear = Ui.button(this, "BORRAR RANKING", true)
        clear.setOnClickListener {
            if (!armed) {
                armed = true
                clear.text = "TOCÁ DE NUEVO PARA CONFIRMAR"
                clear.postDelayed({
                    armed = false
                    clear.text = "BORRAR RANKING"
                }, 3000)
            } else {
                armed = false
                Scores.clear(this)
                clear.text = "BORRAR RANKING"
                Toast.makeText(this, "Ranking borrado", Toast.LENGTH_SHORT).show()
            }
        }
        val clp = LinearLayout.LayoutParams(MATCH, WRAP)
        clp.topMargin = dp(12)
        content.addView(clear, clp)

        val back = Ui.button(this, "VOLVER")
        back.setOnClickListener { finish() }
        val blp = LinearLayout.LayoutParams(MATCH, WRAP)
        blp.topMargin = dp(8)
        content.addView(back, blp)

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.addView(content, FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        setContentView(Ui.screen(this, root))
    }

    private fun divider(): View {
        val v = View(this)
        v.setBackgroundColor(Ui.blend(Ui.BADGE, Ui.INK, 0.3f))
        v.layoutParams = LinearLayout.LayoutParams(MATCH, dp(1))
        return v
    }
}
