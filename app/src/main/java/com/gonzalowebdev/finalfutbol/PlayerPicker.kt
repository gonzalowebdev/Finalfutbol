package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import kotlin.concurrent.thread

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

/** Puestos en español a partir del texto de Wikidata (Goalkeeper, Defender, Midfielder, Attacker). */
object Pos {
    fun group(p: String?): String = when (p) {
        "Goalkeeper" -> "POR"
        "Defender" -> "DEF"
        "Midfielder" -> "MED"
        "Attacker" -> "DEL"
        else -> "?"
    }

    fun full(p: String?): String = when (p) {
        "Goalkeeper" -> "ARQUERO"
        "Defender" -> "DEFENSOR"
        "Midfielder" -> "MEDIOCAMPISTA"
        "Attacker" -> "DELANTERO"
        else -> ""
    }
}

/** Autocompletado de jugadores (contexto_search). Mientras se escribe, `frame` reemplaza a `normalFrame`. */
class PlayerPicker(
    private val act: Activity,
    private val input: EditText,
    private val normalFrame: View,
    private val onPick: (String, String) -> Unit
) {
    private class Sug(val qid: String, val name: String, val sub: String)

    private val ui = Handler(Looper.getMainLooper())
    private val box = LinearLayout(act)
    val frame = FrameLayout(act)
    private var seq = 0
    private var pending: Runnable? = null
    private var suggestions: List<Sug> = emptyList()
    var active = true

    private fun dp(v: Int) = Ui.dp(act, v)

    init {
        box.orientation = LinearLayout.VERTICAL
        val sc = ScrollView(act)
        sc.addView(box)
        frame.addView(sc, FrameLayout.LayoutParams(MATCH, MATCH))
        frame.visibility = View.GONE
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { onTextEdited(s?.toString() ?: "") }
        })
        input.setOnEditorActionListener { _, _, _ ->
            suggestions.firstOrNull()?.let { choose(it) }
            true
        }
    }

    fun hide() = show(emptyList(), false)

    private fun choose(s: Sug) {
        input.setText("")
        hide()
        onPick(s.qid, s.name)
    }

    private fun onTextEdited(text: String) {
        pending?.let { ui.removeCallbacks(it) }
        seq++
        val mySeq = seq
        val q = text.trim()
        if (q.length < 2 || !active) {
            hide()
            return
        }
        val r = Runnable { fetch(q, mySeq) }
        pending = r
        ui.postDelayed(r, 200)
    }

    private fun fetch(q: String, mySeq: Int) {
        thread {
            try {
                val arr = Supabase.rpc("contexto_search", JSONObject().put("q", q)) as JSONArray
                val list = (0 until arr.length()).map { arr.getJSONObject(it) }.map {
                    val parts = ArrayList<String>()
                    if (!it.isNull("nationality")) parts.add(it.getString("nationality"))
                    if (!it.isNull("birth_year")) parts.add(it.getInt("birth_year").toString())
                    if (!it.isNull("club")) parts.add(it.getString("club"))
                    Sug(it.getString("qid"), it.getString("name"), parts.joinToString(" · "))
                }
                ui.post { if (mySeq == seq) show(list, true) }
            } catch (e: Exception) {
                ui.post { if (mySeq == seq) show(emptyList(), false) }
            }
        }
    }

    private fun show(list: List<Sug>, searched: Boolean) {
        suggestions = list
        box.removeAllViews()
        if (list.isEmpty() && !searched) {
            frame.visibility = View.GONE
            normalFrame.visibility = View.VISIBLE
            return
        }
        if (list.isEmpty()) {
            val none = TextView(act)
            none.text = "SIN RESULTADOS"
            none.typeface = Ui.title
            none.includeFontPadding = false
            none.textSize = 15f
            none.setTextColor(Ui.ON_BG)
            none.gravity = Gravity.CENTER
            none.setPadding(dp(8), dp(18), dp(8), dp(18))
            box.addView(none)
        }
        list.forEach { box.addView(row(it)) }
        normalFrame.visibility = View.GONE
        frame.visibility = View.VISIBLE
    }

    private fun row(s: Sug): View {
        val row = LinearLayout(act)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(dp(18), dp(8), dp(22), dp(12))
        row.isClickable = true
        row.background = Ui.rowStates(act)
        val name = TextView(act)
        name.text = s.name
        name.typeface = Ui.body
        name.includeFontPadding = false
        name.textSize = 21f
        name.maxLines = 1
        name.setTextColor(Ui.textOnRow())
        name.isDuplicateParentStateEnabled = true
        row.addView(name)
        if (s.sub.isNotEmpty()) {
            val d = TextView(act)
            d.text = s.sub
            d.typeface = Ui.body
            d.includeFontPadding = false
            d.textSize = 13f
            d.maxLines = 1
            d.setTextColor(Ui.softOnRow())
            d.isDuplicateParentStateEnabled = true
            row.addView(d)
        }
        row.setOnClickListener { choose(s) }
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.setMargins(0, dp(2), 0, dp(2))
        row.layoutParams = lp
        return row
    }
}
