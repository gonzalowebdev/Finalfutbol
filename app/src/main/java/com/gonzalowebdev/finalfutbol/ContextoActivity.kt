package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import kotlin.concurrent.thread
import kotlin.math.ln
import kotlin.math.max

class ContextoActivity : Activity() {

    private class Guess(val name: String, val rank: Int, val total: Int, val detail: String)

    private val ui = Handler(Looper.getMainLooper())
    private var secret: String? = null
    private val guesses = ArrayList<Guess>()
    private val tried = HashSet<String>()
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
            hint = "Nombre del jugador"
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
        tried.clear()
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
                val qid = Supabase.rpc("contexto_new") as String
                ui.post {
                    secret = qid
                    finished = false
                    input.isEnabled = true
                    searchBtn.isEnabled = true
                    endBtn.isEnabled = true
                    statusView.text = "Adiviná el jugador secreto. El número es el ranking: #1 es el más parecido (clubes, nacionalidad, posición, edad, altura)."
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
            return
        }
        endBtn.isEnabled = false
        thread {
            try {
                val info = Supabase.rpc("contexto_reveal", JSONObject().put("p_secret", s)) as JSONObject
                ui.post {
                    finished = true
                    input.isEnabled = false
                    searchBtn.isEnabled = false
                    statusView.setTextColor(Color.rgb(0, 100, 180))
                    statusView.text = "Era: ${info.getString("name")} (${info.optString("nationality")})"
                    endBtn.text = "Nueva partida"
                    endBtn.isEnabled = true
                }
            } catch (e: Exception) {
                ui.post {
                    endBtn.isEnabled = true
                    Toast.makeText(this, e.message ?: "Error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun doSearch() {
        if (finished) return
        val q = input.text.toString().trim()
        if (q.length < 3) {
            Toast.makeText(this, "Escribí al menos 3 letras", Toast.LENGTH_SHORT).show()
            return
        }
        searchBtn.isEnabled = false
        thread {
            try {
                val results = Supabase.rpc("contexto_search", JSONObject().put("q", q)) as JSONArray
                ui.post {
                    searchBtn.isEnabled = true
                    if (results.length() == 0) {
                        Toast.makeText(this, "Sin resultados", Toast.LENGTH_SHORT).show()
                    } else {
                        val items = (0 until results.length()).map { results.getJSONObject(it) }
                        val labels = items.map {
                            val year = if (it.isNull("birth_year")) "" else " · ${it.getInt("birth_year")}"
                            val club = if (it.isNull("club")) "" else " · ${it.getString("club")}"
                            "${it.getString("name")}$year$club"
                        }.toTypedArray()
                        AlertDialog.Builder(this)
                            .setTitle("Elegí el jugador")
                            .setItems(labels) { _, i -> guess(items[i].getString("qid")) }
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

    private fun guess(qid: String) {
        val s = secret ?: return
        if (finished) return
        if (!tried.add(qid)) {
            Toast.makeText(this, "Ya probaste a ese jugador", Toast.LENGTH_SHORT).show()
            return
        }
        searchBtn.isEnabled = false
        thread {
            try {
                val r = Supabase.rpc("contexto_guess",
                    JSONObject().put("p_secret", s).put("p_guess", qid)) as JSONObject
                ui.post {
                    searchBtn.isEnabled = !finished
                    attempts++
                    val age = when {
                        r.isNull("secret_is_older") -> "?"
                        r.getBoolean("secret_is_older") -> "↑ el secreto es mayor"
                        else -> "↓ el secreto es menor"
                    }
                    fun mark(k: String) = if (r.optBoolean(k)) "✓" else "✗"
                    val detail = "Clubes en común: ${r.getInt("shared_clubs")} · Nac: ${mark("same_nationality")} · " +
                        "Pos: ${mark("same_position")} · Liga: ${mark("same_league")} · Edad: $age"
                    guesses.add(Guess(r.getString("name"), r.getInt("rank"), r.getInt("total"), detail))
                    input.setText("")
                    if (r.optBoolean("won")) {
                        finished = true
                        input.isEnabled = false
                        searchBtn.isEnabled = false
                        statusView.setTextColor(Color.rgb(0, 140, 0))
                        statusView.text = "¡Correcto! Era ${r.getString("name")}. Intentos: $attempts"
                        endBtn.text = "Nueva partida"
                    }
                    render()
                }
            } catch (e: Exception) {
                ui.post {
                    tried.remove(qid)
                    searchBtn.isEnabled = true
                    Toast.makeText(this, e.message ?: "Error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun render() {
        listBox.removeAllViews()
        guesses.sortedBy { it.rank }.forEach { g ->
            val color = when {
                g.rank <= 50 -> Color.rgb(0, 160, 60)
                g.rank <= 500 -> Color.rgb(230, 160, 0)
                else -> Color.rgb(210, 50, 50)
            }
            // barra en escala logarítmica: rank 1 = llena, rank = total = vacía
            val fill = (100 * (1 - ln(g.rank.toDouble()) / ln(max(g.total, 2).toDouble()))).toInt().coerceIn(2, 100)
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            box.addView(TextView(this).apply {
                text = "#${g.rank}  ${g.name}"
                textSize = 17f
                setTextColor(Color.BLACK)
            })
            box.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = fill
                progressTintList = ColorStateList.valueOf(color)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(12)))
            box.addView(TextView(this).apply { text = g.detail; textSize = 12f; setTextColor(Color.GRAY) })
            listBox.addView(box)
        }
    }
}
