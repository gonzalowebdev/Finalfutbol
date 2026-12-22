package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import kotlin.concurrent.thread

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

/** Base de datos: escribís un jugador y ves su carrera con los años de cada club. */
class DatabaseActivity : Activity() {

    private val ui = Handler(Looper.getMainLooper())
    private lateinit var input: EditText
    private lateinit var resultBox: LinearLayout
    private lateinit var resultFrame: FrameLayout
    private lateinit var picker: PlayerPicker
    private var seq = 0

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.addView(HeaderBar(this, "Base de datos", "CARRERA COMPLETA DE CUALQUIER JUGADOR", null), LinearLayout.LayoutParams(MATCH, WRAP))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(8), dp(12), dp(12))

        input = EditText(this)
        input.hint = "ESCRIBÍ UN JUGADOR..."
        input.setHintTextColor(Ui.CAPTION)
        input.setTextColor(Ui.INK)
        input.typeface = Ui.body
        input.includeFontPadding = false
        input.textSize = 21f
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        input.imeOptions = EditorInfo.IME_ACTION_DONE
        input.setSingleLine()
        input.setPadding(dp(14), dp(11), dp(14), dp(11))
        input.background = Ui.inputBg(this)
        body.addView(input, LinearLayout.LayoutParams(MATCH, WRAP))

        resultBox = LinearLayout(this)
        resultBox.orientation = LinearLayout.VERTICAL
        val scroll = ScrollView(this)
        scroll.addView(resultBox)
        resultFrame = FrameLayout(this)
        resultFrame.addView(scroll, FrameLayout.LayoutParams(MATCH, MATCH))
        val rlp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        rlp.topMargin = dp(8)
        body.addView(resultFrame, rlp)

        picker = PlayerPicker(this, input, resultFrame) { qid, _ -> load(qid) }
        val plp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        plp.topMargin = dp(8)
        body.addView(picker.frame, plp)

        root.addView(body, LinearLayout.LayoutParams(MATCH, 0, 1f))
        setContentView(Ui.screen(this, root))
        hint("BUSCÁ A UN JUGADOR PARA VER SU CARRERA")
    }

    private fun label(t: String, size: Float, color: Int): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.typeface = Ui.body
        tv.includeFontPadding = false
        tv.textSize = size
        tv.setTextColor(color)
        return tv
    }

    private fun hint(text: String) {
        resultBox.removeAllViews()
        val h = label(text, 15f, Ui.ON_BG)
        h.typeface = Ui.title
        h.includeFontPadding = false
        h.gravity = Gravity.CENTER
        h.setPadding(dp(8), dp(28), dp(8), dp(28))
        resultBox.addView(h)
    }

    private fun load(qid: String) {
        seq++
        val mySeq = seq
        hint("BUSCANDO...")
        thread {
            try {
                val r = Supabase.rpc("player_career", JSONObject().put("p_qid", qid)) as JSONObject
                ui.post { if (mySeq == seq) render(r) }
            } catch (e: Exception) {
                ui.post { if (mySeq == seq) hint("NO SE PUDO CARGAR LA CARRERA. PROBÁ DE NUEVO.") }
            }
        }
    }

    private fun years(s: Int?, e: Int?, current: Boolean): String = when {
        s != null && e != null -> if (s == e) s.toString() else "$s–$e"
        s != null -> if (current) "$s–hoy" else "$s–?"
        e != null -> "?–$e"
        else -> "?"
    }

    private fun render(r: JSONObject) {
        resultBox.removeAllViews()
        val card = Ui.messageBar(this)
        val parts = ArrayList<String>()
        if (!r.isNull("nationality")) parts.add(r.getString("nationality"))
        if (!r.isNull("birth_year")) parts.add("nació en " + r.getInt("birth_year"))
        val pos = Pos.full(if (r.isNull("position")) null else r.getString("position"))
        if (pos.isNotEmpty()) parts.add(pos)
        card.text = r.getString("name").uppercase() + (if (parts.isEmpty()) "" else "\n" + parts.joinToString(" · "))
        card.textSize = 16f
        resultBox.addView(card, LinearLayout.LayoutParams(MATCH, WRAP))

        val clubs = r.getJSONArray("clubs")
        if (clubs.length() == 0) {
            val none = label("SIN CARRERA CARGADA TODAVÍA", 14f, Ui.ON_BG)
            none.gravity = Gravity.CENTER
            none.setPadding(dp(8), dp(20), dp(8), dp(20))
            resultBox.addView(none)
            return
        }
        for (i in 0 until clubs.length()) {
            val c = clubs.getJSONObject(i)
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.minimumHeight = dp(48)
            row.setPadding(dp(18), dp(6), dp(22), dp(10))
            row.background = Ui.rowNormal(this)
            val name = label(c.getString("club"), 18f, Ui.TEXT)
            name.maxLines = 2
            row.addView(name, LinearLayout.LayoutParams(0, WRAP, 1f))
            val y = label(years(if (c.isNull("start")) null else c.getInt("start"),
                if (c.isNull("end")) null else c.getInt("end"), c.optBoolean("current")), 17f, Ui.GOLD)
            y.typeface = Ui.title
            y.includeFontPadding = false
            y.gravity = Gravity.END
            y.setPadding(dp(10), 0, 0, 0)
            row.addView(y, LinearLayout.LayoutParams(WRAP, WRAP))
            val lp = LinearLayout.LayoutParams(MATCH, WRAP)
            lp.topMargin = dp(6)
            resultBox.addView(row, lp)
        }
    }
}
