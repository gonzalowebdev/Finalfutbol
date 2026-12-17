package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.ln
import kotlin.math.max

/** Estilo visual de PES 6: cielo azul, paneles azules, listas grises y etiquetas de posición. */
object Ui {
    val INK = Color.parseColor("#1E1E1E")
    val INK_SOFT = Color.parseColor("#3B3E42")
    val ROW_TOP = Color.parseColor("#C8CACC")
    val ROW_BOTTOM = Color.parseColor("#A9ABAD")
    val ROW_LINE = Color.parseColor("#85878A")
    val SEL_TOP = Color.parseColor("#6C9BE0")
    val SEL_BOTTOM = Color.parseColor("#2F5DAA")
    val PANEL_TOP = Color.parseColor("#12315C")
    val PANEL_BOTTOM = Color.parseColor("#081A33")
    val PANEL_EDGE = Color.parseColor("#2E5C94")
    val PANEL_EDGE_LIGHT = Color.parseColor("#6C9BD0")
    val GOLD = Color.parseColor("#D9A92B")
    val TXT_OK = Color.parseColor("#8DFF7A")
    val TXT_BAD = Color.parseColor("#FF8A7A")
    val CAPTION = Color.parseColor("#9FB2CB")
    val WHITE_SOFT = Color.parseColor("#E6ECF5")

    private var titleFont: Typeface? = null
    private var bodyFont: Typeface? = null
    private var boldFont: Typeface? = null

    fun init(ctx: Context) {
        if (titleFont == null) {
            val a = ctx.assets
            titleFont = Typeface.createFromAsset(a, "fonts/FiraSans-Bold.ttf")
            bodyFont = Typeface.createFromAsset(a, "fonts/FiraSansCondensed-Medium.ttf")
            boldFont = Typeface.createFromAsset(a, "fonts/FiraSansCondensed-Bold.ttf")
        }
    }

    val title: Typeface get() = titleFont ?: Typeface.DEFAULT_BOLD
    val body: Typeface get() = bodyFont ?: Typeface.DEFAULT
    val bold: Typeface get() = boldFont ?: Typeface.DEFAULT_BOLD

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()
    fun dpf(ctx: Context, v: Float): Float = v * ctx.resources.displayMetrics.density

    fun window(a: Activity) {
        a.window.statusBarColor = Color.parseColor("#0A101A")
        a.window.navigationBarColor = Color.parseColor("#0A101A")
    }

    fun grad(top: Int, bottom: Int, radius: Float = 0f, strokePx: Int = 0, strokeColor: Int = 0): GradientDrawable {
        val g = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
        g.setCornerRadius(radius)
        if (strokePx > 0) g.setStroke(strokePx, strokeColor)
        return g
    }

    /** Pantalla con el cielo de fondo. */
    fun screen(ctx: Context, content: View): FrameLayout {
        val f = FrameLayout(ctx)
        val bg = ImageView(ctx)
        bg.setImageResource(R.drawable.bg_pes)
        bg.scaleType = ImageView.ScaleType.CENTER_CROP
        f.addView(bg, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        f.addView(content, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        return f
    }

    /** Panel azul oscuro con doble borde. */
    fun panel(ctx: Context): Drawable {
        val outer = grad(PANEL_TOP, PANEL_BOTTOM, dpf(ctx, 4f), dp(ctx, 3), PANEL_EDGE)
        val inner = GradientDrawable()
        inner.setColor(Color.TRANSPARENT)
        inner.setStroke(dp(ctx, 1), PANEL_EDGE_LIGHT)
        inner.setCornerRadius(dpf(ctx, 2f))
        val l = LayerDrawable(arrayOf<Drawable>(outer, inner))
        l.setLayerInset(1, dp(ctx, 3), dp(ctx, 3), dp(ctx, 3), dp(ctx, 3))
        return l
    }

    /** Panel negro de datos (como el de altura/edad/pie). */
    fun infoBg(ctx: Context): Drawable =
        grad(Color.parseColor("#0E1218"), Color.parseColor("#04060A"), dpf(ctx, 3f), dp(ctx, 2), PANEL_EDGE)

    private fun flat(ctx: Context, top: Int, bottom: Int, line: Int): GradientDrawable =
        grad(top, bottom, 0f, dp(ctx, 1), line)

    /** Fila gris de lista; al tocar se pone azul. */
    fun rowStates(ctx: Context): StateListDrawable {
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_pressed), flat(ctx, SEL_TOP, SEL_BOTTOM, Color.parseColor("#1E4382")))
        s.addState(intArrayOf(-android.R.attr.state_enabled), flat(ctx, Color.parseColor("#A4A6A8"), Color.parseColor("#8E9092"), ROW_LINE))
        s.addState(intArrayOf(), flat(ctx, ROW_TOP, ROW_BOTTOM, ROW_LINE))
        return s
    }

