package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.ln
import kotlin.math.max

/** Estilo insignia retro: colores planos, contornos gruesos y sombras duras. Los colores salen de `Theme`. */
object Ui {
    private fun c(s: String) = Color.parseColor(s)

    val INK: Int get() = Theme.p.ink
    val TEXT: Int get() = Theme.p.ink
    val INK_SOFT: Int get() = Theme.p.sub
    val INK_DARK: Int get() = Theme.p.selText
    val SEL_TEXT: Int get() = Theme.p.selText
    val SEL_SUB: Int get() = Theme.p.selSub
    val SEL_BG: Int get() = Theme.p.selBg
    val BG: Int get() = Theme.p.bg
    val BADGE: Int get() = Theme.p.badge
    val ACCENT: Int get() = Theme.p.navy
    val GOLD: Int get() = Theme.p.navy
    val ON_BG: Int get() = Theme.p.ink
    val EMPTY: Int get() = blend(Theme.p.badge, Theme.p.bg, 0.45f)

    val LINE: Int get() = Theme.p.line
    val CAPTION: Int get() = Theme.p.caption
    val TXT_OK: Int get() = Theme.p.okText
    val TXT_BAD: Int get() = Theme.p.badText
    val OK_FILL: Int get() = Theme.p.okFill
    val BAD_FILL: Int get() = Theme.p.badFill
    val DANGER = c("#C8362B")
    val CREAM = c("#FFF6DC")

