package com.example.smartbank.ui.cards

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputFilter
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.data.Session
import com.example.smartbank.util.toast
import org.json.JSONArray
import org.json.JSONObject

/** Local-only demo card wallet. Never accepts or stores a full PAN or CVV. */
class DemoCardsActivity : AppCompatActivity() {
    private lateinit var holderInput: EditText
    private lateinit var lastFourInput: EditText
    private lateinit var expiryInput: EditText
    private lateinit var brandInput: EditText
    private lateinit var list: LinearLayout
    private lateinit var prefsName: String
    private val bg = Color.rgb(7, 18, 47)
    private val panel = Color.rgb(18, 41, 94)
    private val muted = Color.rgb(169, 184, 217)
    private val accent = Color.rgb(41, 182, 246)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val email = Session.current(this)
        if (email.isNullOrBlank()) { finish(); return }
        prefsName = "smartbank_demo_cards_${email.lowercase().hashCode()}"
        window.statusBarColor = bg
        window.navigationBarColor = Color.rgb(3, 8, 24)
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        content.addView(TextView(this).apply {
            text = "My Cards"
            textSize = 28f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        })
        content.addView(TextView(this).apply {
            text = "DEMO MODE • Local test cards only"
            textSize = 12f
            setTextColor(Color.rgb(91, 224, 180))
            setPadding(0, dp(6), 0, dp(16))
        })
        content.addView(TextView(this).apply {
            text = "This screen stores display-only demo details on this device. Do not enter a real card number, expiry, or security code. No payment can be made from this screen."
            textSize = 14f
            setTextColor(muted)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(panel)
        })

        holderInput = field("Cardholder name")
        lastFourInput = field("Last 4 digits (test value only)").apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(4))
        }
        expiryInput = field("Expiry label (MM/YY, demo only)").apply {
            filters = arrayOf(InputFilter.LengthFilter(5))
        }
        brandInput = field("Card network (e.g. Visa)")
        content.addView(holderInput)
        content.addView(lastFourInput)
        content.addView(expiryInput)
        content.addView(brandInput)

        content.addView(Button(this).apply {
            text = "Save demo card"
            setTextColor(Color.WHITE); backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
            setOnClickListener { saveDemoCard() }
        }, matchWidth())
        content.addView(TextView(this).apply {
            text = "Saved on this device"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, dp(24), 0, dp(8))
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(list)

        setContentView(root)
        renderCards()
    }

    private fun field(hintText: String) = EditText(this).apply {
        hint = hintText
        textSize = 15f
        setSingleLine(true)
        setTextColor(Color.WHITE)
        setHintTextColor(muted)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        setBackgroundColor(panel)
        layoutParams = LinearWidthParams().apply { topMargin = dp(10) }
    }

    private fun saveDemoCard() {
        val holder = holderInput.text.toString().trim()
        val last4 = lastFourInput.text.toString().trim()
        val expiry = expiryInput.text.toString().trim()
        val brand = brandInput.text.toString().trim().ifBlank { "Demo card" }
        if (holder.isBlank() || !last4.matches(Regex("\\d{4}")) || expiry.isBlank()) {
            toast("Enter a name, exactly 4 test digits, and a demo expiry label")
            return
        }
        val cards = readCards()
        cards.put(JSONObject().apply {
            put("holder", holder)
            put("last4", last4)
            put("expiry", expiry)
            put("brand", brand)
            put("mode", "DEMO")
        })
        getSharedPreferences(prefsName, MODE_PRIVATE).edit().putString("cards", cards.toString()).apply()
        holderInput.text.clear(); lastFourInput.text.clear(); expiryInput.text.clear(); brandInput.text.clear()
        renderCards()
        toast("Demo card saved on this device")
    }

    private fun readCards(): JSONArray = try {
        JSONArray(getSharedPreferences(prefsName, MODE_PRIVATE).getString("cards", "[]"))
    } catch (_: Exception) { JSONArray() }

    private fun renderCards() {
        list.removeAllViews()
        val cards = readCards()
        if (cards.length() == 0) {
            list.addView(TextView(this).apply { text = "No demo cards saved yet."; setTextColor(muted) })
        }
        for (i in 0 until cards.length()) {
            val item = cards.optJSONObject(i) ?: continue
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                setBackgroundColor(panel)
                layoutParams = LinearWidthParams().apply { bottomMargin = dp(10) }
            }
            card.addView(TextView(this).apply {
                text = "${item.optString("brand")} •••• ${item.optString("last4")}"
                textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            })
            card.addView(TextView(this).apply {
                text = "${item.optString("holder")}    ${item.optString("expiry")}    DEMO"
                textSize = 13f; setTextColor(muted)
            })
            card.addView(Button(this).apply {
                text = "Remove"
                setTextColor(Color.WHITE); backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(190, 55, 70))
                setOnClickListener {
                    val updated = readCards()
                    if (i in 0 until updated.length()) updated.remove(i)
                    getSharedPreferences(prefsName, MODE_PRIVATE).edit().putString("cards", updated.toString()).apply()
                    renderCards()
                }
            })
            list.addView(card)
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun matchWidth() = LinearWidthParams().apply { topMargin = dp(12) }
    private inner class LinearWidthParams : LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
