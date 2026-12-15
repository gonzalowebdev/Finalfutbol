package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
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
import kotlin.math.ln
import kotlin.math.max

class ContextoActivity : Activity() {

    private class Guess(val name: String, val rank: Int, val total: Int, val detail: String)

    private val ui = Handler(Looper.getMainLooper())
    private var secret: String? = null
    private val guesses = ArrayList<Guess>()
    private val tried = HashSet<String>()
    private var lastName: String? = null
    private var finished = true
    private var attempts = 0

    private lateinit var header: HeaderBar
    private lateinit var statusView: TextView
    private lateinit var input: EditText
    private lateinit var searchBtn: TextView
    private lateinit var listBox: LinearLayout
    private lateinit var endBtn: TextView

    private fun dp(v: Int) = Ui.dp(this, v)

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
        root.background = Ui.background(this)

        header = HeaderBar(this, "Contexto futbolero", true)
        header.setScoreText("INT.  0")
        root.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(10), dp(12), dp(12))

        statusView = Ui.messageBar(this)
        statusView.textSize = 14f
        statusView.maxLines = 4
        body.addView(statusView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val searchRow = LinearLayout(this)
        searchRow.orientation = LinearLayout.HORIZONTAL
        searchRow.gravity = Gravity.CENTER_VERTICAL
        input = EditText(this)
        input.hint = "NOMBRE DEL JUGADOR"
        input.setHintTextColor(Color.parseColor("#5B6066"))
        input.setTextColor(Ui.TXT_DARK)
        input.typeface = Ui.bold
        input.textSize = 18f
        input.inputType = InputType.TYPE_CLASS_TEXT
        input.imeOptions = EditorInfo.IME_ACTION_SEARCH
        input.setSingleLine()
        input.setPadding(dp(12), dp(10), dp(12), dp(10))
        input.background = Ui.grad(Color.parseColor("#D2D4D6"), Color.parseColor("#A0A3A6"), Ui.dpf(this, 3f), dp(1), Color.parseColor("#6A6D70"))
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { doSearch(); true } else false
        }
        searchRow.addView(input, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        searchBtn = Ui.actionButton(this, "BUSCAR")
        searchBtn.setOnClickListener { doSearch() }
        val slp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        slp.leftMargin = dp(8)
        searchRow.addView(searchBtn, slp)
        val srlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        srlp.topMargin = dp(10)
        body.addView(searchRow, srlp)

        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        val scroll = ScrollView(this)
        scroll.addView(listBox)
        val frame = FrameLayout(this)
        frame.background = Ui.panel(this)
        frame.setPadding(dp(6), dp(6), dp(6), dp(6))
        frame.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val flp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        flp.topMargin = dp(10)
        body.addView(frame, flp)

        endBtn = Ui.actionButton(this, "RENDIRME", Color.parseColor("#E26B5C"), Color.parseColor("#A12E24"))
        endBtn.setOnClickListener { onEndClick() }
        val elp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        elp.topMargin = dp(10)
        body.addView(endBtn, elp)

        root.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun setStatus(text: String, color: Int) {
        statusView.text = text
        statusView.setTextColor(color)
    }

    private fun startGame() {
        finished = true
        attempts = 0
        lastName = null
        guesses.clear()
        tried.clear()
        secret = null
        listBox.removeAllViews()
        header.setScoreText("INT.  0")
        input.setText("")
        input.isEnabled = false
        searchBtn.isEnabled = false
        endBtn.isEnabled = false
        endBtn.text = "RENDIRME"
        setStatus("ELIGIENDO JUGADOR SECRETO...", Color.WHITE)
        thread {
            try {
                val qid = Supabase.rpc("contexto_new") as String
                ui.post {
                    secret = qid
                    finished = false
                    input.isEnabled = true
                    searchBtn.isEnabled = true
                    endBtn.isEnabled = true
                    setStatus("Adiviná el jugador secreto. El número es el ranking: #1 es el más parecido (clubes, nacionalidad, posición, edad y altura).", Color.WHITE)
                }
            } catch (e: Exception) {
                ui.post {
                    setStatus("ERROR: ${e.message}", Ui.TXT_BAD)
                    endBtn.isEnabled = true
                    endBtn.text = "REINTENTAR"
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
                    setStatus("ERA: ${info.getString("name").uppercase()} (${info.optString("nationality")})", Color.parseColor("#8FC4FF"))
                    endBtn.text = "NUEVA PARTIDA"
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
                    header.setScoreText("INT.  $attempts")
                    val age = when {
                        r.isNull("secret_is_older") -> "?"
                        r.getBoolean("secret_is_older") -> "↑ el secreto es mayor"
                        else -> "↓ el secreto es menor"
                    }
                    fun mark(k: String) = if (r.optBoolean(k)) "✓" else "✗"
                    val detail = "Clubes en común: ${r.getInt("shared_clubs")} · Nac: ${mark("same_nationality")} · " +
                        "Pos: ${mark("same_position")} · Liga: ${mark("same_league")} · Edad: $age"
                    val name = r.getString("name")
                    lastName = name
                    guesses.add(Guess(name, r.getInt("rank"), r.getInt("total"), detail))
                    input.setText("")
                    if (r.optBoolean("won")) {
                        finished = true
                        input.isEnabled = false
                        searchBtn.isEnabled = false
                        setStatus("¡CORRECTO! ERA ${name.uppercase()}.  INTENTOS: $attempts", Ui.TXT_OK)
                        endBtn.text = "NUEVA PARTIDA"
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

    private fun guessRow(g: Guess): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(8), dp(8), dp(10), dp(8))
        row.background = if (g.name == lastName)
            Ui.grad(Ui.YELLOW_TOP, Ui.YELLOW_BOTTOM, Ui.dpf(this, 3f), dp(1), Color.parseColor("#8A7B14"))
        else
            Ui.grad(Color.parseColor("#D2D4D6"), Color.parseColor("#A0A3A6"), Ui.dpf(this, 3f), dp(1), Color.parseColor("#6A6D70"))

        row.addView(Ui.badge(this, "#${g.rank}", Ui.rankColor(g.rank), 58, 15f))

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(10), 0, 0, 0)
        val name = TextView(this)
        name.text = g.name
        name.typeface = Ui.bold
        name.textSize = 19f
        name.maxLines = 1
        name.setTextColor(Ui.TXT_DARK)
        col.addView(name)
        // barra en escala logarítmica: ranking 1 = llena, ranking = total = casi vacía
        val fill = (100 * (1 - ln(g.rank.toDouble()) / ln(max(g.total, 2).toDouble()))).toInt().coerceIn(3, 100)
        val barLp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8))
        barLp.topMargin = dp(2)
        barLp.bottomMargin = dp(3)
        col.addView(BarView(this, fill, Ui.rankColor(g.rank)), barLp)
        val detail = TextView(this)
        detail.text = g.detail
        detail.typeface = Ui.semi
        detail.textSize = 12f
        detail.setTextColor(Color.parseColor("#2E3338"))
        col.addView(detail)
        row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, dp(3), 0, dp(3))
        row.layoutParams = lp
        return row
    }

    private fun render() {
        listBox.removeAllViews()
        guesses.sortedBy { it.rank }.forEach { listBox.addView(guessRow(it)) }
    }
}
