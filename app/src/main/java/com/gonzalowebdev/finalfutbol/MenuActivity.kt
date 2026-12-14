package com.gonzalowebdev.finalfutbol

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MenuActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding((24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt())
            setBackgroundColor(Color.WHITE)
        }
        root.addView(TextView(this).apply {
            text = "Quiz Fútbol"
            textSize = 30f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (32 * d).toInt())
        })
        fun addMode(label: String, target: Class<*>) {
            root.addView(Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 18f
                setOnClickListener { startActivity(Intent(this@MenuActivity, target)) }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        addMode("¿Quién es? (foto)", MainActivity::class.java)
        addMode("Trayectoria (escudos)", CareerActivity::class.java)
        addMode("Contexto futbolero", ContextoActivity::class.java)
        setContentView(root)
    }
}