    fun rowFlat(ctx: Context, top: Int, bottom: Int, line: Int): Drawable = flat(ctx, top, bottom, line)
    fun rowNormal(ctx: Context): Drawable = flat(ctx, ROW_TOP, ROW_BOTTOM, ROW_LINE)
    fun rowSelected(ctx: Context): Drawable = flat(ctx, SEL_TOP, SEL_BOTTOM, Color.parseColor("#1E4382"))

    fun textOnRow(): ColorStateList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()), intArrayOf(Color.WHITE, INK))

    fun softOnRow(): ColorStateList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()), intArrayOf(Color.parseColor("#E3EDFA"), INK_SOFT))

    fun posColor(code: String?): Int = when (code) {
        "GK" -> Color.parseColor("#E6A23C")
        "CB", "SB", "SW" -> Color.parseColor("#3FB6A8")
        "DMF", "CMF", "AMF", "WF", "SMF" -> Color.parseColor("#5CC04A")
        "SS", "CF" -> Color.parseColor("#D9473B")
        else -> CAPTION
    }

    /** Etiqueta de posición: fondo oscuro, texto blanco y subrayado de color. */
    fun tag(ctx: Context, label: String, accent: Int, minWidthDp: Int = 46, sizeSp: Float = 14f): TextView {
        val tv = TextView(ctx)
        tv.text = label
        tv.typeface = bold
        tv.textSize = sizeSp
        tv.setTextColor(Color.WHITE)
        tv.gravity = Gravity.CENTER
        val base = grad(Color.parseColor("#2B3542"), Color.parseColor("#0C1118"), dpf(ctx, 3f))
        val under = GradientDrawable()
        under.setColor(accent)
        under.setCornerRadius(dpf(ctx, 3f))
        val layers = LayerDrawable(arrayOf<Drawable>(under, base))
        layers.setLayerInset(1, 0, 0, 0, dp(ctx, 3))
        tv.background = layers
        tv.setPadding(dp(ctx, 6), dp(ctx, 1), dp(ctx, 6), dp(ctx, 5))
        tv.minWidth = dp(ctx, minWidthDp)
        return tv
    }

    /** Barra oscura de mensajes (como la barra de ayuda de los menús). */
    fun messageBar(ctx: Context): TextView {
        val tv = TextView(ctx)
        tv.typeface = title
        tv.textSize = 15f
        tv.gravity = Gravity.CENTER
        tv.setTextColor(Color.WHITE)
        tv.background = grad(Color.parseColor("#2D3036"), Color.parseColor("#0B0D10"), dpf(ctx, 3f), dp(ctx, 1), Color.parseColor("#4B525C"))
        tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8))
        return tv
    }

    /** Botón: gris con texto oscuro; al tocar se pone azul. `danger` lo pinta de rojo. */
    fun button(ctx: Context, text: String, danger: Boolean = false): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.typeface = title
        tv.textSize = 16f
        tv.gravity = Gravity.CENTER
        tv.isClickable = true
        tv.setPadding(dp(ctx, 16), dp(ctx, 11), dp(ctx, 16), dp(ctx, 11))
        if (danger) {
            val s = StateListDrawable()
            s.addState(intArrayOf(android.R.attr.state_pressed), flat(ctx, Color.parseColor("#F08A7C"), Color.parseColor("#C0443A"), Color.parseColor("#6E1D16")))
            s.addState(intArrayOf(-android.R.attr.state_enabled), flat(ctx, Color.parseColor("#7A6A68"), Color.parseColor("#5E504E"), Color.parseColor("#3E3432")))
            s.addState(intArrayOf(), flat(ctx, Color.parseColor("#E26B5C"), Color.parseColor("#A12E24"), Color.parseColor("#6E1D16")))
            tv.background = s
            tv.setTextColor(Color.WHITE)
        } else {
            tv.background = rowStates(ctx)
            tv.setTextColor(textOnRow())
        }
        return tv
    }

    fun inputBg(ctx: Context): Drawable =
        flat(ctx, Color.parseColor("#D6D8DA"), Color.parseColor("#B6B8BA"), ROW_LINE)

    /** Color de "calor": cuanto más cerca del jugador secreto, más caliente. */
    fun heat(rank: Int): Int = when {
        rank <= 30 -> Color.parseColor("#E8503F")
        rank <= 300 -> Color.parseColor("#F0A020")
        rank <= 1500 -> Color.parseColor("#E6E04A")
        else -> Color.parseColor("#7FA9D9")
    }

    /** Casillero de club con número de orden (grilla gris como la de PES). */
    fun tile(ctx: Context, n: Int, bmp: Bitmap?, name: String): View {
        val f = FrameLayout(ctx)
        f.background = grad(Color.parseColor("#D2D4D6"), Color.parseColor("#AEB0B2"), 0f, dp(ctx, 1), Color.parseColor("#7E8084"))
        if (bmp != null) {
            val iv = ImageView(ctx)
            iv.scaleType = ImageView.ScaleType.FIT_CENTER
            iv.setPadding(dp(ctx, 12), dp(ctx, 12), dp(ctx, 12), dp(ctx, 12))
            iv.setImageBitmap(bmp)
            f.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        } else {
            val tv = TextView(ctx)
            tv.text = name
            tv.typeface = bold
            tv.textSize = 14f
            tv.gravity = Gravity.CENTER
            tv.setTextColor(INK)
            tv.setPadding(dp(ctx, 6), dp(ctx, 16), dp(ctx, 6), dp(ctx, 6))
            f.addView(tv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        val b = tag(ctx, n.toString(), Color.parseColor("#3B7BC4"), 0, 11f)
        val blp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START)
        blp.setMargins(dp(ctx, 3), dp(ctx, 3), 0, 0)
        f.addView(b, blp)
        return f
    }
}