    fun blend(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1 - t) + Color.red(b) * t).toInt()
        val g = (Color.green(a) * (1 - t) + Color.green(b) * t).toInt()
        val bl = (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt()
        return Color.rgb(r, g, bl)
    }

    private var titleFont: Typeface? = null
    private var bodyFont: Typeface? = null
    private var boldFont: Typeface? = null

    fun init(ctx: Context) {
        Theme.load(ctx)
        if (titleFont == null) {
            val a = ctx.assets
            titleFont = Typeface.createFromAsset(a, "fonts/ArchivoBlack-Regular.ttf")
            bodyFont = Typeface.createFromAsset(a, "fonts/Archivo-SemiBold.ttf")
            boldFont = Typeface.createFromAsset(a, "fonts/Archivo-Bold.ttf")
        }
    }

    val title: Typeface get() = titleFont ?: Typeface.DEFAULT_BOLD
    val body: Typeface get() = bodyFont ?: Typeface.DEFAULT
    val bold: Typeface get() = boldFont ?: Typeface.DEFAULT_BOLD

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()
    fun dpf(ctx: Context, v: Float): Float = v * ctx.resources.displayMetrics.density

    /** Tamaño de texto en dp exactos (no cambia con el tamaño de fuente del sistema). */
    fun sizeDp(tv: TextView, v: Float) { tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, v) }

    private fun isLight(color: Int): Boolean =
        (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0 > 0.6

    fun window(a: Activity, status: Int = BG) {
        a.window.statusBarColor = status
        a.window.navigationBarColor = BG
        var f = a.window.decorView.systemUiVisibility
        f = if (isLight(status)) f or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else f and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        if (Build.VERSION.SDK_INT >= 26) {
            f = if (isLight(BG)) f or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else f and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
        }
        a.window.decorView.systemUiVisibility = f
    }

    fun grad(top: Int, bottom: Int, radius: Float = 0f, strokePx: Int = 0, strokeColor: Int = 0): GradientDrawable {
        val g = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
        g.setCornerRadius(radius)
        if (strokePx > 0) g.setStroke(strokePx, strokeColor)
        return g
    }

    /** Pantalla con el fondo liso de la paleta. */
    fun screen(ctx: Context, content: View): FrameLayout {
        val f = FrameLayout(ctx)
        f.setBackgroundColor(BG)
        f.addView(content, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        return f
    }

    /** Insignia: rectángulo redondeado con contorno grueso y sombra dura abajo a la derecha. */
    fun badge(ctx: Context, fill: Int, radiusDp: Float = 14f, strokeDp: Float = 3f, shadowDp: Float = 3f, line: Int = LINE): Drawable =
        BadgeDrawable(fill, line, dpf(ctx, radiusDp), dpf(ctx, strokeDp), dpf(ctx, shadowDp))

    fun panel(ctx: Context): Drawable = badge(ctx, BADGE, 16f, 4f, 4f)
    fun infoBg(ctx: Context): Drawable = badge(ctx, BADGE, 12f, 3f, 3f)
    fun inputBg(ctx: Context): Drawable = badge(ctx, BADGE, 14f, 3.5f, 3f)

    fun rowStates(ctx: Context): StateListDrawable {
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_pressed), badge(ctx, SEL_BG, 14f, 3.5f, 4f))
        s.addState(intArrayOf(-android.R.attr.state_enabled), badge(ctx, EMPTY, 14f, 3.5f, 4f))
        s.addState(intArrayOf(), badge(ctx, BADGE, 14f, 3.5f, 4f))
        return s
    }

    fun rowFlat(ctx: Context, fill: Int, unused: Int = 0, unused2: Int = 0): Drawable = badge(ctx, fill, 14f, 3.5f, 4f)
    fun rowNormal(ctx: Context): Drawable = badge(ctx, BADGE, 14f, 3.5f, 4f)
    fun rowSelected(ctx: Context): Drawable = badge(ctx, SEL_BG, 14f, 3.5f, 4f)

    fun textOnRow(): ColorStateList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()), intArrayOf(SEL_TEXT, INK))

    fun softOnRow(): ColorStateList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()), intArrayOf(SEL_SUB, INK_SOFT))

    fun posColor(code: String?): Int = when (code) {
        "GK" -> c("#E6A23C")
        "CB", "SB", "SW" -> c("#3FB6A8")
        "DMF", "CMF", "AMF", "WF", "SMF" -> c("#5CC04A")
        "SS", "CF" -> c("#D9473B")
        else -> CAPTION
    }

    /** Etiqueta de posición: píldora de color con contorno. */
    fun tag(ctx: Context, label: String, accent: Int, minWidthDp: Int = 46, sizeSp: Float = 14f): TextView {
        val tv = TextView(ctx)
        tv.text = label
        tv.typeface = bold
        tv.textSize = sizeSp
        tv.setTextColor(c("#1E1E1E"))
        tv.gravity = Gravity.CENTER
        tv.background = badge(ctx, accent, 8f, 2.5f, 0f)
        tv.setPadding(dp(ctx, 6), dp(ctx, 2), dp(ctx, 6), dp(ctx, 2))
        tv.minWidth = dp(ctx, minWidthDp)
        return tv
    }

    /** Barra de mensajes: insignia crema con texto centrado. */
    fun messageBar(ctx: Context): TextView {
        val tv = TextView(ctx)
        tv.typeface = bold
        tv.textSize = 14f
        tv.gravity = Gravity.CENTER
        tv.setTextColor(INK)
        tv.setLineSpacing(0f, 1.15f)
        tv.background = badge(ctx, BADGE, 14f, 3f, 3f)
        tv.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 12))
        return tv
    }

    /** Botón: insignia crema; al tocar toma el color de selección. `danger` lo pinta de rojo. */
    fun button(ctx: Context, text: String, danger: Boolean = false): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.typeface = title
        tv.textSize = 14f
        tv.gravity = Gravity.CENTER
        tv.isClickable = true
        tv.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 15))
        val s = StateListDrawable()
        if (danger) {
            s.addState(intArrayOf(android.R.attr.state_pressed), badge(ctx, c("#E5483C"), 12f, 3.5f, 3f))
            s.addState(intArrayOf(-android.R.attr.state_enabled), badge(ctx, EMPTY, 12f, 3.5f, 3f))
            s.addState(intArrayOf(), badge(ctx, DANGER, 12f, 3.5f, 3f))
            tv.setTextColor(ColorStateList(
                arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()), intArrayOf(CAPTION, CREAM)))
        } else {
            s.addState(intArrayOf(android.R.attr.state_pressed), badge(ctx, SEL_BG, 12f, 3.5f, 3f))
            s.addState(intArrayOf(-android.R.attr.state_enabled), badge(ctx, EMPTY, 12f, 3.5f, 3f))
            s.addState(intArrayOf(), badge(ctx, BADGE, 12f, 3.5f, 3f))
            tv.setTextColor(ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
                intArrayOf(SEL_TEXT, CAPTION, INK)))
        }
        tv.background = s
        return tv
    }

    /** Color de "calor": cuanto más cerca del jugador secreto, más caliente. */
    fun heat(rank: Int): Int = when {
        rank <= 30 -> if (Theme.p.dark) c("#FF6B57") else c("#D8402F")
        rank <= 300 -> if (Theme.p.dark) c("#FFA531") else c("#D98500")
        rank <= 1500 -> if (Theme.p.dark) c("#E7C53B") else c("#A88A00")
        else -> if (Theme.p.dark) c("#6AA9F2") else c("#2F6DB5")
    }

    /** Casillero de club con número de orden. */
    fun tile(ctx: Context, n: Int, bmp: Bitmap?, name: String): View {
        val f = FrameLayout(ctx)
        f.background = badge(ctx, CREAM, 11f, 3f, 0f)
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
            tv.textSize = 13f
            tv.gravity = Gravity.CENTER
            tv.setTextColor(c("#1E1E1E"))
            tv.setPadding(dp(ctx, 6), dp(ctx, 16), dp(ctx, 6), dp(ctx, 6))
            f.addView(tv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        val b = tag(ctx, n.toString(), Theme.p.tileFill[1], 0, 11f)
        b.setTextColor(Theme.p.tileStroke[1])
        val blp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START)
        blp.setMargins(dp(ctx, 5), dp(ctx, 5), 0, 0)
        f.addView(b, blp)
        return f
    }

    /** Título de sección: insignia crema con texto del color pedido. */
    fun sectionHead(ctx: Context, text: String, color: Int): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.typeface = title
        tv.textSize = 13f
        tv.setTextColor(color)
        tv.background = badge(ctx, BADGE, 10f, 3f, 3f)
        tv.setPadding(dp(ctx, 12), dp(ctx, 7), dp(ctx, 12), dp(ctx, 10))
        return tv
    }
}

