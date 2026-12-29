package com.gonzalowebdev.finalfutbol

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.CountDownTimer
import android.view.View

/** Barra de tiempo de la ronda (solo en dificultad difícil). */
class TimerBar(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var frac = 1f

    fun setFraction(f: Float) {
        frac = f.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.style = Paint.Style.FILL
        val s = 1.5f * resources.displayMetrics.density
        p.color = Ui.BADGE
        c.drawRect(0f, 0f, w, h, p)
        p.color = if (frac < 0.3f) Color.parseColor("#D8402F") else Theme.p.xpFill
        c.drawRect(s, s, s + (w - 2 * s) * frac, h - s, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 2
        p.color = Ui.LINE
        c.drawRect(0f, 0f, w, h, p)
    }
}

class RoundTimer(private val bar: TimerBar, private val onTimeout: () -> Unit) {
    private var t: CountDownTimer? = null

    fun start(ms: Long) {
        t?.cancel()
        bar.visibility = View.VISIBLE
        bar.setFraction(1f)
        t = object : CountDownTimer(ms, 100) {
            override fun onTick(left: Long) { bar.setFraction(left.toFloat() / ms) }
            override fun onFinish() {
                bar.setFraction(0f)
                onTimeout()
            }
        }.start()
    }

    fun cancel() {
        t?.cancel()
        t = null
    }

    fun hide() {
        cancel()
        bar.visibility = View.GONE
    }
}

object Game {
    private fun fmt(m: Double): String = if (m % 1.0 == 0.0) m.toInt().toString() else m.toString()

    private fun extras(sb: StringBuilder, g: Progress.Gain) {
        if (g.levelUp != null) sb.append("\n¡SUBISTE AL NIVEL ").append(g.levelUp).append("!")
        g.unlocked.forEach { sb.append("\nLOGRO: ").append(it.title) }
    }

    fun message(pts: Int, mult: Double, streak: Int, g: Progress.Gain): String {
        val sb = StringBuilder("¡CORRECTO!  +").append(pts)
        if (mult > 1.0) sb.append("  (x").append(fmt(mult)).append(")")
        if (streak >= 2) sb.append("  ·  RACHA ").append(streak)
        extras(sb, g)
        return sb.toString()
    }

    fun winMessage(base: String, g: Progress.Gain): String {
        val sb = StringBuilder(base).append("\n+").append(g.xp).append(" XP")
        extras(sb, g)
        return sb.toString()
    }

    /** Bonus por nombrar a alguien poco conocido (según cantidad de enlaces en Wikipedia). */
    fun obscurity(sl: Int): Int = when {
        sl >= 100 -> 0
        sl >= 60 -> 3
        sl >= 40 -> 6
        sl >= 25 -> 10
        sl >= 15 -> 15
        else -> 20
    }

    fun delay(g: Progress.Gain): Long = if (g.levelUp != null || g.unlocked.isNotEmpty()) 1700L else 700L

    fun celebrate(ctx: Context, g: Progress.Gain) {
        if (g.levelUp != null || g.unlocked.isNotEmpty()) Sfx.win(ctx) else Sfx.ok(ctx)
    }
}