/** Texto con contorno oscuro (los títulos de PES: blanco con borde). */
class OutlineText(ctx: Context, private var text: String, private var sizeSp: Float, private val fill: Int, private val edge: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Ui.dpf(ctx, 2.6f)
    private val scale = ctx.resources.displayMetrics.scaledDensity

    init {
        p.typeface = Ui.title
        p.strokeJoin = Paint.Join.ROUND
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val avail = MeasureSpec.getSize(widthSpec).toFloat()
        var size = sizeSp
        p.textSize = size * scale
        while (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED && p.measureText(text) + stroke * 2 > avail && size > 12f) {
            size -= 1f
            p.textSize = size * scale
        }
        val fm = p.fontMetrics
        setMeasuredDimension(
            resolveSize((p.measureText(text) + stroke * 2).toInt(), widthSpec),
            resolveSize((fm.descent - fm.ascent + stroke * 2).toInt(), heightSpec)
        )
    }

    override fun onDraw(c: Canvas) {
        val fm = p.fontMetrics
        val x = stroke
        val y = stroke - fm.ascent
        p.style = Paint.Style.STROKE
        p.strokeWidth = stroke * 2
        p.color = edge
        c.drawText(text, x, y, p)
        p.style = Paint.Style.FILL
        p.color = fill
        c.drawText(text, x, y, p)
    }
}

/** Encabezado: escudo F + título con contorno + raya blanca + marcador opcional. */
class HeaderBar(ctx: Context, titleText: String, subtitleText: String?, scoreLabel: String?) : LinearLayout(ctx) {
    private val valueView = TextView(ctx)

    private fun dp(v: Int) = Ui.dp(context, v)

    init {
        orientation = VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(8))

