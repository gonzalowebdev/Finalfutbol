package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val ui = Handler(Looper.getMainLooper())

    private var score = 0
    private var correctName = ""
    private var answered = false

    private lateinit var header: HeaderBar
    private lateinit var imageView: ImageView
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

        header = HeaderBar(this, "¿Quién es?", true, Settings.summary(this))
        header.setScoreText("PTS  0")
        root.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(12), dp(12), dp(12))

        // Panel con la foto sobre fondo de estudio
        val frame = FrameLayout(this)
        frame.background = Ui.panel(this)
        frame.setPadding(dp(6), dp(6), dp(6), dp(6))
        imageView = ImageView(this)
        imageView.scaleType = ImageView.ScaleType.FIT_CENTER
        imageView.background = Ui.grad(Color.parseColor("#B7C9DD"), Color.parseColor("#6F8CAD"), Ui.dpf(this, 3f))
        frame.addView(imageView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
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

    private fun loadRound() {
        answered = false
        retryButton.visibility = View.GONE
        setMessage("CARGANDO...", Color.WHITE)
        imageView.setImageDrawable(null)
        rows.forEach { it.text = ""; it.show(OptionRow.State.OFF) }

        thread {
            try {
                val round = Supabase.rpc("quiz_photo_round", Settings.body(this)) as JSONObject
                val name = round.getString("name")
                val wrong = round.getJSONArray("wrong")
                val options = (listOf(name) + (0 until wrong.length()).map { wrong.getString(it) }).shuffled()
                val bitmap = Supabase.bitmap(round.getString("image_url"))
                ui.post {
                    correctName = name
                    imageView.setImageBitmap(bitmap)
                    setMessage("¿QUIÉN ES ESTE JUGADOR?", Color.WHITE)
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
            ui.postDelayed({ loadRound() }, 800)
        } else {
            row.show(OptionRow.State.WRONG)
            setMessage("INCORRECTO", Ui.TXT_BAD)
        }
    }
}
