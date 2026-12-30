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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import kotlin.concurrent.thread

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

/** Doble casaca: te muestro dos clubes y escribís un jugador que haya pasado por ambos. */
class DoubleActivity : Activity() {

    private class Club(val qid: String, val name: String, val logo: String?)
    private class Card(val box: LinearLayout, val logo: ImageView, val name: TextView)

    private val ui = Handler(Looper.getMainLooper())
    private var a: Club? = null
    private var b: Club? = null
    private var lives = 3
    private var score = 0
    private var correct = 0
    private var runId = 0L
    private var finished = true
    private var busy = false
    private var seq = 0
    private var note = ""
    private val usedPairs = ArrayList<String>()

    private lateinit var header: HeaderBar
    private lateinit var statusView: TextView
    private lateinit var input: EditText
    private lateinit var listBox: LinearLayout
    private lateinit var listFrame: FrameLayout
    private lateinit var picker: PlayerPicker
    private lateinit var cardA: Card
    private lateinit var cardB: Card
    private lateinit var passBtn: TextView
    private lateinit var giveUpBtn: TextView

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)
        buildUi()
        startRun()
    }

    private fun clubCard(): Card {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER_HORIZONTAL
        box.background = Ui.panel(this)
        box.setPadding(dp(8), dp(10), dp(12), dp(14))
        val logo = ImageView(this)
        logo.scaleType = ImageView.ScaleType.FIT_CENTER
        box.addView(logo, LinearLayout.LayoutParams(dp(56), dp(56)))
        val name = TextView(this)
        name.typeface = Ui.title
        name.includeFontPadding = false
        name.textSize = 13f
        name.gravity = Gravity.CENTER
        name.maxLines = 2
        name.setTextColor(Ui.TEXT)
        val nlp = LinearLayout.LayoutParams(MATCH, WRAP)
        nlp.topMargin = dp(6)
        box.addView(name, nlp)
        return Card(box, logo, name)
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        header = HeaderBar(this, "Doble casaca", if (Settings.scope(this) == "ar") "FÚTBOL ARGENTINO" else "TODO EL MUNDO", "PUNTOS")
        header.setScore("0")
        root.addView(header, LinearLayout.LayoutParams(MATCH, WRAP))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(4), dp(12), dp(12))

        statusView = Ui.messageBar(this)
        statusView.textSize = 14f
        statusView.maxLines = 6
        body.addView(statusView, LinearLayout.LayoutParams(MATCH, WRAP))

        val clubs = LinearLayout(this)
        clubs.orientation = LinearLayout.HORIZONTAL
        cardA = clubCard()
        cardB = clubCard()
        val la = LinearLayout.LayoutParams(0, WRAP, 1f)
        la.rightMargin = dp(6)
        clubs.addView(cardA.box, la)
        clubs.addView(cardB.box, LinearLayout.LayoutParams(0, WRAP, 1f))
        val clp = LinearLayout.LayoutParams(MATCH, WRAP)
        clp.topMargin = dp(10)
        body.addView(clubs, clp)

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

        picker = PlayerPicker(this, input, listFrame) { qid, name -> guess(qid, name) }
        val plp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        plp.topMargin = dp(8)
        body.addView(picker.frame, plp)

        val buttons = LinearLayout(this)
        buttons.orientation = LinearLayout.HORIZONTAL
        passBtn = Ui.button(this, "PASAR (-1 VIDA)")
        passBtn.setOnClickListener { if (finished) startRun() else pass() }
        giveUpBtn = Ui.button(this, "RENDIRME", true)
        giveUpBtn.setOnClickListener { if (!finished && !busy) endRun() }
        val dlp = LinearLayout.LayoutParams(0, WRAP, 1f)
        dlp.rightMargin = dp(6)
        buttons.addView(passBtn, dlp)
        buttons.addView(giveUpBtn, LinearLayout.LayoutParams(0, WRAP, 1f))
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

    private fun lock(on: Boolean) {
        busy = on
        input.isEnabled = !on && !finished
        picker.active = !on && !finished
        if (on) picker.hide()
    }

    private fun startRun() {
        lives = 3
        score = 0
        correct = 0
        note = ""
        usedPairs.clear()
        runId = System.currentTimeMillis()
        finished = false
        header.setScore("0")
        listBox.removeAllViews()
        passBtn.text = "PASAR (-1 VIDA)"
        giveUpBtn.visibility = View.VISIBLE
        loadPair()
    }

    /** Nivel 1 (clubes y jugadores muy conocidos) a 3 (más difícil): sube cada 3 aciertos y se corre según la dificultad elegida. */
    private fun tier(): Int = (1 + correct / 3 + (Settings.level(this) - 2)).coerceIn(1, 3)

    private fun updateStatus() {
        setStatus(note + "VIDAS: " + lives + "  ·  ACIERTOS: " + correct + "  ·  NIVEL " + tier() +
            "\nESCRIBÍ UN JUGADOR QUE HAYA PASADO POR LOS DOS CLUBES", Ui.TEXT)
    }

    private fun loadPair() {
        lock(true)
        setStatus("ELIGIENDO CLUBES...", Ui.TEXT)
        thread {
            try {
                val exclude = JSONArray()
                usedPairs.forEach { exclude.put(it) }
                Recent.list(this, "double").forEach { exclude.put(it) }
                val body = JSONObject().put("p_scope", Settings.scope(this)).put("p_exclude", exclude).put("p_tier", tier())
                val r = Supabase.rpc("double_new", body) as JSONObject
                val key = r.getString("key")
                Recent.add(this, "double", key)
                val ca = r.getJSONObject("a")
                val cb = r.getJSONObject("b")
                val clubA = Club(ca.getString("qid"), ca.getString("name"), if (ca.isNull("logo")) null else ca.getString("logo"))
                val clubB = Club(cb.getString("qid"), cb.getString("name"), if (cb.isNull("logo")) null else cb.getString("logo"))
                ui.post {
                    usedPairs.add(key)
                    seq++
                    a = clubA
                    b = clubB
                    showClub(cardA, clubA, seq)
                    showClub(cardB, clubB, seq)
                    lock(false)
                    updateStatus()
                }
            } catch (e: Exception) {
                ui.post {
                    lock(false)
                    input.isEnabled = false
                    setStatus("NO SE PUDO ELEGIR UN PAR DE CLUBES. TOCÁ PASAR PARA REINTENTAR.", Ui.TXT_BAD)
                }
            }
        }
    }

    private fun showClub(card: Card, club: Club, mySeq: Int) {
        card.name.text = club.name.uppercase()
        card.logo.setImageDrawable(null)
        val url = club.logo ?: return
        thread {
            val bmp = try { Supabase.logo(url) } catch (e: Exception) { null }
            if (bmp != null) ui.post { if (mySeq == seq) card.logo.setImageBitmap(bmp) }
        }
    }

    private fun guess(qid: String, name: String) {
        val ca = a ?: return
        val cb = b ?: return
        if (finished || busy) return
        lock(true)
        thread {
            try {
                val r = Supabase.rpc("double_check", JSONObject().put("p_a", ca.qid).put("p_b", cb.qid).put("p_cand", qid)) as JSONObject
                ui.post { onGuess(r, name) }
            } catch (e: Exception) {
                ui.post {
                    lock(false)
                    Toast.makeText(this, "NO SE PUDO VERIFICAR. PROBÁ DE NUEVO", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun onGuess(r: JSONObject, typed: String) {
        if (r.optBoolean("ok")) {
            val pts = 10 + Game.obscurity(r.optInt("sl", 0))
            score += pts
            correct++
            Sfx.ok(this)
            header.setScore(score.toString())
            addHistory(r.optString("name", typed), pts)
            note = "¡CORRECTO! +" + pts + "\n"
            loadPair()
        } else {
            lives--
            Sfx.bad(this)
            note = r.optString("name", typed).uppercase() + " NO JUGÓ EN LOS DOS.\n"
            if (lives <= 0) {
                lock(false)
                endRun()
            } else {
                lock(false)
                updateStatus()
            }
        }
    }

    private fun pass() {
        val ca = a
        val cb = b
        if (finished || busy) return
        lives--
        lock(true)
        if (ca == null || cb == null) {
            if (lives <= 0) { lock(false); endRun() } else loadPair()
            return
        }
        thread {
            val names = try {
                val arr = Supabase.rpc("double_answers", JSONObject().put("p_a", ca.qid).put("p_b", cb.qid)) as JSONArray
                (0 until arr.length()).map { arr.getString(it) }
            } catch (e: Exception) {
                emptyList()
            }
            ui.post {
                note = if (names.isEmpty()) "" else "ERAN: " + names.take(3).joinToString(", ") + "\n"
                if (lives <= 0) {
                    lock(false)
                    endRun()
                } else {
                    loadPair()
                }
            }
        }
    }

    private fun addHistory(name: String, pts: Int) {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.minimumHeight = dp(46)
        row.setPadding(dp(18), dp(6), dp(22), dp(10))
        row.background = Ui.rowFlat(this, Ui.OK_FILL)
        val n = FitText(this)
        n.text = name
        n.typeface = Ui.bold
        n.includeFontPadding = false
        n.textSize = 18f
        n.maxLines = 1
        n.setTextColor(Ui.INK)
        row.addView(n, LinearLayout.LayoutParams(0, WRAP, 1f))
        val p = TextView(this)
        p.text = "+" + pts
        p.typeface = Ui.title
        p.includeFontPadding = false
        p.textSize = 16f
        p.setTextColor(Ui.INK)
        row.addView(p, LinearLayout.LayoutParams(WRAP, WRAP))
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.bottomMargin = dp(4)
        listBox.addView(row, 0, lp)
    }

    private fun endRun() {
        finished = true
        busy = false
        picker.active = false
        picker.hide()
        input.setText("")
        input.isEnabled = false
        Scores.submit(this, Scores.DOUBLE, runId, score, Settings.level(this))
        val gain = Progress.onDouble(this, correct, score)
        Game.celebrate(this, gain)
        setStatus(Game.winMessage(note + "FIN DE LA PARTIDA\n" + correct + " ACIERTOS · " + score + " PUNTOS", gain),
            if (correct > 0) Ui.TXT_OK else Ui.TEXT)
        passBtn.text = "NUEVA PARTIDA"
        giveUpBtn.visibility = View.GONE
    }
}