        val row = LinearLayout(ctx)
        row.orientation = HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        val crest = FrameLayout(ctx)
        val ring = GradientDrawable()
        ring.setShape(GradientDrawable.OVAL)
        ring.setColor(Color.parseColor("#0B1B33"))
        ring.setStroke(dp(2), Color.parseColor("#C9D3E3"))
        crest.background = ring
        val logo = ImageView(ctx)
        logo.setImageResource(R.drawable.ic_f_mark)
        logo.setPadding(dp(5), dp(5), dp(5), dp(5))
        crest.addView(logo, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        row.addView(crest, LayoutParams(dp(46), dp(46)))

        val title = OutlineText(ctx, titleText.uppercase(), 28f, Color.WHITE, Color.parseColor("#0A1226"))
        val tlp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        tlp.leftMargin = dp(10)
        row.addView(title, tlp)

        if (scoreLabel != null) {
            val info = LinearLayout(ctx)
            info.orientation = VERTICAL
            info.gravity = Gravity.CENTER
            info.background = Ui.infoBg(ctx)
            info.setPadding(dp(10), dp(3), dp(10), dp(4))
            valueView.typeface = Ui.title
            valueView.textSize = 21f
            valueView.setTextColor(Color.WHITE)
            valueView.gravity = Gravity.CENTER
            valueView.text = "0"
            info.addView(valueView)
            val cap = TextView(ctx)
            cap.text = scoreLabel
            cap.typeface = Ui.body
            cap.textSize = 11f
            cap.setTextColor(Ui.CAPTION)
            cap.gravity = Gravity.CENTER
            info.addView(cap)
            val ilp = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            ilp.leftMargin = dp(8)
            row.addView(info, ilp)
        }
        addView(row)

        val line = View(ctx)
        line.setBackgroundColor(Color.WHITE)
        val llp = LayoutParams(LayoutParams.MATCH_PARENT, dp(3))
        llp.topMargin = dp(6)
        addView(line, llp)

        if (subtitleText != null) {
            val st = TextView(ctx)
            st.text = subtitleText
            st.typeface = Ui.body
            st.textSize = 14f
            st.setTextColor(Color.parseColor("#C9D3E3"))
            st.setPadding(dp(2), dp(4), 0, 0)
            addView(st)
        }
    }

    fun setScore(v: String) { valueView.text = v }
}

/** Fila de respuesta: nombre a la izquierda, número y etiqueta de posición a la derecha. */
class OptionRow(ctx: Context, number: Int) : LinearLayout(ctx) {
    enum class State { NORMAL, CORRECT, WRONG, OFF }

    private val nameView = TextView(ctx)
    private val numView = TextView(ctx)
    private val tagBox = FrameLayout(ctx)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = Ui.dp(ctx, 54)
        setPadding(Ui.dp(ctx, 14), Ui.dp(ctx, 6), Ui.dp(ctx, 10), Ui.dp(ctx, 6))
        isClickable = true

        nameView.typeface = Ui.body
        nameView.textSize = 21f
        nameView.maxLines = 1
        nameView.isDuplicateParentStateEnabled = true
        addView(nameView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        numView.text = number.toString()
        numView.typeface = Ui.body
        numView.textSize = 20f
        numView.gravity = Gravity.END
        numView.isDuplicateParentStateEnabled = true
        val nlp = LayoutParams(Ui.dp(ctx, 28), LayoutParams.WRAP_CONTENT)
        nlp.leftMargin = Ui.dp(ctx, 6)
        addView(numView, nlp)

        val tlp = LayoutParams(Ui.dp(ctx, 54), LayoutParams.WRAP_CONTENT)
        tlp.leftMargin = Ui.dp(ctx, 8)
        addView(tagBox, tlp)
        show(State.NORMAL)
    }

    var text: String
        get() = nameView.text.toString()
        set(v) { nameView.text = v }

