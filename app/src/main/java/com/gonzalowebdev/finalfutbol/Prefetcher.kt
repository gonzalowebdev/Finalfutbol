package com.gonzalowebdev.finalfutbol

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/**
 * Carga las próximas rondas en segundo plano mientras el jugador responde la actual,
 * así el cambio de ronda es instantáneo. Todo el estado se toca en el hilo principal.
 */
class Prefetcher<T>(private val depth: Int, private val loader: () -> T) {
    class Res<T>(val value: T?, val error: Exception?)

    private val main = Handler(Looper.getMainLooper())
    private val pool = Executors.newFixedThreadPool(2)
    private val ready = ArrayDeque<T>()
    private var inFlight = 0
    private var waiter: ((Res<T>) -> Unit)? = null
    private var closed = false

    fun next(cb: (Res<T>) -> Unit) {
        if (ready.isNotEmpty()) {
            cb(Res(ready.removeFirst(), null))
        } else {
            waiter = cb
        }
        fill()
    }

    fun shutdown() {
        closed = true
        waiter = null
        pool.shutdownNow()
    }

    private fun fill() {
        if (closed) return
        while (ready.size + inFlight < depth || (waiter != null && inFlight == 0)) {
            inFlight++
            pool.execute {
                val res = try { Res(loader(), null) } catch (e: Exception) { Res<T>(null, e) }
                main.post { inFlight--; done(res) }
            }
        }
    }

    private fun done(res: Res<T>) {
        if (closed) return
        val w = waiter
        if (w != null) {
            waiter = null
            w(res)
        } else if (res.value != null) {
            ready.addLast(res.value)
        } else {
            // falló sin nadie esperando: reintentar más tarde, sin ciclo apretado
            main.postDelayed({ fill() }, 3000)
            return
        }
        fill()
    }
}
