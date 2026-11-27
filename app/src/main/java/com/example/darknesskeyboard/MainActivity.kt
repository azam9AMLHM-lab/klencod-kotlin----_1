package com.example.darknesskeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

data class AutoSlot(
    val index: Int,
    val text: String,
    val enabled: Boolean
)

class AutoSlotsStore(context: Context) {
    private val prefs = context.getSharedPreferences("dark_keyboard_70_slots", Context.MODE_PRIVATE)

    fun getAllSlots(): List<AutoSlot> {
        return (1..70).map { i ->
            AutoSlot(
                index = i,
                text = prefs.getString("slot_text_$i", "") ?: "",
                enabled = prefs.getBoolean("slot_enabled_$i", false)
            )
        }
    }

    fun saveSlot(index: Int, text: String, enabled: Boolean) {
        prefs.edit()
            .putString("slot_text_$index", text)
            .putBoolean("slot_enabled_$index", enabled)
            .apply()
    }

    fun getEnabledTexts(): List<String> {
        return getAllSlots()
            .filter { it.enabled && it.text.isNotBlank() }
            .map { it.text }
    }
}

class MainActivity : Activity() {

    private lateinit var store: AutoSlotsStore

    private fun cardBg(colorHex: String, strokeHex: String = "#27272A"): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = 20f
            setColor(Color.parseColor(colorHex))
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = AutoSlotsStore(this)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#060608"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 36, 24, 70)
        }
        scroll.addView(container)
        setContentView(scroll)

        val title = TextView(this).apply {
            text = "كيبورد الظلام التام — 70 خانة"
            textSize = 21f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 10)
        }

        val subtitle = TextView(this).apply {
            text = "احفظ نصوصك وفعّل الخانات، ثم فعّل الكيبورد من إعدادات الجوال"
            textSize = 13f
            setTextColor(Color.parseColor("#A1A1AA"))
            setPadding(0, 0, 0, 24)
        }

        container.addView(title)
        container.addView(subtitle)

        store.getAllSlots().forEach { slot ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBg("#111116")
                setPadding(22, 22, 22, 22)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 18)
                }
            }

            val label = TextView(this).apply {
                text = "خانة ${slot.index} • ${if (slot.enabled) "مفعلة" else "معطلة"}"
                textSize = 14f
                setTextColor(if (slot.enabled) Color.parseColor("#4ADE80") else Color.parseColor("#A1A1AA"))
                setPadding(0, 0, 0, 10)
            }

            val input = EditText(this).apply {
                setText(slot.text)
                hint = "اكتب النص الجاهز هنا..."
                setHintTextColor(Color.parseColor("#71717A"))
                setTextColor(Color.WHITE)
                textSize = 15f
                background = cardBg("#191922", "#3F3F46")
                setPadding(18, 16, 18, 16)
            }

            val buttonsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 14, 0, 0)
            }

            val btnEnable = Button(this).apply {
                text = "تفعيل"
                setTextColor(Color.WHITE)
                background = cardBg("#15803D", "#22C55E")
                layoutParams = LinearLayout.LayoutParams(0, 104, 1f).apply {
                    setMargins(0, 0, 10, 0)
                }
                setOnClickListener {
                    store.saveSlot(slot.index, input.text.toString(), true)
                    label.text = "خانة ${slot.index} • مفعلة"
                    label.setTextColor(Color.parseColor("#4ADE80"))
                    Toast.makeText(this@MainActivity, "تم تفعيل خانة ${slot.index}", Toast.LENGTH_SHORT).show()
                }
            }

            val btnDisable = Button(this).apply {
                text = "إلغاء التفعيل"
                setTextColor(Color.WHITE)
                background = cardBg("#27272A", "#52525B")
                layoutParams = LinearLayout.LayoutParams(0, 104, 1f).apply {
                    setMargins(10, 0, 0, 0)
                }
                setOnClickListener {
                    store.saveSlot(slot.index, input.text.toString(), false)
                    label.text = "خانة ${slot.index} • معطلة"
                    label.setTextColor(Color.parseColor("#A1A1AA"))
                    Toast.makeText(this@MainActivity, "تم إلغاء تفعيل خانة ${slot.index}", Toast.LENGTH_SHORT).show()
                }
            }

            buttonsRow.addView(btnEnable)
            buttonsRow.addView(btnDisable)

            card.addView(label)
            card.addView(input)
            card.addView(buttonsRow)
            container.addView(card)
        }
    }
}

class DarkKeyboardService : InputMethodService() {

    private lateinit var store: AutoSlotsStore
    private lateinit var keyPreview: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var isAutoRunning = false

    override fun onCreate() {
        super.onCreate()
        store = AutoSlotsStore(this)
    }