    fun setPos(code: String?) {
        tagBox.removeAllViews()
        if (code != null) {
            tagBox.addView(Ui.tag(context, code, Ui.posColor(code), 50, 13f),
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        }
    }

    fun show(s: State) {
        isEnabled = (s == State.NORMAL)
        when (s) {
            State.NORMAL -> {
                background = Ui.rowStates(context)
                nameView.setTextColor(Ui.textOnRow())
                numView.setTextColor(Ui.softOnRow())
            }
            State.OFF -> {
                background = Ui.rowStates(context)
                nameView.setTextColor(Color.parseColor("#55595E"))
                numView.setTextColor(Color.parseColor("#55595E"))
            }
            State.CORRECT -> {
                background = Ui.rowFlat(context, Color.parseColor("#86D874"), Color.parseColor("#3E9A36"), Color.parseColor("#256B20"))
                nameView.setTextColor(Color.WHITE)
                numView.setTextColor(Color.WHITE)
            }
            State.WRONG -> {
                background = Ui.rowFlat(context, Color.parseColor("#EA7464"), Color.parseColor("#A8342A"), Color.parseColor("#6E1D16"))
                nameView.setTextColor(Color.WHITE)
                numView.setTextColor(Color.WHITE)
            }
        }
    }
}

/** Cancha en miniatura con la formación 4-2-2-2 (como el mapa de PES). */
class PitchView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val b = Ui.dpf(context, 3f)
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#4F7FAE")
        c.drawRect(0f, 0f, w, h, p)
        val l = b
        val t = b
        val r = w - b
        val bt = h - b
        val stripes = 10
        for (i in 0 until stripes) {
            p.color = if (i % 2 == 0) Color.parseColor("#4E8B3B") else Color.parseColor("#427C31")
            c.drawRect(l + (r - l) * i / stripes, t, l + (r - l) * (i + 1) / stripes, bt, p)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = Ui.dpf(context, 1.3f)
        p.color = Color.parseColor("#E9F1E4")
        c.drawRect(l + 2, t + 2, r - 2, bt - 2, p)
        val mx = (l + r) / 2
        c.drawLine(mx, t + 2, mx, bt - 2, p)
        val cy = (t + bt) / 2
        c.drawCircle(mx, cy, (bt - t) * 0.17f, p)
        val bw = (r - l) * 0.16f
        val bh = (bt - t) * 0.5f
        c.drawRect(l + 2, cy - bh / 2, l + 2 + bw, cy + bh / 2, p)
        c.drawRect(r - 2 - bw, cy - bh / 2, r - 2, cy + bh / 2, p)
        val sw = (r - l) * 0.06f
        val sh = (bt - t) * 0.24f
        c.drawRect(l + 2, cy - sh / 2, l + 2 + sw, cy + sh / 2, p)
        c.drawRect(r - 2 - sw, cy - sh / 2, r - 2, cy + sh / 2, p)

        fun dot(fx: Float, fy: Float, color: Int) {
            val x = l + (r - l) * fx
            val y = t + (bt - t) * fy
            p.style = Paint.Style.FILL
            p.color = color
            c.drawCircle(x, y, Ui.dpf(context, 4.2f), p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = Ui.dpf(context, 1f)
            p.color = Color.parseColor("#13210F")
            c.drawCircle(x, y, Ui.dpf(context, 4.2f), p)
        }
        val yellow = Color.parseColor("#E6B93C")
        val blue = Color.parseColor("#4DA3F0")
        val green = Color.parseColor("#62C94E")
        val red = Color.parseColor("#E5483C")
        dot(0.04f, 0.5f, yellow)
        listOf(0.14f, 0.38f, 0.62f, 0.86f).forEach { dot(0.16f, it, blue) }
        listOf(0.36f, 0.64f).forEach { dot(0.40f, it, green) }
        listOf(0.26f, 0.74f).forEach { dot(0.60f, it, green) }
        listOf(0.38f, 0.62f).forEach { dot(0.80f, it, red) }
    }
}

/** Selector con flechas doradas: ◀ VALOR ▶ */
class Chooser(ctx: Context, caption: String, private val options: List<String>, index: Int, private val onChange: (Int) -> Unit) : LinearLayout(ctx) {
    private var idx = index
    private val valueView = TextView(ctx)

    private fun dp(v: Int) = Ui.dp(context, v)

