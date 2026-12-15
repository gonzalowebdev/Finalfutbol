package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Estilo visual inspirado en los menús de PES 6 / PES 2011. */
object Ui {
    val TXT_DARK = Color.parseColor("#14181D")
    val TXT_OK = Color.parseColor("#8DFF7A")
    val TXT_BAD = Color.parseColor("#FF8A7A")
    val ACCENT_GREEN = Color.parseColor("#38C46A")
    val ACCENT_BLUE = Color.parseColor("#2D8FE0")
    val ACCENT_ORANGE = Color.parseColor("#F0A020")
    val ACCENT_RED = Color.parseColor("#E0503F")

    private var titleFont: Typeface? = null
    private var boldFont: Typeface? = null
    private var semiFont: Typeface? = null

    fun init(ctx: Context) {
        if (titleFont == null) {
            val a = ctx.assets
            titleFont = Typeface.createFromAsset(a, "fonts/RacingSansOne-Regular.ttf")
            boldFont = Typeface.createFromAsset(a, "fonts/Rajdhani-Bold.ttf")
            semiFont = Typeface.createFromAsset(a, "fonts/Rajdhani-SemiBold.ttf")
        }
    }

    val title: Typeface get() = titleFont ?: Typeface.DEFAULT_BOLD
    val bold: Typeface get() = boldFont ?: Typeface.DEFAULT_BOLD
    val semi: Typeface get() = semiFont ?: Typeface.DEFAULT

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

    /** Fondo: azul grisáceo oscuro con un resplandor de estadio arriba. */
    fun background(ctx: Context): Drawable {
        val base = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#33445C"), Color.parseColor("#182436"), Color.parseColor("#0A101A"))
        )
        val glow = GradientDrawable()
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT)
        glow.setGradientRadius(dpf(ctx, 380f))
        glow.setGradientCenter(0.5f, 0.1f)
        glow.setColors(intArrayOf(Color.parseColor("#4A6FA8D0"), Color.TRANSPARENT))
        return LayerDrawable(arrayOf(base, glow))
    }

    /** Panel azul oscuro con borde celeste (como las ventanas de PES). */
    fun panel(ctx: Context): GradientDrawable =
        grad(Color.parseColor("#17396A"), Color.parseColor("#0A1A33"), dpf(ctx, 6f), dp(ctx, 2), Color.parseColor("#4F86C6"))

    /** Fila gris que al tocarla se resalta (azul o amarillo). */
    fun rowStates(ctx: Context, pressedTop: Int, pressedBottom: Int): StateListDrawable {
        val r = dpf(ctx, 3f)
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_pressed), grad(pressedTop, pressedBottom, r, dp(ctx, 1), Color.parseColor("#2B4F8C")))
        s.addState(intArrayOf(-android.R.attr.state_enabled), grad(Color.parseColor("#8E9194"), Color.parseColor("#6D7073"), r, dp(ctx, 1), Color.parseColor("#55585B")))
        s.addState(intArrayOf(), grad(Color.parseColor("#D2D4D6"), Color.parseColor("#A0A3A6"), r, dp(ctx, 1), Color.parseColor("#6A6D70")))
        return s
    }

    val BLUE_TOP = Color.parseColor("#6AA3EE")
    val BLUE_BOTTOM = Color.parseColor("#2C62B8")
    val YELLOW_TOP = Color.parseColor("#F7EA62")
    val YELLOW_BOTTOM = Color.parseColor("#CDB92E")

    fun rowBg(ctx: Context, top: Int, bottom: Int): GradientDrawable =
        grad(top, bottom, dpf(ctx, 3f), dp(ctx, 1), Color.parseColor("#2B4F8C"))

    /** Insignia tipo etiqueta de posición (GK, CB, CF...) con subrayado de color. */
    fun badge(ctx: Context, text: String, accent: Int, minWidthDp: Int = 0, sizeSp: Float = 14f): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.typeface = bold
        tv.textSize = sizeSp
        tv.setTextColor(Color.WHITE)
        tv.gravity = Gravity.CENTER
        val base = grad(Color.parseColor("#2A2F36"), Color.parseColor("#0D1014"), dpf(ctx, 3f))
        val under = GradientDrawable()
        under.setColor(accent)
        under.setCornerRadius(dpf(ctx, 3f))
        val layers = LayerDrawable(arrayOf<Drawable>(under, base))
        layers.setLayerInset(1, 0, 0, 0, dp(ctx, 3))
        tv.background = layers
        tv.setPadding(dp(ctx, 7), dp(ctx, 1), dp(ctx, 7), dp(ctx, 5))
        if (minWidthDp > 0) tv.minWidth = dp(ctx, minWidthDp)
        return tv
    }

    /** Barra oscura de mensajes (como la barra inferior de los menús). */
    fun messageBar(ctx: Context): TextView {
        val tv = TextView(ctx)
        tv.typeface = bold
        tv.textSize = 18f
        tv.gravity = Gravity.CENTER
        tv.setTextColor(Color.WHITE)
        tv.background = grad(Color.parseColor("#2A2E34"), Color.parseColor("#0A0C0F"), dpf(ctx, 3f), dp(ctx, 1), Color.parseColor("#454B54"))
        tv.setPadding(dp(ctx, 12), dp(ctx, 6), dp(ctx, 12), dp(ctx, 6))
        return tv
    }

    /** Botón de acción azul con tipografía de título. */
    fun actionButton(ctx: Context, text: String, top: Int = BLUE_TOP, bottom: Int = BLUE_BOTTOM): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.typeface = title
        tv.textSize = 16f
        tv.setTextColor(Color.WHITE)
        tv.setShadowLayer(3f, 1f, 1f, Color.parseColor("#99000000"))
        tv.gravity = Gravity.CENTER
        tv.isClickable = true
        tv.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), dp(ctx, 10))
        val r = dpf(ctx, 3f)
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_pressed), grad(bottom, top, r, dp(ctx, 1), Color.parseColor("#1D4380")))
        s.addState(intArrayOf(-android.R.attr.state_enabled), grad(Color.parseColor("#6D7073"), Color.parseColor("#4A4D50"), r, dp(ctx, 1), Color.parseColor("#3A3D40")))
        s.addState(intArrayOf(), grad(top, bottom, r, dp(ctx, 1), Color.parseColor("#1D4380")))
        tv.background = s
        return tv
    }

    fun rankColor(rank: Int): Int = when {
        rank <= 50 -> ACCENT_GREEN
        rank <= 500 -> ACCENT_ORANGE
        else -> ACCENT_RED
    }
}

