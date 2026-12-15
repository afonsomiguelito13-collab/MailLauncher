package com.maillauncher.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val backgroundColor = Color.rgb(19, 23, 31)
    private val panelColor = Color.rgb(31, 38, 49)
    private val accentColor = Color.rgb(91, 156, 235)
    private val primaryText = Color.rgb(240, 243, 248)
    private val secondaryText = Color.rgb(157, 169, 185)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        setContentView(createHome())
    }

    private fun createHome(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(dp(24), dp(34), dp(24), dp(24))
            setBackgroundColor(backgroundColor)
        }

        root.addView(label("MAILLAUNCHER", 13, accentColor, true))
        root.addView(space(34))
        root.addView(label("Minecraft,\ncomo antigamente.", 30, primaryText, true))
        root.addView(space(10))
        root.addView(label("A tua viagem começa na era Alpha.", 15, secondaryText))
        root.addView(space(34))

        val versionCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = rounded(panelColor, 18)
        }

        versionCard.addView(label("PERFIL ATUAL", 11, secondaryText, true))
        versionCard.addView(space(14))
        versionCard.addView(label("MINECRAFT ALPHA", 21, primaryText, true))
        versionCard.addView(space(5))
        versionCard.addView(label("Versão selecionada", 14, secondaryText))

        root.addView(versionCard)
        root.addView(space(18))

        val versionsButton = Button(this).apply {
            text = "ESCOLHER VERSÃO"
            isAllCaps = false
            textSize = 14f
            setTextColor(primaryText)
            background = rounded(accentColor, 12)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setOnClickListener { showVersions() }
        }
        root.addView(
            versionsButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        )

        root.addView(space(24))
        root.addView(label("MAILLAUNCHER  •  0.1.0", 12, secondaryText))

        return root
    }

    private fun showVersions() {
        AlertDialog.Builder(this)
            .setTitle("Versões disponíveis")
            .setSingleChoiceItems(arrayOf("Minecraft Alpha"), 0) { dialog, _ ->
                dialog.dismiss()
            }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun label(
        value: String,
        size: Int,
        color: Int,
        bold: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setLineSpacing(dp(2).toFloat(), 1f)
    }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