/** Insignia con contorno y sombra dura; la sombra queda dentro de los límites de la vista. */
class BadgeDrawable(
    private val fill: Int,
    private val line: Int,
    private val radius: Float,
    private val stroke: Float,
    private val shadow: Float
) : Drawable() {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private val shadowBox = RectF()
    private val inner = RectF()

    init {
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = fill
        linePaint.style = Paint.Style.STROKE
        linePaint.strokeWidth = stroke
        linePaint.color = line
    }

    override fun onBoundsChange(b: Rect) {
        box.set(b.left.toFloat(), b.top.toFloat(), b.right - shadow, b.bottom - shadow)
        shadowBox.set(box)
        shadowBox.offset(shadow, shadow)
        inner.set(box)
        inner.inset(stroke / 2f, stroke / 2f)
    }

    override fun draw(c: Canvas) {
        if (shadow > 0f) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG)
            sp.color = line
            sp.alpha = fillPaint.alpha
            c.drawRoundRect(shadowBox, radius, radius, sp)
        }
        c.drawRoundRect(box, radius, radius, fillPaint)
        if (stroke > 0f) c.drawRoundRect(inner, max(radius - stroke / 2f, 0f), max(radius - stroke / 2f, 0f), linePaint)
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        linePaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        linePaint.colorFilter = colorFilter
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** TextView de una línea que reduce el tamaño hasta que el texto entra en el ancho disponible. */
class FitText(ctx: Context) : TextView(ctx) {
    private var baseSp = 0f
    private var fitting = false
    var minSp = 11f

    override fun setTextSize(size: Float) {
        baseSp = size
        super.setTextSize(size)
    }

