package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private data class Player(val name: String, val photo: String)

    private val teamIds = listOf(33, 40, 50, 42, 49, 47, 541, 529, 530, 157, 85, 496, 489, 505, 451, 435)
    private val squads = HashMap<Int, List<Player>>()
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
                val squad = getSquad(teamIds.random())
                val correct = squad.random()
                val wrong = squad.filter { it.name != correct.name }.shuffled().take(2)
                if (wrong.size < 2) throw Exception("Plantel insuficiente")
                val options = (wrong + correct).shuffled().map { it.name }
                val bitmap = downloadBitmap(correct.photo)
                ui.post {
                    correctName = correct.name
                    imageView.setImageBitmap(bitmap)
                    messageView.text = "¿Quién es este jugador?"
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
            ui.postDelayed({ loadRound() }, 700)
        } else {
            button.isEnabled = false
            messageView.setTextColor(Color.RED)
            messageView.text = "Incorrecto"
        }
    }

    private fun getSquad(teamId: Int): List<Player> {
        squads[teamId]?.let { return it }
        val conn = URL("https://v3.football.api-sports.io/players/squads?team=$teamId")
            .openConnection() as HttpURLConnection
        conn.setRequestProperty("x-apisports-key", BuildConfig.API_KEY)
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val errors = json.optJSONObject("errors")
            if (errors != null && errors.length() > 0) {
                throw Exception(errors.keys().asSequence().map { errors.getString(it) }.joinToString())
            }
            val response = json.getJSONArray("response")
            if (response.length() == 0) throw Exception("Respuesta vacía de la API")
            val arr = response.getJSONObject(0).getJSONArray("players")
            val list = (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { it.optString("photo").isNotEmpty() && it.optString("name").isNotEmpty() }
                .map { Player(it.getString("name"), it.getString("photo")) }
            squads[teamId] = list
            return list
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadBitmap(url: String): Bitmap {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        try {
            return conn.inputStream.use { BitmapFactory.decodeStream(it) } ?: throw Exception("Imagen inválida")
        } finally {
            conn.disconnect()
        }
    }
}
