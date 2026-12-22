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

/** Partido despedida: te nombro un jugador y armás un once (4-3-3) con ex compañeros de toda su carrera. */
class FarewellActivity : Activity() {

    private class Placed(val qid: String, val name: String, val club: String, val group: String, val sl: Int)

    private val slots = listOf("POR", "DEF", "DEF", "DEF", "DEF", "MED", "MED", "MED", "DEL", "DEL", "DEL")
    private val lineup = arrayOfNulls<Placed>(11)

    private val ui = Handler(Looper.getMainLooper())
    private var honoree: String? = null
    private var honoreeName = ""
    private var runId = 0L
    private var finished = true
    private var checking = false

    private lateinit var header: HeaderBar
    private lateinit var statusView: TextView
    private lateinit var input: EditText
    private lateinit var listBox: LinearLayout
    private lateinit var listFrame: FrameLayout
    private lateinit var picker: PlayerPicker
    private lateinit var doneBtn: TextView
    private lateinit var otherBtn: TextView

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)
        buildUi()
        startRound()
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        header = HeaderBar(this, "Partido despedida", if (Settings.scope(this) == "ar") "FÚTBOL ARGENTINO" else "TODO EL MUNDO", "PUNTOS")
        header.setScore("0")
        root.addView(header, LinearLayout.LayoutParams(MATCH, WRAP))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(4), dp(12), dp(12))

        statusView = Ui.messageBar(this)
        statusView.textSize = 14f
        statusView.maxLines = 7
        body.addView(statusView, LinearLayout.LayoutParams(MATCH, WRAP))

        input = EditText(this)
        input.hint = "ESCRIBÍ UN EX COMPAÑERO..."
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
        val ilp = LinearLayout.LayoutParams(MATCH, WRAP)
        ilp.topMargin = dp(8)
        body.addView(input, ilp)

        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        val scroll = ScrollView(this)
        scroll.addView(listBox)
        listFrame = FrameLayout(this)
        listFrame.addView(scroll, FrameLayout.LayoutParams(MATCH, MATCH))
        val flp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        flp.topMargin = dp(8)
        body.addView(listFrame, flp)

        picker = PlayerPicker(this, input, listFrame) { qid, name -> tryPlace(qid, name) }
        val plp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        plp.topMargin = dp(8)
        body.addView(picker.frame, plp)

        val buttons = LinearLayout(this)
        buttons.orientation = LinearLayout.HORIZONTAL
        doneBtn = Ui.button(this, "LISTO")
        doneBtn.setOnClickListener { if (finished) startRound() else finishRound() }
        otherBtn = Ui.button(this, "OTRO HOMENAJE", true)
        otherBtn.setOnClickListener { startRound() }
        val dlp = LinearLayout.LayoutParams(0, WRAP, 1f)
        dlp.rightMargin = dp(6)
        buttons.addView(doneBtn, dlp)
        buttons.addView(otherBtn, LinearLayout.LayoutParams(0, WRAP, 1f))
        val blp = LinearLayout.LayoutParams(MATCH, WRAP)
        blp.topMargin = dp(8)
        body.addView(buttons, blp)

        root.addView(body, LinearLayout.LayoutParams(MATCH, 0, 1f))
        setContentView(Ui.screen(this, root))
    }

    private fun setStatus(text: String, color: Int) {
        statusView.text = text
        statusView.setTextColor(color)
    }

    private fun points(): Int {
        var p = 0
        for (i in lineup.indices) {
            val l = lineup[i] ?: continue
            p += (if (l.group == slots[i]) 15 else 8) + obscurity(l.sl)
        }
        return p
    }

    private fun filled() = lineup.count { it != null }

    /** Bonus por nombrar a alguien poco conocido (según cantidad de enlaces en Wikipedia). */
    private fun obscurity(sl: Int): Int = when {
        sl >= 100 -> 0
        sl >= 60 -> 3
        sl >= 40 -> 6
        sl >= 25 -> 10
        sl >= 15 -> 15
        else -> 20
    }

    private fun startRound() {
        finished = true
        honoree = null
        for (i in lineup.indices) lineup[i] = null
        picker.active = false
        picker.hide()
        input.setText("")
        input.isEnabled = false
        doneBtn.text = "LISTO"
        doneBtn.isEnabled = false
        otherBtn.visibility = View.VISIBLE
        otherBtn.isEnabled = false
        header.setScore("0")
        listBox.removeAllViews()
        setStatus("ELIGIENDO HOMENAJEADO...", Ui.TEXT)
        thread {
            try {
                val body = JSONObject().put("p_scope", Settings.scope(this)).put("p_exclude", Recent.json(this, "farewell"))
                val r = Supabase.rpc("farewell_new", body) as JSONObject
                Recent.add(this, "farewell", r.getString("qid"))
                val clubs = r.getJSONArray("clubs")
                val names = (0 until clubs.length()).map { clubs.getString(it) }
                ui.post {
                    honoree = r.getString("qid")
                    honoreeName = r.getString("name")
                    runId = System.currentTimeMillis()
                    finished = false
                    picker.active = true
                    input.isEnabled = true
                    doneBtn.isEnabled = true
                    otherBtn.isEnabled = true
                    val shown = names.take(7).joinToString(", ") + (if (names.size > 7) "…" else "")
                    setStatus("HOMENAJE A " + honoreeName.uppercase() + "\nArmá un once con ex compañeros de toda su carrera.\nPasó por: " + shown, Ui.TEXT)
                    render()
                }
            } catch (e: Exception) {
                ui.post {
                    setStatus("NO SE PUDO ELEGIR UN HOMENAJEADO. REINTENTÁ.", Ui.TXT_BAD)
                    otherBtn.isEnabled = true
                }
            }
        }
    }

    private fun tryPlace(qid: String, name: String) {
        val h = honoree ?: return
        if (finished || checking) return
        if (lineup.any { it?.qid == qid }) {
            Toast.makeText(this, "YA ESTÁ EN TU ONCE", Toast.LENGTH_SHORT).show()
            return
        }
        if (filled() >= 11) {
            Toast.makeText(this, "EL ONCE ESTÁ COMPLETO. QUITÁ A ALGUIEN TOCÁNDOLO", Toast.LENGTH_SHORT).show()
            return
        }
        checking = true
        thread {
            try {
                val r = Supabase.rpc("farewell_check", JSONObject().put("p_player", h).put("p_cand", qid)) as JSONObject
                ui.post {
                    checking = false
                    if (r.optBoolean("ok")) {
                        place(Placed(qid, r.optString("name", name), r.optString("club", ""), Pos.group(if (r.isNull("pos")) null else r.getString("pos")), r.optInt("sl", 0)))
                    } else {
                        Sfx.bad(this)
                        Toast.makeText(this, name.uppercase() + " NO FUE COMPAÑERO DE " + honoreeName.uppercase(), Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                ui.post {
                    checking = false
                    Toast.makeText(this, "NO SE PUDO VERIFICAR. PROBÁ DE NUEVO", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun place(p: Placed) {
        if (finished || filled() >= 11) return
        var idx = lineup.indices.firstOrNull { lineup[it] == null && slots[it] == p.group }
        if (idx == null) idx = lineup.indices.first { lineup[it] == null }
        lineup[idx] = p
        Sfx.ok(this)
        render()
    }

    private fun render() {
        header.setScore(points().toString())
        listBox.removeAllViews()
        for (i in slots.indices) listBox.addView(slotRow(i))
    }

    private fun txt(t: String, size: Float, color: Int): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.typeface = Ui.body
        tv.includeFontPadding = false
        tv.textSize = size
        tv.maxLines = 1
        tv.setTextColor(color)
        return tv
    }

    private fun slotRow(i: Int): View {
        val p = lineup[i]
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.minimumHeight = dp(50)
        row.setPadding(dp(18), dp(5), dp(22), dp(9))
        row.background = if (p == null) Ui.rowFlat(this, Ui.EMPTY) else Ui.rowNormal(this)

        val tag = Ui.tag(this, slots[i], Ui.posColor(when (slots[i]) { "POR" -> "GK"; "DEF" -> "CB"; "MED" -> "CM"; else -> "CF" }), 52, 13f)
        row.addView(tag, LinearLayout.LayoutParams(dp(56), WRAP))

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(10), 0, 0, 0)
        if (p == null) {
            col.addView(txt("— LIBRE —", 16f, Ui.CAPTION))
        } else {
            col.addView(txt(p.name, 19f, Ui.TEXT))
            if (p.club.isNotEmpty()) col.addView(txt("EN " + p.club.uppercase(), 11f, Ui.INK_SOFT))
        }
        row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))

        if (p != null) {
            val ok = p.group == slots[i]
            val mark = txt(if (ok) "✓" else "~", 22f, if (ok) Ui.TXT_OK else Ui.GOLD)
            mark.gravity = Gravity.END
            row.addView(mark, LinearLayout.LayoutParams(WRAP, WRAP))
            row.isClickable = true
            row.setOnClickListener {
                if (!finished) {
                    lineup[i] = null
                    render()
                }
            }
        }
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.bottomMargin = dp(4)
        row.layoutParams = lp
        return row
    }

    private fun finishRound() {
        val h = honoree ?: return
        if (filled() == 0) {
            Toast.makeText(this, "ARMÁ AL MENOS UN JUGADOR", Toast.LENGTH_SHORT).show()
            return
        }
        finished = true
        picker.active = false
        picker.hide()
        input.setText("")
        input.isEnabled = false
        doneBtn.isEnabled = false
        otherBtn.isEnabled = false
        setStatus("CORRIGIENDO...", Ui.TEXT)
        thread {
            try {
                val r = Supabase.rpc("farewell_best", JSONObject().put("p_player", h)) as JSONObject
                ui.post { showResult(r) }
            } catch (e: Exception) {
                ui.post { showResult(null) }
            }
        }
    }

    private fun showResult(best: JSONObject?) {
        val pts = points()
        val n = filled()
        Scores.submit(this, Scores.FAREWELL, runId, pts, Settings.level(this))
        val gain = Progress.onFarewell(this, n, pts)
        Game.celebrate(this, gain)
        header.setScore(pts.toString())
        setStatus(Game.winMessage("ARMASTE " + n + " DE 11\n+" + pts + " PUNTOS", gain), if (n >= 8) Ui.TXT_OK else Ui.TEXT)

        render()
        if (best != null) {
            val head = Ui.sectionHead(this, "EL ONCE IDEAL (" + best.getInt("total") + " COMPAÑEROS EN TOTAL)", Ui.ACCENT)
            val hlp = LinearLayout.LayoutParams(MATCH, WRAP)
            hlp.topMargin = dp(12)
            hlp.bottomMargin = dp(6)
            listBox.addView(head, hlp)
            val xi = best.getJSONArray("xi")
            for (i in 0 until xi.length()) {
                val x = xi.getJSONObject(i)
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.gravity = Gravity.CENTER_VERTICAL
                row.minimumHeight = dp(44)
                row.setPadding(dp(18), dp(5), dp(22), dp(9))
                row.background = Ui.rowNormal(this)
                row.addView(txt(Pos.group(x.optString("pos")), 14f, Ui.GOLD), LinearLayout.LayoutParams(dp(44), WRAP))
                row.addView(txt(x.getString("name"), 18f, Ui.TEXT), LinearLayout.LayoutParams(0, WRAP, 1f))
                val lp = LinearLayout.LayoutParams(MATCH, WRAP)
                lp.bottomMargin = dp(4)
                listBox.addView(row, lp)
            }
        }
        doneBtn.text = "NUEVO HOMENAJE"
        doneBtn.isEnabled = true
        otherBtn.visibility = View.GONE
    }
}
