package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import kotlin.concurrent.thread

class CareerActivity : Activity() {

    private val ui = Handler(Looper.getMainLooper())
    private var score = 0
    private var correctName = ""
    private var answered = false

    private lateinit var scoreView: TextView
    private lateinit var logosBox: LinearLayout
    private lateinit var messageView: TextView
    private lateinit var optionButtons: List<Button>
    private lateinit var retryButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        loadRound()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(32), dp(20), dp(20))
            setBackgroundColor(Color.WHITE)
        }
        scoreView = TextView(this).apply { textSize = 22f; text = "Puntos: 0" }
        logosBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val scroll = ScrollView(this).apply { addView(logosBox) }
        messageView = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER }
        retryButton = Button(this).apply {
            text = "Reintentar"
            visibility = View.GONE
            setOnClickListener { loadRound() }
        }
        optionButtons = List(3) { Button(this).apply { isAllCaps = false; textSize = 18f } }

        root.addView(scoreView)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(16); bottomMargin = dp(8)
        })
        root.addView(messageView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)))
        root.addView(retryButton)
        optionButtons.forEach {
            root.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        setContentView(root)
    }

    private fun setOptionsEnabled(enabled: Boolean) = optionButtons.forEach { it.isEnabled = enabled }

    private fun showLogos(bitmaps: List<Bitmap>) {
        logosBox.removeAllViews()
        bitmaps.chunked(4).forEach { chunk ->
            val row = LinearLayout(this@CareerActivity).apply { gravity = Gravity.CENTER }
            chunk.forEach { bmp ->
                val iv = ImageView(this@CareerActivity)
                iv.setImageBitmap(bmp)
                row.addView(iv, LinearLayout.LayoutParams(dp(70), dp(70)).apply {
                    setMargins(dp(6), dp(6), dp(6), dp(6))
                })
            }
            logosBox.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
    }

    private fun loadRound() {
        answered = false
        retryButton.visibility = View.GONE
        messageView.text = "Cargando..."
        messageView.setTextColor(Color.DKGRAY)
        logosBox.removeAllViews()
        setOptionsEnabled(false)
        optionButtons.forEach { it.text = "" }

        thread {
            try {
                var picked: Triple<Api.Player, List<Api.Player>, List<Api.Club>>? = null
                var tries = 0
                while (picked == null && tries < 6) {
                    val (p, squad) = Api.randomPlayer()
                    val clubs = Api.clubs(p.id).take(12)
                    if (clubs.size >= 3) picked = Triple(p, squad, clubs)
                    tries++
                }
                val (correct, squad, clubs) = picked ?: throw Exception("No se encontró un jugador con trayectoria")
                val wrong = squad.filter { it.name != correct.name }.shuffled().take(2)
                if (wrong.size < 2) throw Exception("Plantel insuficiente")
                val options = (wrong + correct).shuffled().map { it.name }
                val logos = clubs.mapNotNull { c ->
                    try { Api.bitmap(c.logo) } catch (e: Exception) { null }
                }
                ui.post {
                    correctName = correct.name
                    showLogos(logos)
                    messageView.text = "¿Qué jugador pasó por estos clubes?"
                    optionButtons.forEachIndexed { i, b ->
                        b.text = options[i]
                        b.isEnabled = true
                        b.setOnClickListener { onAnswer(b) }
                    }
                }
            } catch (e: Exception) {
                ui.post {
                    messageView.setTextColor(Color.RED)
                    messageView.text = "Error: ${e.message}"
                    retryButton.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun onAnswer(button: Button) {
        if (answered) return
        if (button.text.toString() == correctName) {
            answered = true
            score += 10
            scoreView.text = "Puntos: $score"
            messageView.setTextColor(Color.rgb(0, 140, 0))
            messageView.text = "¡Correcto! +10"
            setOptionsEnabled(false)
            ui.postDelayed({ loadRound() }, 800)
        } else {
            button.isEnabled = false
            messageView.setTextColor(Color.RED)
            messageView.text = "Incorrecto"
        }
    }
}
