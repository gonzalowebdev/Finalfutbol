package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.min

class ContextoActivity : Activity() {

    private data class Guess(val profile: Api.Profile, val score: Int, val detail: String)

    private val ui = Handler(Looper.getMainLooper())
    private var secret: Api.Profile? = null
    private var secretClubs: List<Api.Club> = emptyList()
    private val guesses = ArrayList<Guess>()
    private var finished = true
    private var attempts = 0

    private lateinit var statusView: TextView
    private lateinit var input: EditText
    private lateinit var searchBtn: Button
    private lateinit var listBox: LinearLayout
    private lateinit var endBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        startGame()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(28), dp(16), dp(16))
            setBackgroundColor(Color.WHITE)
        }
        root.addView(TextView(this).apply { text = "Contexto futbolero"; textSize = 24f })
        statusView = TextView(this).apply { textSize = 16f; setPadding(0, dp(6), 0, dp(10)) }
        root.addView(statusView)

        val searchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        input = EditText(this).apply {
            hint = "Apellido del jugador"
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setSingleLine()
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH) { doSearch(); true } else false
            }
        }
        searchBtn = Button(this).apply { text = "Buscar"; setOnClickListener { doSearch() } }
        searchRow.addView(input, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        searchRow.addView(searchBtn)
        root.addView(searchRow)

        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(listBox) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        endBtn = Button(this).apply { isAllCaps = false; setOnClickListener { onEndClick() } }
        root.addView(endBtn)
        setContentView(root)
    }

    private fun startGame() {
        finished = true
        attempts = 0
        guesses.clear()
        secret = null
        listBox.removeAllViews()
        input.setText("")
        input.isEnabled = false
        searchBtn.isEnabled = false
        endBtn.isEnabled = false
        endBtn.text = "Rendirme"
        statusView.setTextColor(Color.DKGRAY)
        statusView.text = "Eligiendo jugador secreto..."
        thread {
            try {
                var chosen: Pair<Api.Profile, List<Api.Club>>? = null
                var tries = 0
                while (chosen == null && tries < 6) {
                    val (p, _) = Api.randomPlayer()
                    val clubs = Api.clubs(p.id)
                    if (clubs.isNotEmpty()) chosen = Pair(Api.profile(p.id), clubs)
                    tries++
                }
                val (prof, clubs) = chosen ?: throw Exception("No se pudo elegir un jugador")
                ui.post {
                    secret = prof
                    secretClubs = clubs
                    finished = false
                    input.isEnabled = true
                    searchBtn.isEnabled = true
                    endBtn.isEnabled = true
                    statusView.text = "Adiviná el jugador secreto. Cuanto más cerca el %, más parecido (clubes, nacionalidad, posición, edad, altura)."
                }
            } catch (e: Exception) {
                ui.post {
                    statusView.setTextColor(Color.RED)
                    statusView.text = "Error: ${e.message}"
                    endBtn.isEnabled = true
                    endBtn.text = "Reintentar"
                }
            }
        }
    }

    private fun onEndClick() {
        val s = secret
        if (s == null || finished) {
            startGame()
        } else {
            finished = true
            input.isEnabled = false
            searchBtn.isEnabled = false
            statusView.setTextColor(Color.rgb(0, 100, 180))
            statusView.text = "Era: ${s.name} (${s.nationality})"
            endBtn.text = "Nueva partida"
        }
    }

    private fun doSearch() {
        if (finished) return
        val q = input.text.toString()
        searchBtn.isEnabled = false
        thread {
            try {
                val results = Api.search(q).take(8)
                ui.post {
                    searchBtn.isEnabled = true
                    if (results.isEmpty()) {
                        Toast.makeText(this, "Sin resultados", Toast.LENGTH_SHORT).show()
                    } else {
                        val labels = results.map { "${it.name} · ${it.nationality} · ${it.age} años" }.toTypedArray()
                        AlertDialog.Builder(this)
                            .setTitle("Elegí el jugador")
                            .setItems(labels) { _, i -> guess(results[i]) }
                            .show()
                    }
                }
            } catch (e: Exception) {
                ui.post {
                    searchBtn.isEnabled = true
                    Toast.makeText(this, e.message ?: "Error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun guess(p: Api.Profile) {
        val s = secret ?: return
        if (finished) return
        if (guesses.any { it.profile.id == p.id }) {
            Toast.makeText(this, "Ya probaste a ${p.name}", Toast.LENGTH_SHORT).show()
            return
        }
        if (p.id == s.id) {
            attempts++
            finished = true
            input.isEnabled = false
            searchBtn.isEnabled = false
            statusView.setTextColor(Color.rgb(0, 140, 0))
            statusView.text = "¡Correcto! Era ${s.name}. Intentos: $attempts"
            endBtn.text = "Nueva partida"
            guesses.add(Guess(p, 100, "¡Es este!"))
            render()
            return
        }
        searchBtn.isEnabled = false
        thread {
            try {
                val clubs = Api.clubs(p.id)
                ui.post {
                    searchBtn.isEnabled = !finished
                    attempts++
                    val shared = clubs.map { it.id }.toSet().intersect(secretClubs.map { it.id }.toSet()).size
                    val sameNat = p.nationality == s.nationality
                    val samePos = p.position == s.position
                    var sc = min(shared, 3) / 3.0 * 35
                    if (sameNat) sc += 20
                    if (samePos) sc += 15
                    sc += maxOf(0.0, 1 - abs(p.age - s.age) / 10.0) * 15
                    if (p.height > 0 && s.height > 0) sc += maxOf(0.0, 1 - abs(p.height - s.height) / 20.0) * 10
                    val ageHint = when {
                        p.age == s.age -> "="
                        p.age < s.age -> "↑ mayor"
                        else -> "↓ menor"
                    }
                    val detail = "Clubes en común: $shared · Nac: ${if (sameNat) "✓" else "✗"} · " +
                        "Pos: ${if (samePos) "✓" else "✗"} · Edad: $ageHint"
                    guesses.add(Guess(p, min(sc.toInt(), 99), detail))
                    input.setText("")
                    render()
                }
            } catch (e: Exception) {
                ui.post {
                    searchBtn.isEnabled = true
                    Toast.makeText(this, e.message ?: "Error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun render() {
        listBox.removeAllViews()
        guesses.sortedByDescending { it.score }.forEach { g ->
            val color = when {
                g.score >= 70 -> Color.rgb(0, 160, 60)
                g.score >= 40 -> Color.rgb(230, 160, 0)
                else -> Color.rgb(210, 50, 50)
            }
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            box.addView(TextView(this).apply {
                text = "${g.profile.name} — ${g.score}%"
                textSize = 17f
                setTextColor(Color.BLACK)
            })
            box.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = g.score
                progressTintList = ColorStateList.valueOf(color)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(12)))
            box.addView(TextView(this).apply { text = g.detail; textSize = 12f; setTextColor(Color.GRAY) })
            listBox.addView(box)
        }
    }
}