/** Fondo metálico con rayas horizontales, como el encabezado de PES. */
class StripedDrawable(private val topColor: Int, private val bottomColor: Int, private val density: Float) : Drawable() {
    private val paint = Paint()
    private val line = Paint()

    init { line.color = Color.argb(40, 0, 0, 0) }

    override fun draw(c: Canvas) {
        val b = bounds
        paint.shader = LinearGradient(0f, b.top.toFloat(), 0f, b.bottom.toFloat(), topColor, bottomColor, Shader.TileMode.CLAMP)
        c.drawRect(b, paint)
        var y = b.top.toFloat() + 2 * density
        while (y < b.bottom) {
            c.drawRect(b.left.toFloat(), y, b.right.toFloat(), y + density, line)
            y += 3 * density
        }
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Suppress("DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}

/** Encabezado: logo F + título + marcador a la derecha. */
class HeaderBar(ctx: Context, titleText: String, showScore: Boolean, subtitleText: String? = null) : LinearLayout(ctx) {
    val scoreView: TextView? = if (showScore) TextView(ctx) else null
    private val titleView = TextView(ctx)

    private fun dp(v: Int) = Ui.dp(context, v)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = StripedDrawable(Color.parseColor("#D3D6DA"), Color.parseColor("#6A7077"), ctx.resources.displayMetrics.density)
        setPadding(dp(14), dp(8), dp(12), dp(8))

        val logo = ImageView(ctx)
        logo.setImageResource(R.drawable.ic_f_mark)
        addView(logo, LayoutParams(dp(36), dp(36)))

        titleView.text = titleText.uppercase()
        titleView.typeface = Ui.title
        titleView.textSize = 22f
        titleView.setTextColor(Color.WHITE)
        titleView.setShadowLayer(4f, 2f, 2f, Color.parseColor("#CC000000"))
        titleView.setPadding(dp(10), 0, 0, 0)
        titleView.maxLines = 1
        val col = LinearLayout(ctx)
        col.orientation = VERTICAL
        col.addView(titleView)
        if (subtitleText != null) {
            val st = TextView(ctx)
            st.text = subtitleText
            st.typeface = Ui.bold
            st.textSize = 13f
            st.setTextColor(Color.parseColor("#F0F5FB"))
            st.setShadowLayer(3f, 1f, 1f, Color.parseColor("#CC000000"))
            st.setPadding(dp(10), 0, 0, 0)
            col.addView(st)
        }
        addView(col, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        scoreView?.let { s ->
            s.typeface = Ui.title
            s.textSize = 18f
            s.setTextColor(Color.WHITE)
            s.gravity = Gravity.CENTER
            s.background = Ui.grad(Color.parseColor("#17396A"), Color.parseColor("#0A1A33"), Ui.dpf(ctx, 4f), Ui.dp(ctx, 2), Color.parseColor("#4F86C6"))
            s.setPadding(dp(12), dp(3), dp(12), dp(3))
            addView(s, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        }
    }

    fun setScoreText(t: String) { scoreView?.text = t }
}

/** Fila de opción con número de camiseta, estilo lista de plantel de PES. */
class OptionRow(ctx: Context, number: Int) : LinearLayout(ctx) {
    enum class State { NORMAL, CORRECT, WRONG, OFF }

    private val label = TextView(ctx)
    private val darkText = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()),
        intArrayOf(Color.WHITE, Ui.TXT_DARK)
    )

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(Ui.dp(ctx, 10), Ui.dp(ctx, 8), Ui.dp(ctx, 14), Ui.dp(ctx, 8))
        isClickable = true
        addView(Ui.badge(ctx, number.toString(), Ui.ACCENT_GREEN, 32, 15f))
        label.typeface = Ui.bold
        label.textSize = 20f
        label.maxLines = 1
        label.setPadding(Ui.dp(ctx, 12), 0, 0, 0)
        label.isDuplicateParentStateEnabled = true
        addView(label, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        show(State.NORMAL)
    }

    var text: String
        get() = label.text.toString()
        set(v) { label.text = v }

    fun show(s: State) {
        isEnabled = (s == State.NORMAL)
        when (s) {
            State.NORMAL -> {
                background = Ui.rowStates(context, Ui.BLUE_TOP, Ui.BLUE_BOTTOM)
                label.setTextColor(darkText)
            }
            State.OFF -> {
                background = Ui.rowStates(context, Ui.BLUE_TOP, Ui.BLUE_BOTTOM)
                label.setTextColor(Color.parseColor("#3C4146"))
            }
            State.CORRECT -> {
                background = Ui.rowBg(context, Color.parseColor("#86DB74"), Color.parseColor("#3F9B3A"))
                label.setTextColor(Color.WHITE)
            }
            State.WRONG -> {
                background = Ui.rowBg(context, Color.parseColor("#EB7A6A"), Color.parseColor("#A9372C"))
                label.setTextColor(Color.WHITE)
            }
        }
    }
}

/** Barra de atributo (pista negra con relleno de color), como las barras de habilidades. */
class BarView(ctx: Context, private val pct: Int, private val color: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.color = Color.parseColor("#0F1317")
        c.drawRect(0f, 0f, w, h, p)
        val fillRight = (w - 2f) * pct / 100f + 1f
        p.color = color
        c.drawRect(1f, 1f, fillRight, h - 1f, p)
        p.color = Color.argb(70, 255, 255, 255)
        c.drawRect(1f, 1f, fillRight, h / 2f, p)
    }
}

/** Selector de opciones en fila (una activa, el resto grises). */
class Segmented(ctx: Context, labels: List<String>, selected: Int, private val onSelect: (Int) -> Unit) : LinearLayout(ctx) {
    private val views = ArrayList<TextView>()
    private var sel = selected

