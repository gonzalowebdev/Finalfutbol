package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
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

    private lateinit var scoreView: TextView
    private lateinit var imageView: ImageView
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
        imageView = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        messageView = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER }
        retryButton = Button(this).apply {
            text = "Reintentar"
            visibility = View.GONE
            setOnClickListener { loadRound() }
        }
        optionButtons = List(3) {
            Button(this).apply { isAllCaps = false; textSize = 18f }
        }

        root.addView(scoreView)
        root.addView(imageView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(16); bottomMargin = dp(8)
        })
        root.addView(messageView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)))
        root.addView(retryButton)
        optionButtons.forEach { root.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)) }
        setContentView(root)
    }

    private fun setOptionsEnabled(enabled: Boolean) = optionButtons.forEach { it.isEnabled = enabled }

    private fun loadRound() {
        answered = false
        retryButton.visibility = View.GONE
        messageView.text = "Cargando..."
        messageView.setTextColor(Color.DKGRAY)
        imageView.setImageDrawable(null)
        setOptionsEnabled(false)
        optionButtons.forEach { it.text = "" }

        thread {
            try {
                val round = Supabase.rpc("quiz_photo_round") as JSONObject
                val name = round.getString("name")
                val wrong = round.getJSONArray("wrong")
                val options = (listOf(name) + (0 until wrong.length()).map { wrong.getString(it) }).shuffled()
                val bitmap = Supabase.bitmap(round.getString("image_url"))
                ui.post {
                    correctName = name
                    imageView.setImageBitmap(bitmap)
                    messageView.text = "¿Quién es este jugador?"
                    optionButtons.forEachIndexed { i, b ->
                        b.text = options.getOrElse(i) { "" }
                        b.isEnabled = b.text.isNotEmpty()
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
            ui.postDelayed({ loadRound() }, 700)
        } else {
            button.isEnabled = false
            messageView.setTextColor(Color.RED)
            messageView.text = "Incorrecto"
        }
    }
}