    private fun keyBg(normalHex: String, strokeHex: String = "#27272A"): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = 18f
            setColor(Color.parseColor(normalHex))
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050507"))
            setPadding(10, 10, 10, 14)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2, 0, 2, 10)
        }

        keyPreview = TextView(this).apply {
            text = "الظلام"
            textSize = 16f
            setTextColor(Color.WHITE)
            background = keyBg("#14141A", "#3F3F46")
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, 94, 1.15f).apply {
                setMargins(3, 0, 3, 0)
            }
        }

        val btnAuto = Button(this).apply {
            text = "أوتو"
            textSize = 13f
            setTextColor(Color.WHITE)
            background = keyBg("#27272A", "#52525B")
            layoutParams = LinearLayout.LayoutParams(0, 94, 0.85f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                val intent = Intent(this@DarkKeyboardService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }
        }

        val btnRun = Button(this).apply {
            text = "تشغيل"
            textSize = 13f
            setTextColor(Color.WHITE)
            background = keyBg("#15803D", "#22C55E")
            layoutParams = LinearLayout.LayoutParams(0, 94, 0.95f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                runEnabledSlots()
            }
        }

        val btnStop = Button(this).apply {
            text = "إيقاف"
            textSize = 13f
            setTextColor(Color.WHITE)
            background = keyBg("#991B1B", "#EF4444")
            layoutParams = LinearLayout.LayoutParams(0, 94, 0.85f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                isAutoRunning = false
                handler.removeCallbacksAndMessages(null)
                keyPreview.text = "توقف"
                keyPreview.background = keyBg("#14141A", "#3F3F46")
            }
        }

        topBar.addView(keyPreview)
        topBar.addView(btnAuto)
        topBar.addView(btnRun)
        topBar.addView(btnStop)
        root.addView(topBar)

        val rows = listOf(
            listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "د"),
            listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"),
            listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ")
        )

        rows.forEach { rowChars ->
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 4, 0, 4)
                }
            }

            rowChars.forEach { ch ->
                val keyBtn = Button(this).apply {
                    text = ch
                    textSize = 18f
                    setTextColor(Color.WHITE)
                    background = keyBg("#14141A")
                    layoutParams = LinearLayout.LayoutParams(0, 126, 1f).apply {
                        setMargins(3, 0, 3, 0)
                    }
                    setOnTouchListener { v, event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                v.background = keyBg("#2563EB", "#60A5FA")
                                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                showKeyPress(ch)
                                currentInputConnection?.commitText(ch, 1)
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                v.background = keyBg("#14141A")
                            }
                        }
                        true
                    }
                }
                rowLayout.addView(keyBtn)
            }
            root.addView(rowLayout)
        }

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 6, 0, 0)
            }
        }

        val clearAllBtn = Button(this).apply {
            text = "مسح الكل"
            textSize = 12f
            setTextColor(Color.WHITE)
            background = keyBg("#1F2937", "#374151")
            layoutParams = LinearLayout.LayoutParams(0, 122, 1.15f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                showKeyPress("مسح")
                currentInputConnection?.deleteSurroundingText(5000, 5000)
            }
        }

        val spaceBtn = Button(this).apply {
            text = "مسافة"
            setTextColor(Color.WHITE)
            background = keyBg("#181822")
            layoutParams = LinearLayout.LayoutParams(0, 122, 2.3f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.background = keyBg("#2563EB", "#60A5FA")
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        showKeyPress("␣")
                        currentInputConnection?.commitText(" ", 1)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.background = keyBg("#181822")
                    }
                }
                true
            }
        }

        val enterBtn = Button(this).apply {
            text = "↵"
            textSize = 18f
            setTextColor(Color.WHITE)
            background = keyBg("#1E293B")
            layoutParams = LinearLayout.LayoutParams(0, 122, 0.85f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.background = keyBg("#2563EB", "#60A5FA")
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        showKeyPress("↵")
                        currentInputConnection?.commitText("\n", 1)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.background = keyBg("#1E293B")
                    }
                }
                true
            }
        }

        val delBtn = Button(this).apply {
            text = "⌫"
            textSize = 18f
            setTextColor(Color.WHITE)
            background = keyBg("#27272A")
            layoutParams = LinearLayout.LayoutParams(0, 122, 0.9f).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.background = keyBg("#991B1B", "#EF4444")
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        showKeyPress("⌫")
                        currentInputConnection?.deleteSurroundingText(1, 0)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.background = keyBg("#27272A")
                    }
                }
                true
            }
        }

        bottomRow.addView(clearAllBtn)
        bottomRow.addView(spaceBtn)
        bottomRow.addView(enterBtn)
        bottomRow.addView(delBtn)
        root.addView(bottomRow)

        return root
    }

    private fun showKeyPress(label: String) {
        keyPreview.text = label
        keyPreview.background = keyBg("#2563EB", "#60A5FA")
        handler.postDelayed({
            if (!isAutoRunning) {
                keyPreview.background = keyBg("#14141A", "#3F3F46")
            }
        }, 110)
    }

    private fun runEnabledSlots() {
        val ic: InputConnection = currentInputConnection ?: return
        val enabledList = store.getEnabledTexts()
        if (enabledList.isEmpty()) {
            keyPreview.text = "فارغ"
            return
        }

        isAutoRunning = true
        var delayMs = 0L

        enabledList.forEach { phrase ->
            phrase.forEach { ch ->
                val strChar = ch.toString()
                handler.postDelayed({
                    if (!isAutoRunning) return@postDelayed
                    keyPreview.text = strChar
                    keyPreview.background = keyBg("#2563EB", "#60A5FA")
                    currentInputConnection?.commitText(strChar, 1) ?: ic.commitText(strChar, 1)
                }, delayMs)
                delayMs += 15L
            }
            handler.postDelayed({
                if (!isAutoRunning) return@postDelayed
                currentInputConnection?.commitText(" ", 1) ?: ic.commitText(" ", 1)
            }, delayMs)
            delayMs += 20L
        }

        handler.postDelayed({
            isAutoRunning = false
            keyPreview.text = "تم"
            keyPreview.background = keyBg("#14141A", "#3F3F46")
        }, delayMs + 25L)
    }
}