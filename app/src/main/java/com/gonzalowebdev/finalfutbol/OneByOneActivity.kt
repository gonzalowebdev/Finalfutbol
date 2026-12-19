package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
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

/** 1 X 1: te toca un plantel (club y temporada), nombrás a los que recuerdes y al final se corrige. */
class OneByOneActivity : Activity() {

    private class Sug(val qid: String, val name: String, val sub: String)
    private class Pick(val qid: String, val name: String, val sub: String)

    private val ui = Handler(Looper.getMainLooper())
    private var clubQid: String? = null
    private var season = 0
    private var total = 0
    private var label = ""
    private var runId = 0L
    private var finished = true
    private val picks = ArrayList<Pick>()

    private var seq = 0
    private var pending: Runnable? = null
    private var suggestions: List<Sug> = emptyList()

    private lateinit var header: HeaderBar
    private lateinit var statusView: TextView
    private lateinit var input: EditText
    private lateinit var listBox: LinearLayout
    private lateinit var listFrame: FrameLayout
    private lateinit var sugBox: LinearLayout
    private lateinit var sugFrame: FrameLayout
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

        header = HeaderBar(this, "1 X 1", if (Settings.scope(this) == "ar") "FÚTBOL ARGENTINO" else "TODO EL MUNDO", "NOMBRADOS")
        header.setScore("0")
        root.addView(header, LinearLayout.LayoutParams(MATCH, WRAP))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(4), dp(12), dp(12))

        statusView = Ui.messageBar(this)
        statusView.textSize = 15f
        statusView.maxLines = 6
        body.addView(statusView, LinearLayout.LayoutParams(MATCH, WRAP))

        input = EditText(this)
        input.hint = "ESCRIBÍ UN JUGADOR..."
        input.setHintTextColor(Ui.CAPTION)
        input.setTextColor(Ui.INK)
        input.typeface = Ui.body
        input.textSize = 21f
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        input.imeOptions = EditorInfo.IME_ACTION_DONE
        input.setSingleLine()
        input.setPadding(dp(14), dp(11), dp(14), dp(11))
        input.background = Ui.inputBg(this)
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { onTextEdited(s?.toString() ?: "") }
        })
        input.setOnEditorActionListener { _, _, _ ->
            suggestions.firstOrNull()?.let { pick(it) }
            true
        }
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

        sugBox = LinearLayout(this)
        sugBox.orientation = LinearLayout.VERTICAL
        val sugScroll = ScrollView(this)
        sugScroll.addView(sugBox)
        sugFrame = FrameLayout(this)
        sugFrame.addView(sugScroll, FrameLayout.LayoutParams(MATCH, MATCH))
        sugFrame.visibility = View.GONE
        val sflp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        sflp.topMargin = dp(8)
        body.addView(sugFrame, sflp)

        val buttons = LinearLayout(this)
        buttons.orientation = LinearLayout.HORIZONTAL
        doneBtn = Ui.button(this, "LISTO")
        doneBtn.setOnClickListener { if (finished && clubQid == null) startRound() else if (finished) startRound() else submit() }
        otherBtn = Ui.button(this, "OTRO PLANTEL", true)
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

    // ---------- Autocompletado (igual que Contexto) ----------

    private fun onTextEdited(text: String) {
        pending?.let { ui.removeCallbacks(it) }
        seq++
        val mySeq = seq
        val q = text.trim()
        if (q.length < 2 || finished) {
            showSuggestions(emptyList(), false)
            return
        }
        val r = Runnable { fetchSuggestions(q, mySeq) }
        pending = r
        ui.postDelayed(r, 200)
    }

    private fun fetchSuggestions(q: String, mySeq: Int) {
        thread {
            try {
                val arr = Supabase.rpc("contexto_search", JSONObject().put("q", q)) as JSONArray
                val list = (0 until arr.length()).map { arr.getJSONObject(it) }.map {
                    Sug(it.getString("qid"), it.getString("name"), subtitle(it))
                }
                ui.post { if (mySeq == seq) showSuggestions(list, true) }
            } catch (e: Exception) {
                ui.post { if (mySeq == seq) showSuggestions(emptyList(), false) }
            }
        }
    }

    private fun subtitle(it: JSONObject): String {
        val parts = ArrayList<String>()
        if (!it.isNull("nationality")) parts.add(it.getString("nationality"))
        if (!it.isNull("birth_year")) parts.add(it.getInt("birth_year").toString())
        if (!it.isNull("club")) parts.add(it.getString("club"))
        return parts.joinToString(" · ")
    }

    private fun showSuggestions(list: List<Sug>, searched: Boolean) {
        suggestions = list
        sugBox.removeAllViews()
        if (list.isEmpty() && !searched) {
            sugFrame.visibility = View.GONE
            listFrame.visibility = View.VISIBLE
            return
        }
        if (list.isEmpty()) {
            val none = TextView(this)
            none.text = "SIN RESULTADOS"
            none.typeface = Ui.title
            none.textSize = 15f
            none.setTextColor(Ui.CAPTION)
            none.gravity = Gravity.CENTER
            none.setPadding(dp(8), dp(18), dp(8), dp(18))
            sugBox.addView(none)
        }
        list.forEach { sugBox.addView(sugRow(it)) }
        listFrame.visibility = View.GONE
        sugFrame.visibility = View.VISIBLE
    }

    private fun sugRow(s: Sug): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(dp(30), dp(8), dp(26), dp(8))
        row.isClickable = true
        row.background = Ui.rowStates(this)
        val name = TextView(this)
        name.text = s.name
        name.typeface = Ui.body
        name.textSize = 21f
        name.maxLines = 1
        name.setTextColor(Ui.textOnRow())
        name.isDuplicateParentStateEnabled = true
        row.addView(name)
        if (s.sub.isNotEmpty()) {
            val d = TextView(this)
            d.text = s.sub
            d.typeface = Ui.body
            d.textSize = 13f
            d.maxLines = 1
            d.setTextColor(Ui.softOnRow())
            d.isDuplicateParentStateEnabled = true
            row.addView(d)
        }
        row.setOnClickListener { pick(s) }
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.setMargins(0, dp(2), 0, dp(2))
        row.layoutParams = lp
        return row
    }

    private fun pick(s: Sug) {
        if (finished) return
        input.setText("")
        showSuggestions(emptyList(), false)
        if (picks.any { it.qid == s.qid }) {
            Toast.makeText(this, "YA LO NOMBRASTE", Toast.LENGTH_SHORT).show()
            return
        }
        picks.add(0, Pick(s.qid, s.name, s.sub))
        renderPicks()
    }

    // ---------- Partida ----------

    private fun startRound() {
        finished = true
        clubQid = null
        picks.clear()
        listBox.removeAllViews()
        header.setLabel("NOMBRADOS")
        header.setScore("0")
        input.setText("")
        input.isEnabled = false
        doneBtn.text = "LISTO"
        doneBtn.isEnabled = false
        otherBtn.visibility = View.VISIBLE
        otherBtn.isEnabled = false
        setStatus("ELIGIENDO PLANTEL...", Color.WHITE)
        thread {
            try {
                val body = JSONObject().put("p_scope", Settings.scope(this)).put("p_exclude", Recent.json(this, "onebyone"))
                val r = Supabase.rpc("onebyone_new", body) as JSONObject
                Recent.add(this, "onebyone", r.getString("club_qid") + "|" + r.getInt("season"))
                ui.post {
                    clubQid = r.getString("club_qid")
                    season = r.getInt("season")
                    total = r.getInt("total")
                    label = r.getString("label").uppercase()
                    runId = System.currentTimeMillis()
                    finished = false
                    input.isEnabled = true
                    doneBtn.isEnabled = true
                    otherBtn.isEnabled = true
                    setStatus(label + "\nPLANTEL DE " + total + " JUGADORES", Color.WHITE)
                    renderPicks()
                }
            } catch (e: Exception) {
                ui.post {
                    setStatus("NO SE PUDO ELEGIR UN PLANTEL. REINTENTÁ.", Ui.TXT_BAD)
                    otherBtn.isEnabled = true
                }
            }
        }
    }

    private fun renderPicks() {
        header.setScore(picks.size.toString())
        listBox.removeAllViews()
        if (picks.isEmpty()) {
            val hint = TextView(this)
            hint.text = "TODAVÍA NO NOMBRASTE A NADIE"
            hint.typeface = Ui.title
            hint.textSize = 15f
            hint.setTextColor(Ui.CAPTION)
            hint.gravity = Gravity.CENTER
            hint.setPadding(dp(8), dp(24), dp(8), dp(24))
            listBox.addView(hint)
            return
        }
        picks.forEach { p -> listBox.addView(pickRow(p)) }
    }

    private fun pickRow(p: Pick): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(30), dp(8), dp(22), dp(8))
        row.background = Ui.rowNormal(this)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.addView(text(p.name, 20f, Color.WHITE, 1))
        if (p.sub.isNotEmpty()) col.addView(text(p.sub, 12f, Ui.INK_SOFT, 1))
        row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))

        val x = text("✕", 20f, Ui.INK_SOFT, 1)
        x.setPadding(dp(14), dp(6), dp(6), dp(6))
        x.isClickable = true
        x.setOnClickListener {
            if (!finished) {
                picks.remove(p)
                renderPicks()
            }
        }
        row.addView(x, LinearLayout.LayoutParams(WRAP, WRAP))

        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.bottomMargin = dp(4)
        row.layoutParams = lp
        return row
    }

    private fun text(t: String, size: Float, color: Int, lines: Int): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.typeface = Ui.body
        tv.textSize = size
        tv.maxLines = lines
        tv.setTextColor(color)
        return tv
    }

    private fun submit() {
        val club = clubQid ?: return
        if (picks.isEmpty()) {
            Toast.makeText(this, "NOMBRÁ AL MENOS UN JUGADOR", Toast.LENGTH_SHORT).show()
            return
        }
        finished = true
        input.setText("")
        input.isEnabled = false
        showSuggestions(emptyList(), false)
        doneBtn.isEnabled = false
        otherBtn.isEnabled = false
        setStatus("CORRIGIENDO...", Color.WHITE)
        val arr = JSONArray()
        picks.forEach { arr.put(it.qid) }
        thread {
            try {
                val r = Supabase.rpc("onebyone_check",
                    JSONObject().put("p_club", club).put("p_season", season).put("p_guess", arr)) as JSONObject
                ui.post { showResult(r) }
            } catch (e: Exception) {
                ui.post {
                    finished = false
                    input.isEnabled = true
                    doneBtn.isEnabled = true
                    otherBtn.isEnabled = true
                    setStatus("NO SE PUDO CORREGIR. TOCÁ LISTO PARA REINTENTAR.", Ui.TXT_BAD)
                }
            }
        }
    }

    private fun names(a: JSONArray): List<String> = (0 until a.length()).map { a.getString(it) }

    private fun showResult(r: JSONObject) {
        val hits = names(r.getJSONArray("hits"))
        val doubtful = names(r.getJSONArray("doubtful"))
        val wrong = names(r.getJSONArray("wrong"))
        val missed = names(r.getJSONArray("missed"))
        val tot = r.getInt("total")

        header.setLabel("ACIERTOS")
        header.setScore(hits.size.toString() + "/" + tot)
        Scores.submit(this, Scores.ONEBYONE, runId, hits.size, Settings.level(this))
        val gain = Progress.onOneByOne(this, hits.size, tot, wrong.size)
        if (hits.isNotEmpty()) Game.celebrate(this, gain) else Sfx.bad(this)
        val good = hits.size * 2 >= tot
        setStatus(Game.winMessage(label + "\nACERTASTE " + hits.size + " DE " + tot, gain), if (good) Ui.TXT_OK else Color.WHITE)

        listBox.removeAllViews()
        section("ACIERTOS (" + hits.size + ")", Ui.TXT_OK, hits, "✓", Kind.HIT)
        section("ERRORES (" + wrong.size + ")", Ui.TXT_BAD, wrong, "✗", Kind.WRONG)
        section("DUDOSOS · NO SUMAN NI RESTAN", Ui.GOLD, doubtful, "?", Kind.DOUBT)
        section("FALTARON (" + missed.size + ")", Ui.CAPTION, missed, "—", Kind.MISSED)

        listFrame.visibility = View.VISIBLE
        sugFrame.visibility = View.GONE
        doneBtn.text = "NUEVO PLANTEL"
        doneBtn.isEnabled = true
        otherBtn.visibility = View.GONE
    }

    private enum class Kind { HIT, WRONG, DOUBT, MISSED }

    private fun section(title: String, color: Int, list: List<String>, mark: String, kind: Kind) {
        if (list.isEmpty()) return
        val head = text(title, 16f, color, 1)
        head.typeface = Ui.title
        head.setPadding(dp(4), dp(10), 0, dp(4))
        listBox.addView(head)
        list.forEach { listBox.addView(resultRow(it, mark, kind)) }
    }

    private fun resultRow(name: String, mark: String, kind: Kind): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.minimumHeight = dp(46)
        row.setPadding(dp(30), dp(6), dp(26), dp(6))
        var fg = Color.WHITE
        when (kind) {
            Kind.HIT -> row.background = Ui.rowFlat(this, Color.parseColor("#34B24A"), Color.parseColor("#1B7A2E"), Color.parseColor("#0E4A1A"))
            Kind.WRONG -> row.background = Ui.rowFlat(this, Color.parseColor("#D9503F"), Color.parseColor("#8E241C"), Color.parseColor("#5E1812"))
            Kind.DOUBT -> row.background = Ui.rowFlat(this, Color.parseColor("#B9871A"), Color.parseColor("#7A5A10"), Color.parseColor("#4D3808"))
            Kind.MISSED -> {
                row.background = Ui.rowNormal(this)
                fg = Ui.INK_SOFT
            }
        }
        row.addView(text(name, 19f, fg, 1), LinearLayout.LayoutParams(0, WRAP, 1f))
        val m = text(mark, 22f, fg, 1)
        m.gravity = Gravity.END
        row.addView(m, LinearLayout.LayoutParams(WRAP, WRAP))
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.bottomMargin = dp(4)
        row.layoutParams = lp
        return row
    }
}
