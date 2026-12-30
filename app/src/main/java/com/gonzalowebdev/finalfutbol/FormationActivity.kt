package com.gonzalowebdev.finalfutbol

import android.app.Activity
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

/** 4 3 3: en cada formación hay que nombrar jugadores que cumplan una condición tras otra. */
class FormationActivity : Activity() {

    private class Cond(val ctype: String, val cvalue: String, val label: String, val need: Int) {
        val names = ArrayList<String>()
    }

    private val formations = listOf(
        intArrayOf(4, 3, 3), intArrayOf(5, 3, 2), intArrayOf(4, 4, 2), intArrayOf(3, 5, 2),
        intArrayOf(4, 2, 3, 1), intArrayOf(3, 4, 3), intArrayOf(4, 1, 4, 1), intArrayOf(5, 4, 1)
    )

    private val ui = Handler(Looper.getMainLooper())
    private var fIndex = 0
    private var conds: List<Cond> = emptyList()
    private var condIdx = 0
    private var lives = 3
    private var score = 0
    private var runId = 0L
    private var finished = true
    private var busy = false
    private var note = ""
    private val usedQids = HashSet<String>()
    private val usedConds = ArrayList<String>()

    private lateinit var header: HeaderBar
    private lateinit var statusView: TextView
    private lateinit var input: EditText
    private lateinit var listBox: LinearLayout
    private lateinit var listFrame: FrameLayout
    private lateinit var picker: PlayerPicker
    private lateinit var endBtn: TextView
    private lateinit var newBtn: TextView

    private fun dp(v: Int) = Ui.dp(this, v)

