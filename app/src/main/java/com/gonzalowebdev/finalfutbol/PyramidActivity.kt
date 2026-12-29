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

/** Teammates: 7 compañeros del jugador oculto, del más difícil al más fácil. Cuanto antes lo adivines, más puntos. */
class PyramidActivity : Activity() {

    private class Clue(val name: String, val club: String)

    private val ui = Handler(Looper.getMainLooper())
    private var secret: String? = null
    private var secretName = ""
    private var clues: List<Clue> = emptyList()
    private var shown = 0
    private var finished = true
    private var runId = 0L

    private lateinit var header: HeaderBar
    private lateinit var statusView: TextView
    private lateinit var input: EditText
    private lateinit var listBox: LinearLayout
    private lateinit var listFrame: FrameLayout
    private lateinit var picker: PlayerPicker
    private lateinit var nextBtn: TextView
    private lateinit var giveUpBtn: TextView

    private fun dp(v: Int) = Ui.dp(this, v)
    private fun value(n: Int) = (8 - n) * 10

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)
        buildUi()
        startGame()
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        header = HeaderBar(this, "Teammates", Settings.summary(this), "VALE")
        header.setScore("70")
        root.addView(header, LinearLayout.LayoutParams(MATCH, WRAP))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(4), dp(12), dp(12))

        statusView = Ui.messageBar(this)
        statusView.textSize = 15f
        statusView.maxLines = 6
        body.addView(statusView, LinearLayout.LayoutParams(MATCH, WRAP))

        input = EditText(this)
        input.hint = "¿QUIÉN ES EL JUGADOR OCULTO?"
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

        picker = PlayerPicker(this, input, listFrame) { qid, name -> guess(qid, name) }
        val plp = LinearLayout.LayoutParams(MATCH, 0, 1f)
        plp.topMargin = dp(8)
        body.addView(picker.frame, plp)

        val buttons = LinearLayout(this)
        buttons.orientation = LinearLayout.HORIZONTAL
        nextBtn = Ui.button(this, "PISTA SIGUIENTE")
        nextBtn.setOnClickListener { onNextClick() }
        giveUpBtn = Ui.button(this, "RENDIRME", true)
        giveUpBtn.setOnClickListener { if (!finished) lose() }
        val nlp = LinearLayout.LayoutParams(0, WRAP, 1f)
        nlp.rightMargin = dp(6)
        buttons.addView(nextBtn, nlp)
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

    private fun startGame() {
        finished = true
        secret = null
        clues = emptyList()
        shown = 0
        picker.active = false
        picker.hide()
        listBox.removeAllViews()
        input.setText("")
        input.isEnabled = false
        nextBtn.text = "PISTA SIGUIENTE"
        nextBtn.isEnabled = false
        giveUpBtn.visibility = View.VISIBLE
        giveUpBtn.isEnabled = false
        header.setScore("70")
        setStatus("ELIGIENDO JUGADOR OCULTO...", Ui.TEXT)
        thread {
            try {
                val body = Settings.body(this).put("p_exclude", Recent.json(this, "pyramid"))
                val r = Supabase.rpc("pyramid_new", body) as JSONObject
                val arr = r.getJSONArray("clues")
                val list = (0 until arr.length()).map { arr.getJSONObject(it) }.map { Clue(it.getString("name"), it.getString("club")) }
                Recent.add(this, "pyramid", r.getString("secret"))
                ui.post {
                    secret = r.getString("secret")
                    secretName = r.getString("name")
                    clues = list
                    runId = System.currentTimeMillis()
                    finished = false
                    picker.active = true
                    input.isEnabled = true
                    giveUpBtn.isEnabled = true
                    reveal("")
                }
            } catch (e: Exception) {
                ui.post {
                    setStatus("NO SE PUDO ARMAR LA PARTIDA. TOCÁ PARA REINTENTAR.", Ui.TXT_BAD)
                    nextBtn.text = "REINTENTAR"
                    nextBtn.isEnabled = true
                    giveUpBtn.visibility = View.GONE
                }
            }
        }
    }

    private fun onNextClick() {
        if (finished) {
            startGame()
        } else if (shown < clues.size) {
            reveal("")
        }
    }

    private fun reveal(prefix: String) {
        shown++
        header.setScore(value(shown).toString())
        setStatus(prefix + "PISTA " + shown + " DE " + clues.size + " · VALE " + value(shown) + " PUNTOS", Ui.TEXT)
        nextBtn.isEnabled = shown < clues.size
        listBox.removeAllViews()
        for (i in shown downTo 1) listBox.addView(clueRow(i, clues[i - 1], i == shown))
    }

    private fun clueRow(n: Int, c: Clue, latest: Boolean): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(dp(18), dp(8), dp(22), dp(12))
        row.background = if (latest) Ui.rowSelected(this) else Ui.rowNormal(this)
        val fg = if (latest) Ui.INK_DARK else Ui.TEXT
        val soft = if (latest) Ui.SEL_SUB else Ui.INK_SOFT
        row.addView(txt("PISTA " + n, 12f, soft))
        val name = txt(c.name, 22f, fg)
        name.maxLines = 1
        row.addView(name)
        val club = txt("COMPAÑERO EN " + c.club.uppercase(), 12f, soft)
        club.maxLines = 1
        row.addView(club)
        val lp = LinearLayout.LayoutParams(MATCH, WRAP)
        lp.bottomMargin = dp(4)
        row.layoutParams = lp
        return row
    }

    private fun txt(t: String, size: Float, color: Int): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.typeface = Ui.body
        tv.includeFontPadding = false
        tv.textSize = size
        tv.setTextColor(color)
        return tv
    }

    private fun guess(qid: String, name: String) {
        if (finished) return
        if (qid == secret) {
            win()
        } else {
            Sfx.bad(this)
            if (shown >= clues.size) {
                lose()
            } else {
                reveal("NO ES " + name.uppercase() + ".\n")
            }
        }
    }

    private fun end() {
        finished = true
        picker.active = false
        picker.hide()
        input.setText("")
        input.isEnabled = false
        giveUpBtn.visibility = View.GONE
        nextBtn.text = "NUEVA PARTIDA"
        nextBtn.isEnabled = true
    }

    private fun win() {
        val points = value(shown)
        end()
        Scores.submit(this, Scores.PYRAMID, runId, points, Settings.level(this))
        val gain = Progress.onPyramid(this, shown, true)
        Game.celebrate(this, gain)
        header.setScore(points.toString())
        setStatus(Game.winMessage("¡ERA " + secretName.uppercase() + "!\n+" + points + " PUNTOS", gain), Ui.TXT_OK)
    }

    private fun lose() {
        end()
        val gain = Progress.onPyramid(this, shown, false)
        Sfx.bad(this)
        header.setScore("0")
        setStatus(Game.winMessage("ERA " + secretName.uppercase(), gain), Ui.TXT_BAD)
    }
}