    init {
        orientation = VERTICAL
        setPadding(dp(4), dp(3), dp(4), dp(3))
        val cap = TextView(ctx)
        cap.text = caption
        cap.typeface = Ui.body
        cap.textSize = 12f
        cap.setTextColor(Ui.CAPTION)
        addView(cap)

        val row = LinearLayout(ctx)
        row.orientation = HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.addView(arrow(false), LayoutParams(dp(34), dp(30)))
        valueView.typeface = Ui.title
        valueView.textSize = 17f
        valueView.setTextColor(Color.WHITE)
        valueView.gravity = Gravity.CENTER
        valueView.maxLines = 1
        row.addView(valueView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        row.addView(arrow(true), LayoutParams(dp(34), dp(30)))
        addView(row)
        refresh()
    }

    private fun arrow(forward: Boolean): View {
        val f = FrameLayout(context)
        f.isClickable = true
        val iv = ImageView(context)
        iv.setImageResource(R.drawable.ic_tri)
        if (!forward) iv.scaleX = -1f
        iv.setPadding(dp(8), dp(6), dp(8), dp(6))
        f.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        f.setOnClickListener {
            idx = (idx + (if (forward) 1 else options.size - 1)) % options.size
            refresh()
            onChange(idx)
        }
        return f
    }

    private fun refresh() { valueView.text = options[idx] }
}

/** Fila de modo del menú: título, descripción, número y etiqueta de color. */
class ModeRow(ctx: Context, number: Int, titleText: String, desc: String, tagLabel: String, tagColor: Int) : LinearLayout(ctx) {
    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(Ui.dp(ctx, 16), Ui.dp(ctx, 9), Ui.dp(ctx, 12), Ui.dp(ctx, 9))
        isClickable = true
        background = Ui.rowStates(ctx)

        val col = LinearLayout(ctx)
        col.orientation = VERTICAL
        val t = TextView(ctx)
        t.text = titleText
        t.typeface = Ui.body
        t.textSize = 26f
        t.setTextColor(Ui.textOnRow())
        t.isDuplicateParentStateEnabled = true
        col.addView(t)
        val d = TextView(ctx)
        d.text = desc
        d.typeface = Ui.body
        d.textSize = 15f
        d.setTextColor(Ui.softOnRow())
        d.isDuplicateParentStateEnabled = true
        col.addView(d)
        addView(col, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val n = TextView(ctx)
        n.text = number.toString()
        n.typeface = Ui.body
        n.textSize = 28f
        n.gravity = Gravity.END
        n.setTextColor(Ui.softOnRow())
        n.isDuplicateParentStateEnabled = true
        val nlp = LayoutParams(Ui.dp(ctx, 30), LayoutParams.WRAP_CONTENT)
        nlp.leftMargin = Ui.dp(ctx, 6)
        addView(n, nlp)

        val tlp = LayoutParams(Ui.dp(ctx, 76), LayoutParams.WRAP_CONTENT)
        tlp.leftMargin = Ui.dp(ctx, 8)
        addView(Ui.tag(ctx, tagLabel, tagColor, 70, 15f), tlp)
    }
}

/** Caja oscura con el ranking y una barra de color (como las barras de atributos). */
class RankBox(ctx: Context, rank: Int, total: Int) : LinearLayout(ctx) {
    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        background = Ui.infoBg(ctx)
        setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 4), Ui.dp(ctx, 8), Ui.dp(ctx, 6))
        val color = Ui.heat(rank)
        val num = TextView(ctx)
        num.text = "#$rank"
        num.typeface = Ui.title
        num.textSize = 17f
        num.setTextColor(color)
        num.gravity = Gravity.CENTER
        addView(num)
        val fill = (100 * (1 - ln(rank.toDouble()) / ln(max(total, 2).toDouble()))).toInt().coerceIn(4, 100)
        val bar = BarView(ctx, fill, color)
        val blp = LayoutParams(Ui.dp(ctx, 70), Ui.dp(ctx, 7))
        blp.topMargin = Ui.dp(ctx, 3)
        addView(bar, blp)
    }
}

/** Barra de atributo: pista negra y relleno de color con brillo. */
class BarView(ctx: Context, private val pct: Int, private val color: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#2A3038")
        c.drawRect(0f, 0f, w, h, p)
        val fillRight = (w - 2f) * pct / 100f + 1f
        p.color = color
        c.drawRect(1f, 1f, fillRight, h - 1f, p)
        p.color = Color.argb(80, 255, 255, 255)
        c.drawRect(1f, 1f, fillRight, h / 2f, p)
    }
}
