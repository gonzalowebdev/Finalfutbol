package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import kotlin.concurrent.thread

class CareerActivity : Activity() {

    private class ClubItem(val name: String, val bitmap: Bitmap?)

    private val ui = Handler(Looper.getMainLooper())
    private var score = 0
    private var correctName = ""
    private var answered = false

    private lateinit var header: HeaderBar
    private lateinit var logosBox: LinearLayout
    private lateinit var messageView: TextView
    private lateinit var rows: List<OptionRow>
    private lateinit var retryButton: TextView

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ui.init(this)
        Ui.window(this)
        buildUi()
        loadRound()
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.background = Ui.background(this)

        header = HeaderBar(this, "Trayectoria", true, Settings.summary(this))
        header.setScoreText("PTS  0")
        root.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(12), dp(12), dp(12))

        logosBox = LinearLayout(this)
        logosBox.orientation = LinearLayout.VERTICAL
        logosBox.setPadding(dp(4), dp(4), dp(4), dp(4))
        val scroll = ScrollView(this)
        scroll.addView(logosBox)
        val frame = FrameLayout(this)
        frame.background = Ui.panel(this)
        frame.setPadding(dp(6), dp(6), dp(6), dp(6))
        frame.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        body.addView(frame, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        messageView = Ui.messageBar(this)
        val mlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        mlp.topMargin = dp(10)
        body.addView(messageView, mlp)

        retryButton = Ui.actionButton(this, "REINTENTAR")
        retryButton.visibility = View.GONE
        retryButton.setOnClickListener { loadRound() }
        val rlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        rlp.topMargin = dp(8)
        body.addView(retryButton, rlp)

        rows = List(3) { OptionRow(this, it + 1) }
        rows.forEach {
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = dp(8)
            body.addView(it, lp)
        }
        root.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun setMessage(text: String, color: Int) {
        messageView.text = text
        messageView.setTextColor(color)
    }

    /** Casillero de club: escudo (o nombre si no hay escudo) + número de orden cronológico. */
    private fun tile(n: Int, club: ClubItem): View {
        val f = FrameLayout(this)
        f.background = Ui.grad(Color.parseColor("#EEF0F2"), Color.parseColor("#B4B8BC"), Ui.dpf(this, 4f), dp(1), Color.parseColor("#70757A"))
        if (club.bitmap != null) {
            val iv = ImageView(this)
            iv.scaleType = ImageView.ScaleType.FIT_CENTER
            iv.setPadding(dp(12), dp(12), dp(12), dp(12))
            iv.setImageBitmap(club.bitmap)
            f.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        } else {
            val tv = TextView(this)
            tv.text = club.name
            tv.typeface = Ui.bold
            tv.textSize = 13f
            tv.gravity = Gravity.CENTER
            tv.setTextColor(Color.parseColor("#2E3338"))
            tv.setPadding(dp(6), dp(14), dp(6), dp(6))
            f.addView(tv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        val b = Ui.badge(this, n.toString(), Ui.ACCENT_BLUE, 0, 11f)
        val blp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START)
        blp.setMargins(dp(3), dp(3), 0, 0)
        f.addView(b, blp)
        return f
    }

    private fun showLogos(items: List<ClubItem>) {
        logosBox.removeAllViews()
        var n = 0
        items.chunked(3).forEach { chunk ->
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            chunk.forEach { club ->
                n++
                val lp = LinearLayout.LayoutParams(0, dp(96), 1f)
                lp.setMargins(dp(4), dp(4), dp(4), dp(4))
                row.addView(tile(n, club), lp)
            }
            repeat(3 - chunk.size) {
                val lp = LinearLayout.LayoutParams(0, dp(96), 1f)
                lp.setMargins(dp(4), dp(4), dp(4), dp(4))
                row.addView(View(this), lp)
            }
            logosBox.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
    }

    private fun loadRound() {
        answered = false
        retryButton.visibility = View.GONE
        setMessage("CARGANDO...", Color.WHITE)
        logosBox.removeAllViews()
        rows.forEach { it.text = ""; it.show(OptionRow.State.OFF) }

        thread {
            try {
                val round = Supabase.rpc("quiz_career_round", Settings.body(this)) as JSONObject
                val name = round.getString("name")
                val wrong = round.getJSONArray("wrong")
                val options = (listOf(name) + (0 until wrong.length()).map { wrong.getString(it) }).shuffled()
                val clubsJson = round.getJSONArray("clubs")
                val clubs = (0 until clubsJson.length()).map { clubsJson.getJSONObject(it) }.take(12).map { c ->
                    val logo = if (c.isNull("logo_url")) null else c.getString("logo_url")
                    val bmp = if (logo != null) {
                        try { Supabase.bitmap(logo) } catch (e: Exception) { null }
                    } else null
                    ClubItem(c.getString("name"), bmp)
                }
                ui.post {
                    correctName = name
                    showLogos(clubs)
                    setMessage("¿QUÉ JUGADOR PASÓ POR ESTOS CLUBES?", Color.WHITE)
                    rows.forEachIndexed { i, r ->
                        r.text = options.getOrElse(i) { "" }
                        r.show(if (r.text.isEmpty()) OptionRow.State.OFF else OptionRow.State.NORMAL)
                        r.setOnClickListener { onAnswer(r) }
                    }
                }
            } catch (e: Exception) {
                ui.post {
                    setMessage("ERROR: ${e.message}", Ui.TXT_BAD)
                    retryButton.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun onAnswer(row: OptionRow) {
        if (answered) return
        if (row.text == correctName) {
            answered = true
            val pts = Settings.points(this)
            score += pts
            header.setScoreText("PTS  $score")
            setMessage("¡CORRECTO!  +$pts", Ui.TXT_OK)
            rows.forEach { if (it !== row) it.show(OptionRow.State.OFF) }
            row.show(OptionRow.State.CORRECT)
            ui.postDelayed({ loadRound() }, 900)
        } else {
            row.show(OptionRow.State.WRONG)
            setMessage("INCORRECTO", Ui.TXT_BAD)
        }
    }
}