    override fun setTextSize(unit: Int, size: Float) {
        if (!fitting) {
            val dm = resources.displayMetrics
            baseSp = TypedValue.applyDimension(unit, size, dm) / dm.scaledDensity
        }
        super.setTextSize(unit, size)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val mode = MeasureSpec.getMode(widthMeasureSpec)
        if (baseSp > 0f && maxLines == 1 && text.isNotEmpty() && mode != MeasureSpec.UNSPECIFIED) {
            val avail = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
            if (avail > 0) {
                val dens = resources.displayMetrics.scaledDensity
                val p = Paint(paint)
                var s = baseSp
                p.textSize = s * dens
                val str = text.toString()
                while (s > minSp && p.measureText(str) > avail) {
                    s -= 0.5f
                    p.textSize = s * dens
                }
                fitting = true
                super.setTextSize(TypedValue.COMPLEX_UNIT_SP, s)
                fitting = false
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}

/** Título retro: relleno de color con contorno oscuro y sombra dura (se achica si no entra). */
class RetroTitle(ctx: Context, private val text: String, private val sizeDp: Float, private val fill: Int, private val edge: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = ctx.resources.displayMetrics.density
    private val offsets = listOf(-2f to -2f, 2f to -2f, -2f to 2f, 2f to 2f, 0f to 3f, 3f to 3f)

    init { p.typeface = Ui.title }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val avail = MeasureSpec.getSize(widthSpec).toFloat()
        var s = sizeDp
        p.textSize = s * d
        while (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED && p.measureText(text) + 6 * d > avail && s > 12f) {
            s -= 1f
            p.textSize = s * d
        }
        val fm = p.fontMetrics
        setMeasuredDimension(
            resolveSize((p.measureText(text) + 6 * d).toInt(), widthSpec),
            resolveSize(((fm.descent - fm.ascent) + 6 * d).toInt(), heightSpec)
        )
    }

    override fun onDraw(c: Canvas) {
        val fm = p.fontMetrics
        val x = 3 * d
        val y = 3 * d - fm.ascent
        p.style = Paint.Style.FILL
        p.color = edge
        for ((dx, dy) in offsets) c.drawText(text, x + dx * d, y + dy * d, p)
        p.color = fill
        c.drawText(text, x, y, p)
    }
}

/** Encabezado de pantalla: insignia con escudo F, título retro y marcador opcional. */
class HeaderBar(ctx: Context, titleText: String, subtitleText: String?, scoreLabel: String?) : LinearLayout(ctx) {
    private val valueView = TextView(ctx)
    private val capView = TextView(ctx)

    private fun dp(v: Int) = Ui.dp(context, v)

    init {
        orientation = VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(2))

        val row = LinearLayout(ctx)
        row.orientation = HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.background = Ui.badge(ctx, Theme.p.headBg, 18f, 4f, 4f)
        row.setPadding(dp(12), dp(9), dp(14), dp(13))

        val crest = FrameLayout(ctx)
        crest.background = Ui.badge(ctx, Theme.p.crest, 11f, 3f, 0f)
        val logo = ImageView(ctx)
        logo.setImageResource(R.drawable.ic_f_mark)
        logo.setPadding(dp(5), dp(5), dp(5), dp(5))
        crest.addView(logo, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        row.addView(crest, LayoutParams(dp(44), dp(44)))

        val title = RetroTitle(ctx, titleText.uppercase(), 24f, Theme.p.headTitle, Ui.LINE)
        val tlp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        tlp.leftMargin = dp(8)
        row.addView(title, tlp)

        if (scoreLabel != null) {
            val info = LinearLayout(ctx)
            info.orientation = VERTICAL
            info.gravity = Gravity.CENTER
            info.background = Ui.badge(ctx, Ui.BADGE, 12f, 3f, 0f)
            info.setPadding(dp(10), dp(3), dp(10), dp(4))
            valueView.typeface = Ui.title
            valueView.includeFontPadding = false
            valueView.textSize = 20f
            valueView.setTextColor(Ui.INK)
            valueView.gravity = Gravity.CENTER
            valueView.text = "0"
            info.addView(valueView)
            capView.text = scoreLabel
            capView.typeface = Ui.bold
            capView.includeFontPadding = false
            capView.textSize = 10f
            capView.setTextColor(Ui.INK_SOFT)
            capView.gravity = Gravity.CENTER
            info.addView(capView)
            val ilp = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            ilp.leftMargin = dp(6)
            row.addView(info, ilp)
        }
        addView(row)

        if (subtitleText != null) {
            val st = TextView(ctx)
            st.text = subtitleText
            st.typeface = Ui.bold
            st.includeFontPadding = false
            st.textSize = 12f
            st.letterSpacing = 0.08f
            st.setTextColor(Ui.ON_BG)
            st.setPadding(dp(4), dp(8), 0, 0)
            addView(st)
        }
    }

    fun setScore(v: String) { valueView.text = v }
    fun setLabel(v: String) { capView.text = v }
}

/** Fila de respuesta: nombre a la izquierda y etiqueta de posición a la derecha. */
class OptionRow(ctx: Context, number: Int) : LinearLayout(ctx) {
    enum class State { NORMAL, CORRECT, WRONG, OFF }

    private val nameView = FitText(ctx)
    private val tagBox = FrameLayout(ctx)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = Ui.dp(ctx, 62)
        setPadding(Ui.dp(ctx, 18), Ui.dp(ctx, 6), Ui.dp(ctx, 22), Ui.dp(ctx, 10))
        isClickable = true

        nameView.typeface = Ui.bold

        nameView.includeFontPadding = false
        nameView.textSize = 19f
        nameView.maxLines = 1
        nameView.isDuplicateParentStateEnabled = true
        addView(nameView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val tlp = LayoutParams(Ui.dp(ctx, 50), LayoutParams.WRAP_CONTENT)
        tlp.leftMargin = Ui.dp(ctx, 10)
        addView(tagBox, tlp)
        show(State.NORMAL)
    }

    var text: String
        get() = nameView.text.toString()
        set(v) { nameView.text = v }

    fun setPos(code: String?) {
        tagBox.removeAllViews()
        if (code != null) {
            tagBox.addView(Ui.tag(context, code, Ui.posColor(code), 46, 12f),
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        }
    }

    fun show(s: State) {
        isEnabled = (s == State.NORMAL)
        when (s) {
            State.NORMAL -> {
                background = Ui.rowStates(context)
                nameView.setTextColor(Ui.textOnRow())
            }
            State.OFF -> {
                background = Ui.rowStates(context)
                nameView.setTextColor(Ui.CAPTION)
            }
            State.CORRECT -> {
                background = Ui.rowFlat(context, Ui.OK_FILL)
                nameView.setTextColor(Ui.INK)
            }
            State.WRONG -> {
                background = Ui.rowFlat(context, Ui.BAD_FILL)
                nameView.setTextColor(Ui.INK)
            }
        }
    }
}

/** Selector con flechas: ◀ VALOR ▶ */
class Chooser(ctx: Context, caption: String, private val options: List<String>, index: Int, private val allow: ((Int) -> String?)? = null, private val onChange: (Int) -> Unit) : LinearLayout(ctx) {
    private var idx = index
    private val valueView = TextView(ctx)

    private fun dp(v: Int) = Ui.dp(context, v)

    init {
        orientation = VERTICAL
        setPadding(dp(4), dp(3), dp(4), dp(3))
        val cap = TextView(ctx)
        cap.text = caption
        cap.typeface = Ui.bold
        cap.includeFontPadding = false
        cap.textSize = 12f
        cap.setTextColor(Ui.INK_SOFT)
        addView(cap)

        val row = LinearLayout(ctx)
        row.orientation = HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.addView(arrow(false), LayoutParams(dp(38), dp(32)))
        valueView.typeface = Ui.title
        valueView.includeFontPadding = false
        valueView.textSize = 16f
        valueView.setTextColor(Ui.INK)
        valueView.gravity = Gravity.CENTER
        valueView.maxLines = 1
        row.addView(valueView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        row.addView(arrow(true), LayoutParams(dp(38), dp(32)))
        addView(row)
        refresh()
    }

    private fun arrow(forward: Boolean): View {
        val f = FrameLayout(context)
        f.isClickable = true
        val iv = ImageView(context)
        iv.setImageResource(R.drawable.ic_tri)
        iv.setColorFilter(Ui.ACCENT)
        if (!forward) iv.scaleX = -1f
        iv.setPadding(dp(8), dp(6), dp(8), dp(6))
        f.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        f.setOnClickListener {
            val next = (idx + (if (forward) 1 else options.size - 1)) % options.size
            val msg = allow?.invoke(next)
            if (msg != null) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            } else {
                idx = next
                refresh()
                onChange(idx)
            }
        }
        return f
    }

    private fun refresh() { valueView.text = options[idx] }
}

/** Caja con el ranking y una barra de color. */
class RankBox(ctx: Context, rank: Int, total: Int) : LinearLayout(ctx) {
    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        background = Ui.badge(ctx, Ui.BADGE, 12f, 3f, 0f)
        setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 4), Ui.dp(ctx, 8), Ui.dp(ctx, 6))
        val color = Ui.heat(rank)
        val num = TextView(ctx)
        num.text = "#$rank"
        num.typeface = Ui.title
        num.includeFontPadding = false
        num.textSize = 16f
        num.setTextColor(color)
        num.gravity = Gravity.CENTER
        addView(num)
        val fill = (100 * (1 - ln(rank.toDouble()) / ln(max(total, 2).toDouble()))).toInt().coerceIn(4, 100)
        val bar = BarView(ctx, fill, color)
        val blp = LayoutParams(Ui.dp(ctx, 70), Ui.dp(ctx, 8))
        blp.topMargin = Ui.dp(ctx, 3)
        addView(bar, blp)
    }
}

/** Barra de atributo: pista clara con contorno y relleno de color. */
class BarView(ctx: Context, private val pct: Int, private val color: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = ctx.resources.displayMetrics.density

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val s = 1.5f * d
        p.style = Paint.Style.FILL
        p.color = Ui.blend(Ui.BADGE, Ui.INK, 0.15f)
        c.drawRect(0f, 0f, w, h, p)
        p.color = color
        c.drawRect(s, s, s + (w - 2 * s) * pct / 100f, h - s, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 2
        p.color = Ui.LINE
        c.drawRect(0f, 0f, w, h, p)
    }
}
