package com.gonzalowebdev.finalfutbol

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

/** Efectos de sonido simples (tonos del sistema), se pueden apagar en Opciones. */
object Sfx {
    private var tone: ToneGenerator? = null

    private fun play(ctx: Context, type: Int) {
        if (!Settings.sound(ctx)) return
        try {
            if (tone == null) tone = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            tone?.startTone(type, 160)
        } catch (e: RuntimeException) {
            tone = null
        }
    }

    fun ok(ctx: Context) = play(ctx, ToneGenerator.TONE_PROP_ACK)
    fun bad(ctx: Context) = play(ctx, ToneGenerator.TONE_PROP_NACK)
    fun win(ctx: Context) = play(ctx, ToneGenerator.TONE_PROP_BEEP2)
}
