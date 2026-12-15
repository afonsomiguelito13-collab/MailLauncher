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
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val backgroundColor = Color.rgb(19, 23, 31)
    private val panelColor = Color.rgb(31, 38, 49)
    private val accentColor = Color.rgb(91, 156, 235)
    private val primaryText = Color.rgb(240, 243, 248)
    private val secondaryText = Color.rgb(157, 169, 185)

    private lateinit var javaStatus: TextView
    private lateinit var javaProgress: ProgressBar
    private lateinit var javaProgressText: TextView
    private lateinit var installJavaButton: Button
    private var installingJava = false
    private var downloadingMinecraft = false
    private lateinit var minecraftDownloadButton: Button
    private lateinit var minecraftDownloadStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        setContentView(createHome())
    }

    private fun createHome(): View {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(dp(24), dp(34), dp(24), dp(28))
            setBackgroundColor(backgroundColor)
        }

        content.addView(label("MAILLAUNCHER", 13, accentColor, true))
        content.addView(space(30))
        content.addView(label("Minecraft,\ncomo antigamente.", 30, primaryText, true))
        content.addView(space(10))
        content.addView(label("A tua viagem começa na era Alpha.", 15, secondaryText))
        content.addView(space(20))

        val playButton = Button(this).apply {
            text = "▶  JOGAR"
            isAllCaps = false
            textSize = 17f
            setTextColor(primaryText)
            background = rounded(accentColor, 14)
            setOnClickListener {
                startActivity(android.content.Intent(this@MainActivity, GameActivity::class.java))
            }
        }
        content.addView(playButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(58)
        ))
        content.addView(space(24))

        val versionCard = card()
        versionCard.addView(label("PERFIL ATUAL", 11, secondaryText, true))
        versionCard.addView(space(14))
        versionCard.addView(label("MINECRAFT ALPHA", 21, primaryText, true))
        versionCard.addView(space(5))
        versionCard.addView(label("Versão selecionada", 14, secondaryText))
        content.addView(versionCard)
        content.addView(space(16))

        val runtimeCard = card()
        runtimeCard.addView(label("COMPONENTES DO JOGO", 11, secondaryText, true))
        runtimeCard.addView(space(14))
        runtimeCard.addView(label("Java Runtime 8", 18, primaryText, true))
        runtimeCard.addView(space(5))
        runtimeCard.addView(label("ARM64 • pacote de aproximadamente 27 MB", 13, secondaryText))
        runtimeCard.addView(space(12))

        val installed = RuntimeManager.isJava8Installed(this)
        javaStatus = label(
            if (installed) "INSTALADO" else "AINDA NÃO INSTALADO",
            12,
            if (installed) Color.rgb(105, 205, 145) else secondaryText,
            true
        )
        runtimeCard.addView(javaStatus)
        runtimeCard.addView(space(10))

        javaProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
        }
        runtimeCard.addView(
            javaProgress,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(6)
            )
        )
        javaProgressText = label("", 12, secondaryText).apply {
            visibility = View.GONE
        }
        runtimeCard.addView(space(6))
        runtimeCard.addView(javaProgressText)

        installJavaButton = Button(this).apply {
            text = if (installed) "JAVA 8 INSTALADO" else "BAIXAR E INSTALAR JAVA 8"
            isAllCaps = false
            textSize = 13f
            setTextColor(primaryText)
            background = rounded(accentColor, 12)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { installJava8() }
        }
        runtimeCard.addView(space(12))
        runtimeCard.addView(
            installJavaButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50)
            )
        )
        runtimeCard.addView(space(16))
        runtimeCard.addView(label("LWJGL 2  •  próximo componente", 13, secondaryText))
        runtimeCard.addView(space(6))
        runtimeCard.addView(label("OpenGL / áudio  •  integração por preparar", 13, secondaryText))
        content.addView(runtimeCard)
        content.addView(space(18))

        val versionsButton = Button(this).apply {
            text = "ESCOLHER VERSÃO"
            isAllCaps = false
            textSize = 14f
            setTextColor(primaryText)
            background = rounded(panelColor, 12)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setOnClickListener { showVersions() }
        }
        content.addView(
            versionsButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
        )

        content.addView(space(16))
        val downloadCard = card()
        downloadCard.addView(label("MINECRAFT ALPHA", 11, secondaryText, true))
        downloadCard.addView(space(10))
        downloadCard.addView(label("Cliente oficial • versão Alpha mais recente disponível", 14, primaryText))
        downloadCard.addView(space(10))
        minecraftDownloadStatus = label("Ainda não descarregado", 12, secondaryText)
        downloadCard.addView(minecraftDownloadStatus)
        downloadCard.addView(space(10))
        minecraftDownloadButton = Button(this).apply {
            text = "DESCARREGAR MINECRAFT ALPHA"
            isAllCaps = false
            textSize = 13f
            setTextColor(primaryText)
            background = rounded(accentColor, 12)
            setOnClickListener { downloadMinecraftAlpha() }
        }
        downloadCard.addView(minecraftDownloadButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(50)
        ))
        content.addView(downloadCard)

        content.addView(space(24))
        content.addView(label("MAILLAUNCHER  •  0.5.0", 12, secondaryText))

        return ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }
    }

    private fun downloadMinecraftAlpha() {
        if (downloadingMinecraft) return
        downloadingMinecraft = true
        minecraftDownloadButton.isEnabled = false
        minecraftDownloadButton.text = "A DESCARREGAR…"
        minecraftDownloadStatus.text = "A ligar aos servidores oficiais…"
        MinecraftVersionManager.downloadLatestAlpha(
            context = this,
            onProgress = { message ->
                runOnUiThread { minecraftDownloadStatus.text = message }
            },
            onComplete = { result ->
                downloadingMinecraft = false
                minecraftDownloadButton.isEnabled = true
                result.onSuccess { download ->
                    minecraftDownloadButton.text = "MINECRAFT ${download.versionId} DESCARREGADO"
                    minecraftDownloadStatus.text = "Cliente guardado na pasta privada do MailLauncher."
                    Toast.makeText(this, "Cliente Alpha descarregado e verificado!", Toast.LENGTH_LONG).show()
                }.onFailure { error ->
                    minecraftDownloadButton.text = "TENTAR NOVAMENTE"
                    minecraftDownloadStatus.text = error.message ?: "Não foi possível descarregar."
                    Toast.makeText(this, error.message ?: "Download falhou.", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    private fun installJava8() {
        if (installingJava) return
        if (!android.os.Build.SUPPORTED_ABIS.contains("arm64-v8a")) {
            Toast.makeText(this, "Este pacote Java está preparado para ARM64.", Toast.LENGTH_LONG).show()
            return
        }
        if (RuntimeManager.isJava8Installed(this)) {
            Toast.makeText(this, "Java 8 já está instalado.", Toast.LENGTH_SHORT).show()
            return
        }

        installingJava = true
        installJavaButton.isEnabled = false
        installJavaButton.text = "A INSTALAR…"
        javaProgress.visibility = View.VISIBLE
        javaProgress.isIndeterminate = true
        javaProgressText.visibility = View.VISIBLE
        javaStatus.text = "A PREPARAR INSTALAÇÃO"
        javaStatus.setTextColor(accentColor)

        RuntimeManager.installJava8(
            context = this,
            onProgress = { progress ->
                runOnUiThread {
                    javaProgressText.text = progress.message
                    if (progress.percent >= 0) {
                        javaProgress.isIndeterminate = false
                        javaProgress.progress = progress.percent
                    } else {
                        javaProgress.isIndeterminate = true
                    }
                }
            },
            onComplete = { result ->
                runOnUiThread {
                    installingJava = false
                    installJavaButton.isEnabled = true
                    javaProgress.isIndeterminate = false
                    javaProgress.visibility = View.GONE
                    javaProgressText.visibility = View.GONE

                    result.onSuccess {
                        javaStatus.text = "JAVA 8 INSTALADO • ARM64"
                        javaStatus.setTextColor(Color.rgb(105, 205, 145))
                        installJavaButton.text = "JAVA 8 INSTALADO"
                        Toast.makeText(this, "Java 8 instalado com sucesso!", Toast.LENGTH_LONG).show()
                    }.onFailure { error ->
                        javaStatus.text = "A INSTALAÇÃO FALHOU"
                        javaStatus.setTextColor(Color.rgb(235, 120, 120))
                        installJavaButton.text = "TENTAR NOVAMENTE"
                        Toast.makeText(
                            this,
                            error.message ?: "Não foi possível instalar o Java.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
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

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(18), dp(20), dp(18))
        background = rounded(panelColor, 18)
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
