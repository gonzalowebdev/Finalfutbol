package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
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
        root.background = Ui.background(this)

        // Marca + título
        val hero = LinearLayout(this)
        hero.orientation = LinearLayout.VERTICAL
        hero.gravity = Gravity.CENTER
        hero.setPadding(dp(16), dp(28), dp(16), dp(14))
        val logo = ImageView(this)
        logo.setImageResource(R.drawable.ic_f_mark)
        hero.addView(logo, LinearLayout.LayoutParams(dp(84), dp(84)))
        val title = TextView(this)
        title.text = "FINAL FÚTBOL"
        title.typeface = Ui.title
        title.textSize = 36f
        title.setTextColor(Color.WHITE)
        title.setShadowLayer(10f, 0f, 3f, Color.parseColor("#E02D8FE0"))
        title.gravity = Gravity.CENTER
        hero.addView(title)
        root.addView(hero)

        // Barra metálica
        val bar = TextView(this)
        bar.text = "ELEGÍ UN MODO DE JUEGO"
        bar.typeface = Ui.title
        bar.textSize = 15f
        bar.setTextColor(Color.WHITE)
        bar.setShadowLayer(3f, 1f, 1f, Color.parseColor("#CC000000"))
        bar.gravity = Gravity.CENTER
        bar.setPadding(dp(12), dp(8), dp(12), dp(8))
        bar.background = StripedDrawable(Color.parseColor("#D3D6DA"), Color.parseColor("#6A7077"), resources.displayMetrics.density)
        root.addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Ajustes: dificultad y tipo de jugadores
        val settings = LinearLayout(this)
        settings.orientation = LinearLayout.VERTICAL
        settings.background = Ui.panel(this)
        settings.setPadding(dp(10), dp(8), dp(10), dp(10))
        settings.addView(settingLabel("DIFICULTAD"))
        settings.addView(Segmented(this, listOf("FÁCIL", "MEDIO", "DIFÍCIL"), Settings.level(this) - 1) {
            Settings.setLevel(this, it + 1)
        })
        settings.addView(settingLabel("JUGADORES"))
        settings.addView(Segmented(this, listOf("ACTUALES", "LEYENDAS", "TODOS"), Settings.POOLS.indexOf(Settings.pool(this))) {
            Settings.setPool(this, Settings.POOLS[it])
        })
        val slp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        slp.setMargins(dp(14), dp(14), dp(14), 0)
        root.addView(settings, slp)

        // Opciones
        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        list.setPadding(dp(14), dp(16), dp(14), dp(12))
        list.addView(menuRow(R.drawable.ic_ball, "¿QUIÉN ES?", "Adiviná al jugador por su foto", MainActivity::class.java))
        list.addView(menuRow(R.drawable.ic_shield, "TRAYECTORIA", "Adiviná al jugador por los escudos de sus clubes", CareerActivity::class.java))
        list.addView(menuRow(R.drawable.ic_pitch, "CONTEXTO FUTBOLERO", "Encontrá al jugador secreto por cercanía", ContextoActivity::class.java))
        root.addView(ScrollView(this).apply { addView(list) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val foot = TextView(this)
        foot.text = "ESTAS OPCIONES SE APLICAN A LOS TRES MODOS"
        foot.typeface = Ui.semi
        foot.textSize = 12f
        foot.setTextColor(Color.parseColor("#8FA3BD"))
        foot.gravity = Gravity.CENTER
        foot.setPadding(dp(12), dp(8), dp(12), dp(14))
        root.addView(foot)

        setContentView(root)
    }

    private fun settingLabel(t: String): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.typeface = Ui.title
        tv.textSize = 12f
        tv.setTextColor(Color.parseColor("#8FC4FF"))
        tv.setPadding(dp(2), dp(4), 0, dp(4))
        return tv
    }

    private fun menuRow(icon: Int, name: String, desc: String, target: Class<*>): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(10), dp(10), dp(14), dp(10))
        row.isClickable = true
        row.background = Ui.rowStates(this, Ui.YELLOW_TOP, Ui.YELLOW_BOTTOM)

        val tile = ImageView(this)
        tile.setImageResource(icon)
        tile.setPadding(dp(10), dp(10), dp(10), dp(10))
        tile.background = Ui.grad(Color.parseColor("#17396A"), Color.parseColor("#0A1A33"), Ui.dpf(this, 5f), dp(2), Color.parseColor("#4F86C6"))
        row.addView(tile, LinearLayout.LayoutParams(dp(52), dp(52)))

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(14), 0, 0, 0)
        val t = TextView(this)
        t.text = name
        t.typeface = Ui.title
        t.textSize = 19f
        t.setTextColor(Ui.TXT_DARK)
        col.addView(t)
        val d = TextView(this)
        d.text = desc
        d.typeface = Ui.semi
        d.textSize = 14f
        d.setTextColor(Color.parseColor("#2E3338"))
        col.addView(d)
        row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        row.setOnClickListener { startActivity(Intent(this, target)) }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(10)
        row.layoutParams = lp
        return row
    }
}