    init {
        orientation = HORIZONTAL
        labels.forEachIndexed { i, l ->
            val tv = TextView(ctx)
            tv.text = l
            tv.typeface = Ui.title
            tv.textSize = 13f
            tv.gravity = Gravity.CENTER
            tv.isClickable = true
            tv.setPadding(Ui.dp(ctx, 4), Ui.dp(ctx, 10), Ui.dp(ctx, 4), Ui.dp(ctx, 10))
            tv.setOnClickListener { sel = i; paint(); onSelect(i) }
            val lp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            if (i > 0) lp.leftMargin = Ui.dp(ctx, 4)
            addView(tv, lp)
            views.add(tv)
        }
        paint()
    }

    private fun paint() {
        views.forEachIndexed { i, tv ->
            if (i == sel) {
                tv.background = Ui.grad(Ui.BLUE_TOP, Ui.BLUE_BOTTOM, Ui.dpf(context, 3f), Ui.dp(context, 1), Color.parseColor("#1D4380"))
                tv.setTextColor(Color.WHITE)
                tv.setShadowLayer(3f, 1f, 1f, Color.parseColor("#99000000"))
            } else {
                tv.background = Ui.grad(Color.parseColor("#D2D4D6"), Color.parseColor("#A0A3A6"), Ui.dpf(context, 3f), Ui.dp(context, 1), Color.parseColor("#6A6D70"))
                tv.setTextColor(Ui.TXT_DARK)
                tv.setShadowLayer(0f, 0f, 0f, 0)
            }
        }
    }
}
