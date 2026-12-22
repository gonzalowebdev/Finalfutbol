package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import kotlin.concurrent.thread

class ContextoActivity : Activity() {

    private class Guess(
        val name: String, val rank: Int, val total: Int,
        val nat: Boolean, val pos: Boolean, val league: Boolean, val older: Boolean?, val clubs: Int
    )
    private class Sug(val qid: String, val name: String, val sub: String)

    private val ui = Handler(Looper.getMainLooper())
    private var secret: String? = null
    private val guesses = ArrayList<Guess>()
    private val tried = HashSet<String>()
    private var lastName: String? = null
    private var finished = true
    private var attempts = 0

    private var seq = 0
    private var pending: Runnable? = null
    private var suggestions: List<Sug> = emptyList()

    private lateinit var header: HeaderBar
    private lateinit var statusView: TextView
    private lateinit var input: EditText
    private lateinit var listBox: LinearLayout
    private lateinit var listFrame: FrameLayout
    private lateinit var sugBox: LinearLayout
    private lateinit var sugFrame: FrameLayout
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

        header = HeaderBar(this, "Contexto futbolero", Settings.summary(this), "INTENTOS")
        header.setScore("0")
        root.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(4), dp(12), dp(12))

        statusView = Ui.messageBar(this)
        statusView.textSize = 14f
        statusView.maxLines = 4
        body.addView(statusView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        input = EditText(this)
        input.hint = "ESCRIBÍ UN JUGADOR..."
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
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { onTextEdited(s?.toString() ?: "") }
        })
        input.setOnEditorActionListener { _, _, _ ->
            suggestions.firstOrNull()?.let { pick(it) }
            true
        }
        val ilp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        ilp.topMargin = dp(8)
        body.addView(input, ilp)

        // Zona central: lista de intentos o sugerencias (una a la vez)
        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        val scroll = ScrollView(this)
        scroll.addView(listBox)
        listFrame = FrameLayout(this)
        listFrame.setPadding(0, 0, 0, 0)
        listFrame.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val flp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        flp.topMargin = dp(8)
        body.addView(listFrame, flp)

        sugBox = LinearLayout(this)
        sugBox.orientation = LinearLayout.VERTICAL
        val sugScroll = ScrollView(this)
        sugScroll.addView(sugBox)
        sugFrame = FrameLayout(this)
        sugFrame.setPadding(0, 0, 0, 0)
        sugFrame.addView(sugScroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        sugFrame.visibility = View.GONE
        val sflp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        sflp.topMargin = dp(8)
        body.addView(sugFrame, sflp)

        endBtn = Ui.button(this, "RENDIRME", true)
        endBtn.setOnClickListener { onEndClick() }
        val elp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        elp.topMargin = dp(8)
        body.addView(endBtn, elp)

        root.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(Ui.screen(this, root))
    }

    private fun setStatus(text: String, color: Int) {
        statusView.text = text
        statusView.setTextColor(color)
        statusView.visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
    }

    // ---------- Autocompletado ----------

    private fun onTextEdited(text: String) {
        pending?.let { ui.removeCallbacks(it) }
        seq++
        val mySeq = seq
        val q = text.trim()
        if (q.length < 2 || finished) {
            showSuggestions(emptyList(), false)
            return
        }
        val r = Runnable { fetchSuggestions(q, mySeq) }
        pending = r
        ui.postDelayed(r, 200)
    }

    private fun fetchSuggestions(q: String, mySeq: Int) {
        thread {
            try {
                val arr = Supabase.rpc("contexto_search", JSONObject().put("q", q)) as JSONArray
                val list = (0 until arr.length()).map { arr.getJSONObject(it) }.map {
                    val parts = ArrayList<String>()
                    if (!it.isNull("nationality")) parts.add(it.getString("nationality"))
                    if (!it.isNull("birth_year")) parts.add(it.getInt("birth_year").toString())
                    if (!it.isNull("club")) parts.add(it.getString("club"))
                    if (it.optBoolean("legend")) parts.add("★ LEYENDA")
                    Sug(it.getString("qid"), it.getString("name"), parts.joinToString(" · "))
                }
                ui.post { if (mySeq == seq) showSuggestions(list, true) }
            } catch (e: Exception) {
                ui.post { if (mySeq == seq) showSuggestions(emptyList(), false) }
            }
        }
    }

    private fun showSuggestions(list: List<Sug>, searched: Boolean) {
        suggestions = list
        sugBox.removeAllViews()
        if (list.isEmpty() && !searched) {
            sugFrame.visibility = View.GONE
            listFrame.visibility = View.VISIBLE
            return
        }
        if (list.isEmpty()) {
            val none = TextView(this)
            none.text = "SIN RESULTADOS"
            none.typeface = Ui.title
            none.includeFontPadding = false
            none.textSize = 15f
            none.setTextColor(Ui.ON_BG)
            none.gravity = Gravity.CENTER
            none.setPadding(dp(8), dp(18), dp(8), dp(18))
            sugBox.addView(none)
        }
        list.forEach { sugBox.addView(sugRow(it)) }
        listFrame.visibility = View.GONE
        sugFrame.visibility = View.VISIBLE
    }

    private fun sugRow(s: Sug): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(dp(18), dp(8), dp(22), dp(12))
        row.isClickable = true
        row.background = Ui.rowStates(this)
        val name = TextView(this)
        name.text = s.name
        name.typeface = Ui.body
        name.includeFontPadding = false
        name.textSize = 21f
        name.maxLines = 1
        name.setTextColor(Ui.textOnRow())
        name.isDuplicateParentStateEnabled = true
        row.addView(name)
        if (s.sub.isNotEmpty()) {
            val d = TextView(this)
            d.text = s.sub
            d.typeface = Ui.body
            d.includeFontPadding = false
            d.textSize = 13f
            d.maxLines = 1
            d.setTextColor(Ui.softOnRow())
            d.isDuplicateParentStateEnabled = true
            row.addView(d)
        }
        row.setOnClickListener { pick(s) }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, dp(2), 0, dp(2))
        row.layoutParams = lp
        return row
    }

    private fun pick(s: Sug) {
        input.setText("")
        showSuggestions(emptyList(), false)
        guess(s.qid)
    }

    // ---------- Partida ----------

    private fun startGame() {
        finished = true
        attempts = 0
        lastName = null
        guesses.clear()
        tried.clear()
        secret = null
        listBox.removeAllViews()
        header.setScore("0")
        input.setText("")
        input.isEnabled = false
        endBtn.isEnabled = false
        endBtn.text = "RENDIRME"
        setStatus("ELIGIENDO JUGADOR SECRETO...", Ui.TEXT)
        thread {
            try {
                val qid = Supabase.rpc("contexto_new", Settings.body(this).put("p_exclude", Recent.json(this, "contexto"))) as String
                Recent.add(this, "contexto", qid)
                ui.post {
                    secret = qid
                    finished = false
                    input.isEnabled = true
                    endBtn.isEnabled = true
                    setStatus("", Ui.TEXT)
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
                    input.setText("")
                    input.isEnabled = false
                    setStatus("ERA: ${info.getString("name").uppercase()} (${info.optString("nationality")})", Ui.ACCENT)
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

    private fun guess(qid: String) {
        val s = secret ?: return
        if (finished) return
        if (!tried.add(qid)) {
            Toast.makeText(this, "Ya probaste a ese jugador", Toast.LENGTH_SHORT).show()
            return
        }
        thread {
            try {
                val r = Supabase.rpc("contexto_guess",
                    JSONObject().put("p_secret", s).put("p_guess", qid)) as JSONObject
                ui.post {
                    attempts++
                    header.setScore(attempts.toString())
                    val older: Boolean? = if (r.isNull("secret_is_older")) null else r.getBoolean("secret_is_older")
                    val name = r.getString("name")
                    lastName = name
                    guesses.add(Guess(name, r.getInt("rank"), r.getInt("total"),
                        r.optBoolean("same_nationality"), r.optBoolean("same_position"), r.optBoolean("same_league"),
                        older, r.getInt("shared_clubs")))
                    if (r.optBoolean("won")) {
                        finished = true
                        Scores.submit(this, Scores.CONTEXTO, System.currentTimeMillis(), attempts, Settings.level(this))
                        input.setText("")
                        input.isEnabled = false
                        val gain = Progress.onContextoWin(this, attempts)
                        Sfx.win(this)
                        setStatus(Game.winMessage("¡CORRECTO! ERA ${name.uppercase()}.  INTENTOS: $attempts", gain), Ui.TXT_OK)
                        endBtn.text = "NUEVA PARTIDA"
                    }
                    render()
                }
            } catch (e: Exception) {
                ui.post {
                    tried.remove(qid)
                    Toast.makeText(this, e.message ?: "Error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun guessRow(g: Guess): View {
        val selected = g.name == lastName
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(18), dp(9), dp(22), dp(13))
        row.background = if (selected) Ui.rowSelected(this) else Ui.rowNormal(this)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        val name = TextView(this)
        name.text = g.name
        name.typeface = Ui.body
        name.includeFontPadding = false
        name.textSize = 21f
        name.maxLines = 1
        name.setTextColor(if (selected) Ui.INK_DARK else Ui.INK)
        col.addView(name)
        val strip = iconStrip(g, selected)
        val slp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        slp.topMargin = dp(4)
        col.addView(strip, slp)
        row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val box = RankBox(this, g.rank, g.total)
        val blp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        blp.leftMargin = dp(8)
        row.addView(box, blp)

        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, dp(2), 0, dp(2))
        row.layoutParams = lp
        return row
    }

    /** Íconos apagados por defecto; se encienden cuando el jugador coincide con el secreto. */
    private fun iconStrip(g: Guess, selected: Boolean): View {
        val on = if (selected) Ui.SEL_TEXT else Ui.TXT_OK
        val arrow = if (selected) Ui.SEL_TEXT else Ui.ACCENT
        val off = if (selected) Color.argb(90, Color.red(Ui.SEL_TEXT), Color.green(Ui.SEL_TEXT), Color.blue(Ui.SEL_TEXT)) else Ui.blend(Ui.BADGE, Ui.INK, 0.22f)
        val strip = LinearLayout(this)
        strip.orientation = LinearLayout.HORIZONTAL
        strip.gravity = Gravity.CENTER_VERTICAL
        fun add(res: Int, lit: Boolean, litColor: Int) {
            val iv = ImageView(this)
            iv.setImageResource(res)
            iv.setColorFilter(if (lit) litColor else off)
            val lp = LinearLayout.LayoutParams(dp(24), dp(24))
            lp.rightMargin = dp(14)
            strip.addView(iv, lp)
        }
        add(R.drawable.ic_ctx_flag, g.nat, on)
        add(R.drawable.ic_ctx_pos, g.pos, on)
        add(R.drawable.ic_mode_trophy, g.league, on)
        add(if (g.older == false) R.drawable.ic_ctx_down else R.drawable.ic_ctx_up, g.older != null, arrow)
        add(R.drawable.ic_mode_clubs, g.clubs > 0, on)
        if (g.clubs > 1) {
            val n = TextView(this)
            n.text = g.clubs.toString()
            n.typeface = Ui.title
            n.includeFontPadding = false
            n.textSize = 17f
            n.setTextColor(on)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.leftMargin = dp(-8)
            strip.addView(n, lp)
        }
        return strip
    }

    private fun render() {
        listBox.removeAllViews()
        guesses.sortedBy { it.rank }.forEach { listBox.addView(guessRow(it)) }
    }
}
