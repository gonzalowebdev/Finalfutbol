package com.gonzalowebdev.finalfutbol

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Rayas horizontales finas del encabezado (3 líneas de 2 dp cada 5 dp). */
class StripeView(ctx: Context) : View(ctx) {
    private val p = Paint()
    private val d = ctx.resources.displayMetrics.density

    override fun onDraw(c: Canvas) {
        p.color = Theme.p.headLine
        for (k in 0 until 3) c.drawRect(0f, k * 5 * d, width.toFloat(), (k * 5 + 2) * d, p)
    }
}

/** Sol retro: círculo con contorno y franjas en la mitad inferior. */
class SunView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = ctx.resources.displayMetrics.density

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val border = 3 * d
        val pal = Theme.p
        p.style = Paint.Style.FILL
        p.color = pal.sunBg
        c.drawCircle(w / 2, h / 2, w / 2, p)
        val clip = Path()
        clip.addCircle(w / 2, h / 2, w / 2 - border, Path.Direction.CW)
        c.save()
        c.clipPath(clip)
        val bottom = h - border
        val top = bottom - 26 * d
        p.color = pal.sunB
        var y = top + 3 * d
        while (y < bottom) {
            c.drawRect(border, y, w - border, minOf(y + 3 * d, bottom), p)
            y += 6 * d
        }
        c.restore()
        p.style = Paint.Style.STROKE
        p.strokeWidth = border
        p.color = pal.sunLine
        c.drawCircle(w / 2, h / 2, w / 2 - border / 2, p)
    }
}

/** Encabezado de la pantalla de inicio: etiqueta con rayas, sol y título retro (130 dp + sombra de 4 dp). */
class HomeHeader(ctx: Context, label: String) : LinearLayout(ctx) {
    init {
        val d = ctx.resources.displayMetrics.density
        orientation = VERTICAL
        background = Ui.badge(ctx, Theme.p.headBg, 18f, 4f, 4f)
        setPadding((20 * d).toInt(), (14 * d).toInt(), (24 * d).toInt(), (16 * d).toInt())

        val top = LinearLayout(ctx)
        top.orientation = HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL

        val col = LinearLayout(ctx)
        col.orientation = VERTICAL
        val lab = TextView(ctx)
        lab.text = label
        lab.typeface = Ui.bold
        lab.includeFontPadding = false
        Ui.sizeDp(lab, 12f)
        lab.letterSpacing = 0.125f
        lab.setTextColor(Theme.p.headLabel)
        lab.maxLines = 1
        col.addView(lab)
        val stripes = StripeView(ctx)
        val slp = LayoutParams(LayoutParams.MATCH_PARENT, (14 * d).toInt())
        slp.topMargin = (8 * d).toInt()
        col.addView(stripes, slp)
        top.addView(col, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val sun = SunView(ctx)
        val sunLp = LayoutParams((58 * d).toInt(), (58 * d).toInt())
        sunLp.leftMargin = (14 * d).toInt()
        top.addView(sun, sunLp)
        addView(top, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        addView(View(ctx), LayoutParams(1, 0, 1f))

        val title = RetroTitle(ctx, "FINAL FÚTBOL", 32f, Theme.p.headTitle, Ui.LINE)
        addView(title, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }
}

/** Barra de nivel en forma de píldora (38 dp) con relleno proporcional al XP. */
class XpPill(ctx: Context, private val ratio: Float, private val left: String, private val right: String) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = ctx.resources.displayMetrics.density

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val border = 3 * d
        val pal = Theme.p
        val clip = Path()
        clip.addRoundRect(0f, 0f, w, h, h / 2, h / 2, Path.Direction.CW)

        p.style = Paint.Style.FILL
        p.color = pal.badge
        c.drawPath(clip, p)

        val fillRight = w * ratio.coerceIn(0.04f, 1f)
        c.save()
        c.clipPath(clip)
        p.color = pal.xpFill
        c.drawRect(0f, 0f, fillRight, h, p)
        if (ratio < 1f) {
            p.color = pal.line
            c.drawRect(fillRight - border, 0f, fillRight, h, p)
        }
        c.restore()

        p.style = Paint.Style.STROKE
        p.strokeWidth = border
        p.color = pal.line
        val r = h / 2 - border / 2
        c.drawRoundRect(border / 2, border / 2, w - border / 2, h - border / 2, r, r, p)

        p.style = Paint.Style.FILL
        p.typeface = Ui.title
        p.includeFontPadding = false
        p.textSize = 13 * d
        val fm = p.fontMetrics
        val y = h / 2 - (fm.ascent + fm.descent) / 2
        p.color = pal.xpFillText
        p.textAlign = Paint.Align.LEFT
        c.drawText(left, border + 14 * d, y, p)
        p.color = if (ratio > 0.85f) pal.xpFillText else pal.ink
        p.textAlign = Paint.Align.RIGHT
        c.drawText(right, w - border - 14 * d, y, p)
    }
}

/** Tarjeta de modo de juego: ficha con ícono, título y subtítulo (60 dp + sombra de 4 dp). */
class ModeCard(ctx: Context, index: Int, titleText: String, subText: String, iconRes: Int, selected: Boolean) : LinearLayout(ctx) {
    init {
        val d = ctx.resources.displayMetrics.density
        val pal = Theme.p
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isClickable = true
        val st = StateListDrawable()
        st.addState(intArrayOf(android.R.attr.state_pressed), Ui.badge(ctx, pal.selBg, 15f, 3.5f, 4f))
        st.addState(intArrayOf(), Ui.badge(ctx, if (selected) pal.selBg else pal.badge, 15f, 3.5f, 4f))
        background = st
        setPadding((11.5f * d).toInt(), 0, (19.5f * d).toInt(), (4 * d).toInt())

        val tile = FrameLayout(ctx)
        val k = index % pal.tileFill.size
        tile.background = Ui.badge(ctx, pal.tileFill[k], 11f, 3f, 0f)
        val icon = ImageView(ctx)
        icon.setImageResource(iconRes)
        icon.imageTintList = ColorStateList.valueOf(pal.tileStroke[k])
        tile.addView(icon, FrameLayout.LayoutParams((24 * d).toInt(), (24 * d).toInt(), Gravity.CENTER))
        addView(tile, LayoutParams((42 * d).toInt(), (42 * d).toInt()))

        val pressed = intArrayOf(android.R.attr.state_pressed)
        val col = LinearLayout(ctx)
        col.orientation = VERTICAL
        val t = FitText(ctx)
        t.text = titleText
        t.typeface = Ui.title
        t.includeFontPadding = false
        Ui.sizeDp(t, 16f)
        t.maxLines = 1
        t.includeFontPadding = false
        t.setTextColor(ColorStateList(arrayOf(pressed, intArrayOf()), intArrayOf(pal.selText, if (selected) pal.selText else pal.ink)))
        t.isDuplicateParentStateEnabled = true
        col.addView(t)
        val s = FitText(ctx)
        s.text = subText
        s.typeface = Ui.body
        s.includeFontPadding = false
        Ui.sizeDp(s, 12f)
        s.maxLines = 1
        s.includeFontPadding = false
        s.setTextColor(ColorStateList(arrayOf(pressed, intArrayOf()), intArrayOf(pal.selSub, if (selected) pal.selSub else pal.sub)))
        s.isDuplicateParentStateEnabled = true
        col.addView(s)
        val clp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        clp.leftMargin = (12 * d).toInt()
        addView(col, clp)
    }
}
