package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class CareerActivity : Activity() {

    private var score = 0
    private var correctName = ""
    private var answered = false
    private val runId = System.currentTimeMillis()
    private var streak = 0
    private var wrongInRound = false
    private lateinit var timerBar: TimerBar
    private lateinit var timer: RoundTimer

    private lateinit var header: HeaderBar
    private lateinit var logosBox: LinearLayout
    private lateinit var messageView: TextView
    private lateinit var rows: List<OptionRow>
    private lateinit var retryButton: TextView
    private lateinit var prefetcher: Prefetcher<CareerRound>

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)
        val appCtx = applicationContext
        prefetcher = Prefetcher(2) { Rounds.career(appCtx) }
        buildUi()
        loadRound()
    }

    override fun onDestroy() {
        timer.cancel()
        prefetcher.shutdown()
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL

        header = HeaderBar(this, "Trayectoria", Settings.summary(this), "PUNTOS")
        header.setScore("0")
        root.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(4), dp(12), dp(12))

        logosBox = LinearLayout(this)
        logosBox.orientation = LinearLayout.VERTICAL
        val scroll = ScrollView(this)
        scroll.addView(logosBox)
        val frame = FrameLayout(this)
        frame.background = Ui.panel(this)
        frame.setPadding(dp(8), dp(8), dp(8), dp(8))
        frame.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        body.addView(frame, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        messageView = Ui.messageBar(this)
        val mlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        mlp.topMargin = dp(8)
        mlp.bottomMargin = dp(6)
        body.addView(messageView, mlp)

        timerBar = TimerBar(this)
        timerBar.visibility = View.GONE
        val tlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6))
        tlp.bottomMargin = dp(6)
        body.addView(timerBar, tlp)
        timer = RoundTimer(timerBar) { onTimeout() }

        retryButton = Ui.button(this, "REINTENTAR")
        retryButton.visibility = View.GONE
        retryButton.setOnClickListener { loadRound() }
        body.addView(retryButton, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        rows = List(3) { OptionRow(this, it + 1) }
        rows.forEach {
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = dp(4)
            body.addView(it, lp)
        }
        root.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(Ui.screen(this, root))
    }

    private fun setMessage(text: String, color: Int) {
        messageView.text = text
        messageView.setTextColor(color)
    }

    private fun showLogos(items: List<CareerClub>) {
        logosBox.removeAllViews()
        var n = 0
        items.chunked(3).forEach { chunk ->
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            chunk.forEach { club ->
                n++
                val lp = LinearLayout.LayoutParams(0, dp(96), 1f)
                lp.setMargins(dp(2), dp(2), dp(2), dp(2))
                row.addView(Ui.tile(this, n, club.logo, club.name), lp)
            }
            repeat(3 - chunk.size) {
                val lp = LinearLayout.LayoutParams(0, dp(96), 1f)
                lp.setMargins(dp(2), dp(2), dp(2), dp(2))
                row.addView(View(this), lp)
            }
            logosBox.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
    }

    private fun loadRound() {
        answered = false
        timer.hide()
        retryButton.visibility = View.GONE
        setMessage("CARGANDO...", Color.WHITE)
        logosBox.removeAllViews()
        rows.forEach { it.text = ""; it.setPos(null); it.show(OptionRow.State.OFF) }
        prefetcher.next { res ->
            val r = res.value
            if (r == null) {
                setMessage("ERROR: ${res.error?.message}", Ui.TXT_BAD)
                retryButton.visibility = View.VISIBLE
            } else {
                showRound(r)
            }
        }
    }

    private fun showRound(r: CareerRound) {
        correctName = r.name
        showLogos(r.clubs)
        setMessage("¿QUÉ JUGADOR PASÓ POR ESTOS CLUBES?", Color.WHITE)
        val options = (listOf(Opt(r.name, r.pos)) + r.wrong).shuffled()
        rows.forEachIndexed { i, row ->
            val o = options.getOrNull(i)
            row.text = o?.name ?: ""
            row.setPos(o?.pos)
            row.show(if (o == null) OptionRow.State.OFF else OptionRow.State.NORMAL)
            row.setOnClickListener { onAnswer(row) }
        }
        wrongInRound = false
        if (Settings.level(this) == 3) timer.start(20000L) else timer.hide()
    }

    private fun onAnswer(row: OptionRow) {
        if (answered) return
        if (row.text == correctName) {
            answered = true
            timer.cancel()
            if (!wrongInRound) streak++
            val mult = Progress.multiplier(streak)
            val pts = Math.round(Settings.points(this) * mult).toInt()
            score += pts
            header.setScore(score.toString())
            Scores.submit(this, Scores.CAREER, runId, score, Settings.level(this))
            val gain = Progress.onCorrect(this, Scores.CAREER, Settings.level(this), Settings.scope(this), streak, pts)
            Game.celebrate(this, gain)
            setMessage(Game.message(pts, mult, streak, gain), Ui.TXT_OK)
            rows.forEach { if (it !== row) it.show(OptionRow.State.OFF) }
            row.show(OptionRow.State.CORRECT)
            row.postDelayed({ loadRound() }, Game.delay(gain))
        } else {
            wrongInRound = true
            streak = 0
            row.show(OptionRow.State.WRONG)
            setMessage("INCORRECTO", Ui.TXT_BAD)
            Sfx.bad(this)
        }
    }

    private fun onTimeout() {
        if (answered) return
        answered = true
        streak = 0
        rows.forEach { it.show(if (it.text == correctName) OptionRow.State.CORRECT else OptionRow.State.OFF) }
        setMessage("SE ACABÓ EL TIEMPO", Ui.TXT_BAD)
        Sfx.bad(this)
        messageView.postDelayed({ loadRound() }, 1400)
    }
}
