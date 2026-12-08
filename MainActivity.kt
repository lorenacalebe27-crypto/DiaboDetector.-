package br.com.diabodetector

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Switch
import android.widget.Button
import android.widget.Toast
import android.widget.ScrollView

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(245, 246, 248)
        window.navigationBarColor = Color.rgb(245, 246, 248)
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(34), dp(24), dp(24))
            setBackgroundColor(Color.rgb(245, 246, 248))
        }
        val title = TextView(this).apply {
            text = "Diabo Detector"
            textSize = 27f
            setTextColor(Color.rgb(28, 34, 43))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val subtitle = TextView(this).apply {
            text = "Uma brincadeira discreta para suas conversas."
            textSize = 14f
            setTextColor(Color.rgb(105, 114, 126))
            setPadding(0, dp(7), 0, dp(24))
        }
        root.addView(title)
        root.addView(subtitle)

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = rounded(Color.WHITE, dp(18))
        }
        val toggleRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val toggleText = TextView(this).apply {
            text = "Detector ligado"
            textSize = 16f
            setTextColor(Color.rgb(34, 41, 51))
            typeface = Typeface.DEFAULT_BOLD
        }
        val toggle = Switch(this).apply {
            isChecked = prefs.getBoolean("enabled", true)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("enabled", checked).apply() }
        }
        toggleRow.addView(toggleText, LinearLayout.LayoutParams(0, -2, 1f))
        toggleRow.addView(toggle)
        panel.addView(toggleRow)
        val note = TextView(this).apply {
            text = "Quando você digitar a palavra isolada “diabo” e inserir um espaço, PINTO aparece por 3 segundos."
            textSize = 13f
            setTextColor(Color.rgb(105, 114, 126))
            setPadding(0, dp(10), 0, 0)
        }
        panel.addView(note)
        root.addView(panel)

        val spacer = TextView(this).apply { height = dp(22) }
        root.addView(spacer)
        root.addView(actionButton("1. Permitir exibição sobre outros apps") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else Toast.makeText(this, "Permissão já concedida.", Toast.LENGTH_SHORT).show()
        })
        root.addView(actionButton("2. Ativar o teclado Diabo Detector") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        root.addView(actionButton("3. Escolher o teclado") {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        })
        val footer = TextView(this).apply {
            text = "O texto digitado é verificado no próprio aparelho. O app não salva nem envia suas mensagens. Para detectar a palavra, use o teclado Diabo Detector."
            textSize = 12f
            setTextColor(Color.rgb(125, 133, 144))
            setPadding(0, dp(22), 0, 0)
        }
        root.addView(footer)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(245, 246, 248))
            addView(root)
        }
        setContentView(scroll)
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        setTextColor(Color.rgb(42, 54, 70))
        background = rounded(Color.WHITE, dp(12))
        setPadding(dp(8), dp(8), dp(8), dp(8))
        setOnClickListener { action() }
        val p = LinearLayout.LayoutParams(-1, dp(54)); p.bottomMargin = dp(10)
        layoutParams = p
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius.toFloat()
        setStroke(dp(1), Color.rgb(229, 232, 237))
    }
}