    private fun sizes(): IntArray = formations[fIndex % formations.size]
    private fun formationName(): String = sizes().joinToString("-")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)
        buildUi()
        startRun()
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        header = HeaderBar(this, "4 3 3", if (Settings.scope(this) == "ar") "FÚTBOL ARGENTINO" else "TODO EL MUNDO", "PUNTOS")
        header.setScore("0")
        root.addView(header, LinearLayout.LayoutParams(MATCH, WRAP))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(4), dp(12), dp(12))

        statusView = Ui.messageBar(this)
        statusView.textSize = 14f
        statusView.maxLines = 6
        body.addView(statusView, LinearLayout.LayoutParams(MATCH, WRAP))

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
        val ilp = LinearLayout.LayoutParams(MATCH, WRAP)
        ilp.topMargin = dp(10)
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

        picker = PlayerPicker(this, input, listFrame) { qid, name -> pick(qid, name) }
        val plp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        plp.topMargin = dp(8)
        body.addView(picker.frame, plp)

        endBtn = Ui.button(this, "RENDIRME", true)
        endBtn.setOnClickListener { if (!finished && !busy) endRun() }
        newBtn = Ui.button(this, "NUEVA PARTIDA")
        newBtn.setOnClickListener { startRun() }
        newBtn.visibility = View.GONE
        val blp = LinearLayout.LayoutParams(MATCH, WRAP)
        blp.topMargin = dp(8)
        body.addView(endBtn, blp)
        body.addView(newBtn, LinearLayout.LayoutParams(MATCH, WRAP))

        root.addView(body, LinearLayout.LayoutParams(MATCH, 0, 1f))
        setContentView(Ui.screen(this, root))
    }

    private fun setStatus(text: String, color: Int) {
        statusView.text = text
        statusView.setTextColor(color)
    }

    private fun lock(on: Boolean) {
        busy = on
        input.isEnabled = !on && !finished
        picker.active = !on && !finished
        if (on) picker.hide()
    }

    private fun startRun() {
        lives = 3
        score = 0
        fIndex = 0
        note = ""
        usedConds.clear()
        runId = System.currentTimeMillis()
        finished = false
        header.setScore("0")
        endBtn.visibility = View.VISIBLE
        newBtn.visibility = View.GONE
        loadFormation()
    }

    /** Nivel 1 (condiciones fáciles) a 3 (más difíciles): sube cada 2 formaciones y se corre según la dificultad elegida. */
    private fun tier(): Int = (1 + fIndex / 2 + (Settings.level(this) - 2)).coerceIn(1, 3)

    private fun updateStatus() {
        setStatus(note + "FORMACIÓN " + formationName() + "  ·  VIDAS: " + lives + "  ·  NIVEL " + tier() +
            "\nCONDICIÓN " + (condIdx + 1) + " DE " + conds.size, Ui.TEXT)
    }

    private fun loadFormation() {
        lock(true)
        listBox.removeAllViews()
        setStatus("ARMANDO LA FORMACIÓN " + formationName() + "...", Ui.TEXT)
        val sz = sizes()
        thread {
            try {
                val arr = JSONArray()
                sz.forEach { arr.put(it) }
                val ex = JSONArray()
                usedConds.forEach { ex.put(it) }
                val body = JSONObject().put("p_scope", Settings.scope(this)).put("p_sizes", arr).put("p_exclude", ex).put("p_tier", tier())
                val r = Supabase.rpc("formation_new", body) as JSONArray
                val list = (0 until r.length()).map { r.getJSONObject(it) }.map {
                    Cond(it.getString("ctype"), it.getString("cvalue"), it.getString("label"), it.getInt("need"))
                }
                ui.post {
                    list.forEach { usedConds.add(it.ctype + "|" + it.cvalue) }
                    conds = list
                    condIdx = 0
                    usedQids.clear()
                    lock(false)
                    render()
                    updateStatus()
                }
            } catch (e: Exception) {
                ui.post {
                    lock(false)
                    input.isEnabled = false
                    setStatus("NO SE PUDO ARMAR LA FORMACIÓN. TOCÁ RENDIRME Y EMPEZÁ DE NUEVO.", Ui.TXT_BAD)
                }
            }
        }
    }

    private fun txt(t: String, size: Float, color: Int, title: Boolean): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.typeface = if (title) Ui.title else Ui.body
        tv.includeFontPadding = false
        tv.textSize = size
        tv.setTextColor(color)
        return tv
    }

    private fun render() {
        listBox.removeAllViews()
        for (i in condIdx downTo 0) {
            if (i >= conds.size) continue
            val c = conds[i]
            val current = i == condIdx
            val fg = if (current) Ui.SEL_TEXT else Ui.INK
            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setPadding(dp(18), dp(10), dp(22), dp(14))
            card.background = if (current) Ui.rowSelected(this) else Ui.rowFlat(this, Ui.OK_FILL)

            val top = LinearLayout(this)
            top.orientation = LinearLayout.HORIZONTAL
            top.gravity = Gravity.CENTER_VERTICAL
            val label = txt(c.label.uppercase(), 15f, fg, true)
            top.addView(label, LinearLayout.LayoutParams(0, WRAP, 1f))
            top.addView(txt(c.names.size.toString() + "/" + c.need, 17f, fg, true), LinearLayout.LayoutParams(WRAP, WRAP))
            card.addView(top)

            val names = if (c.names.isEmpty()) "Escribí jugadores que cumplan la condición" else c.names.joinToString(", ")
            val sub = txt(names, 13f, if (current) Ui.SEL_SUB else Ui.INK, false)
            sub.setLineSpacing(0f, 1.2f)
            val slp = LinearLayout.LayoutParams(MATCH, WRAP)
            slp.topMargin = dp(5)
            card.addView(sub, slp)

            val lp = LinearLayout.LayoutParams(MATCH, WRAP)
            lp.bottomMargin = dp(4)
            listBox.addView(card, lp)
        }
    }

    private fun pick(qid: String, name: String) {
        if (finished || busy || condIdx >= conds.size) return
        if (qid in usedQids) {
            Toast.makeText(this, "YA LO NOMBRASTE EN ESTA FORMACIÓN", Toast.LENGTH_SHORT).show()
            return
        }
        val c = conds[condIdx]
        lock(true)
        thread {
            try {
                val r = Supabase.rpc("formation_check", JSONObject()
                    .put("p_ctype", c.ctype).put("p_cvalue", c.cvalue).put("p_cand", qid).put("p_scope", Settings.scope(this))) as JSONObject
                ui.post { onCheck(r, qid, name) }
            } catch (e: Exception) {
                ui.post {
                    lock(false)
                    Toast.makeText(this, "NO SE PUDO VERIFICAR. PROBÁ DE NUEVO", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun onCheck(r: JSONObject, qid: String, typed: String) {
        val c = conds[condIdx]
        val name = r.optString("name", typed)
        if (r.optBoolean("ok")) {
            usedQids.add(qid)
            c.names.add(name)
            score += 10
            Sfx.ok(this)
            header.setScore(score.toString())
            note = ""
            lock(false)
            if (c.names.size >= c.need) completeCondition() else {
                render()
                updateStatus()
            }
        } else {
            lives--
            Sfx.bad(this)
            note = name.uppercase() + " NO CUMPLE LA CONDICIÓN.\n"
            lock(false)
            if (lives <= 0) endRun() else updateStatus()
        }
    }

    private fun completeCondition() {
        if (condIdx < conds.size - 1) {
            condIdx++
            render()
            updateStatus()
            return
        }
        val bonus = 30 + 10 * fIndex
        score += bonus
        header.setScore(score.toString())
        fIndex++
        lives = minOf(3, lives + 1)
        Sfx.win(this)
        note = "¡FORMACIÓN COMPLETA! +" + bonus + "\nPASÁS A LA " + formationName() + "\n"
        loadFormation()
    }

    private fun endRun() {
        finished = true
        busy = false
        picker.active = false
        picker.hide()
        input.setText("")
        input.isEnabled = false
        Scores.submit(this, Scores.FORMATION, runId, score, Settings.level(this))
        val gain = Progress.onFormation(this, fIndex, score)
        Game.celebrate(this, gain)
        setStatus(Game.winMessage(note + "FIN DE LA PARTIDA\nFORMACIONES COMPLETAS: " + fIndex + " · " + score + " PUNTOS", gain),
            if (fIndex > 0) Ui.TXT_OK else Ui.TEXT)
        endBtn.visibility = View.GONE
        newBtn.visibility = View.VISIBLE
    }
}
