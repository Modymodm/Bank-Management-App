package com.example.smartbank.ui.assistant

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.google.firebase.Firebase
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.ai
import kotlinx.coroutines.launch

/** AI help chat. It never performs transfers or sends account secrets to the model. */
class BankAssistantActivity : AppCompatActivity() {
    private lateinit var chatBox: LinearLayout
    private lateinit var send: Button
    private lateinit var input: EditText
    private val history = StringBuilder()
    private val navy = Color.rgb(7, 18, 47)
    private val panel = Color.rgb(18, 41, 94)
    private val muted = Color.rgb(169, 184, 217)
    private val accent = Color.rgb(41, 182, 246)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Session.current(this).isNullOrBlank()) { finish(); return }
        window.statusBarColor = navy
        window.navigationBarColor = Color.rgb(3, 8, 24)
        window.decorView.systemUiVisibility = 0
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(18), dp(16), dp(12)); setBackgroundColor(navy) }
        root.addView(TextView(this).apply { text = "SmartBank AI Assistant"; textSize = 24f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        root.addView(TextView(this).apply { text = "Ask about budgeting, savings concepts, or how to use this demo app. The assistant cannot move money."; textSize = 13f; setTextColor(muted); setPadding(0, dp(6), 0, dp(12)) })
        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(navy) }
        chatBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(4), 0, dp(8)) }
        scroll.addView(chatBox)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, 0) }
        input = EditText(this).apply {
            hint = "Write your question…"; maxLines = 3; minHeight = dp(50)
            setTextColor(Color.WHITE); setHintTextColor(muted)
            setPadding(dp(12), dp(8), dp(12), dp(8)); setBackgroundColor(panel)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) { sendPrompt(); true } else false
            }
        }
        row.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        send = Button(this).apply { text = "Send"; isAllCaps = false; setTextColor(Color.WHITE); backgroundTintList = android.content.res.ColorStateList.valueOf(accent); setOnClickListener { sendPrompt() } }
        row.addView(send, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(50)))
        root.addView(row)
        setContentView(root)
        addBubble("Hello! I'm your SmartBank demo assistant. I can explain the app's features and general money concepts. Please don't share passwords, card numbers, or private account details.", false)
    }

    private fun sendPrompt() {
        val question = input.text.toString().trim()
        if (question.isBlank()) return
        input.text.clear()
        addBubble(question, true)
        history.append("\nUser: ").append(question.take(1200))
        send.isEnabled = false
        send.text = "…"
        lifecycleScope.launch {
            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI(), useLimitedUseAppCheckTokens = true).generativeModel("gemini-3.5-flash-lite")
                val safeContext = "You are SmartBank's helpful educational assistant for a DEMO banking app. Answer in the user's language, preferably Egyptian Arabic when Arabic is used. Explain app navigation, budgeting, savings, loans and financial concepts in general terms. This is not a real bank and all balances, rates, cards and transactions in this app are simulated. Never claim to execute transfers, payments, account changes, approvals, or financial transactions. Never ask for passwords, full card numbers, CVV, OTPs, or sensitive personal data. Do not give personalized investment or lending decisions. If asked to move money, say that you cannot do that and direct the user to the clearly labeled demo transfer screen. Keep answers concise.\nConversation so far:${history}"
                val response = model.generateContent(safeContext)
                val answer = response.text?.takeIf { it.isNotBlank() } ?: "I couldn't generate a response. Please try again."
                history.append("\nAssistant: ").append(answer.take(3000))
                addBubble(answer, false)
            } catch (e: Exception) {
                addBubble("مش قادر أوصل لخدمة الذكاء الاصطناعي حاليًا. تأكد من اتصال الإنترنت وإعداد Firebase AI Logic وApp Check، ثم جرّب تاني. التفاصيل: ${e.localizedMessage ?: "connection error"}", false)
            } finally {
                send.isEnabled = true
                send.text = "Send"
            }
        }
    }

    private fun addBubble(text: String, user: Boolean) {
        val bubble = TextView(this).apply {
            this.text = text; textSize = 15f; setTextColor(Color.WHITE)
            setPadding(dp(13), dp(11), dp(13), dp(11)); setBackgroundColor(if (user) Color.rgb(25,75,130) else panel)
        }
        val params = LinearLayout.LayoutParams((resources.displayMetrics.widthPixels * .84f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        params.gravity = if (user) Gravity.END else Gravity.START
        params.bottomMargin = dp(9)
        chatBox.addView(bubble, params)
        chatBox.post { (chatBox.parent as? ScrollView)?.fullScroll(ScrollView.FOCUS_DOWN) }
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
