package br.com.diabodetector

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/** Teclado local: o texto nunca sai do dispositivo. */
class DetectorKeyboardService : InputMethodService() {
    private val handler = Handler(Looper.getMainLooper())
    private var popup: View? = null
    private var shifted = false
    private var symbols = false
    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }

    override fun onCreateInputView(): View = buildKeyboard()

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        shifted = false
        symbols = attribute?.inputType?.and(EditorInfo.TYPE_MASK_CLASS) == EditorInfo.TYPE_CLASS_NUMBER
    }

    private fun buildKeyboard(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(7), dp(5), dp(8))
            setBackgroundColor(Color.rgb(224, 228, 234))
        }
        val rows = if (!symbols) listOf("qwertyuiop", "asdfghjklç", "zxcvbnm")
                   else listOf("1234567890", "@#\$%&-*+()", "_\"':;!?/\\")

        rows.forEachIndexed { index, chars ->
            val row = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                orientation = LinearLayout.HORIZONTAL
            }
            if (index == 2) row.addView(makeKey(if (symbols) "=\\<" else "⇧", KEY_FUNCTION, 1f) {
                if (symbols) symbols = false else shifted = !shifted
                refreshKeyboard()
            })
            chars.forEach { ch ->
                val label = if (!symbols && shifted) ch.toString().uppercase(Locale.ROOT) else ch.toString()
                row.addView(makeKey(label, Color.WHITE, 1f) { commitKey(label) })
            }
            if (index == 2) row.addView(makeKey("⌫", KEY_FUNCTION, 1.25f) {
                currentInputConnection?.deleteSurroundingText(1, 0)
            })
            root.addView(row)
        }

        val bottom = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }
        bottom.addView(makeKey(if (symbols) "ABC" else "?123", KEY_FUNCTION, 1.25f) {
            symbols = !symbols
            refreshKeyboard()
        })
        bottom.addView(makeKey(",", Color.WHITE, .8f) { commitKey(",") })
        bottom.addView(makeKey("Português · espaço", Color.WHITE, 4.2f) { commitKey(" ") })
        bottom.addView(makeKey(".", Color.WHITE, .8f) { commitKey(".") })
        bottom.addView(makeKey("↵", KEY_FUNCTION, 1.1f) { commitKey("\n") })
        root.addView(bottom)
        return root
    }

    private fun refreshKeyboard() {
        // Recria o teclado para atualizar maiúsculas e página de símbolos.
        setInputView(buildKeyboard())
    }

    private fun commitKey(value: String) {
        val connection = currentInputConnection ?: return
        connection.commitText(value, 1)
        // Verifica após cada tecla: o aviso aparece assim que o “o” de diabo é digitado.
        detectWordAtCursor()
        if (shifted && value.length == 1 && value[0].isLetter()) {
            shifted = false
            refreshKeyboard()
        }
    }

    private fun detectWordAtCursor() {
        if (!prefs.getBoolean("enabled", true) || !Settings.canDrawOverlays(this)) return
        val info = currentInputEditorInfo ?: return
        val inputClass = info.inputType and EditorInfo.TYPE_MASK_CLASS
        val variation = info.inputType and EditorInfo.TYPE_MASK_VARIATION
        val isPassword = variation == EditorInfo.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == EditorInfo.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == EditorInfo.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            (inputClass == EditorInfo.TYPE_CLASS_NUMBER && variation == EditorInfo.TYPE_NUMBER_VARIATION_PASSWORD)
        if (isPassword) return

        val before = currentInputConnection?.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (Regex("(?i)(?:^|[^\\p{L}])diabo$").containsMatchIn(before)) showWord()
    }

    private fun showWord() {
        val manager = getSystemService(WINDOW_SERVICE) as WindowManager
        popup?.let { try { manager.removeView(it) } catch (_: Exception) {} }
        val view = TextView(this).apply {
            text = "PINTO"
            textSize = 36f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(30), dp(20), dp(30), dp(20))
            background = GradientDrawable().apply {
                setColor(0xff20242b.toInt())
                cornerRadius = dp(20).toFloat()
            }
            elevation = dp(14).toFloat()
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        try {
            manager.addView(view, params)
            popup = view
            handler.removeCallbacksAndMessages(null)
            handler.postDelayed({
                try { manager.removeView(view) } catch (_: Exception) {}
                if (popup === view) popup = null
            }, 3000L)
        } catch (_: Exception) { popup = null }
    }

    private fun makeKey(label: String, color: Int, weight: Float, action: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = if (label.length > 3) 10.5f else 17f
        setTextColor(0xff27313e.toInt())
        background = GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(7).toFloat()
        }
        minWidth = 0
        minimumWidth = 0
        minHeight = dp(43)
        minimumHeight = dp(43)
        setPadding(dp(1), 0, dp(1), 0)
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(0, dp(45), weight).apply {
            setMargins(dp(2), dp(2), dp(2), dp(2))
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onFinishInput() {
        super.onFinishInput()
        removePopup()
    }

    override fun onDestroy() {
        removePopup()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun removePopup() {
        popup?.let {
            try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
            catch (_: Exception) {}
        }
        popup = null
    }

    companion object {
        private val KEY_FUNCTION = 0xffc5cdd7.toInt()
    }
}
