package com.example.smartbank.ui.loan

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.R
import com.example.smartbank.domain.LoanCalculator
import com.example.smartbank.domain.LoanResult
import com.example.smartbank.util.applySystemBarsPadding
import com.example.smartbank.util.hideKeyboard
import java.util.Locale

/** Loan Calculator screen: reads the inputs, validates them and shows the result. */
class LoanCalculatorActivity : AppCompatActivity() {

    private lateinit var etAmount: EditText
    private lateinit var etRate: EditText
    private lateinit var etMonths: EditText
    private lateinit var tvError: TextView
    private lateinit var resultCard: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_loan_calculator)
        findViewById<View>(R.id.loanRoot).applySystemBarsPadding()

        etAmount = findViewById(R.id.etAmount)
        etRate = findViewById(R.id.etRate)
        etMonths = findViewById(R.id.etMonths)
        tvError = findViewById(R.id.tvError)
        resultCard = findViewById(R.id.resultCard)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnCalculate).setOnClickListener { onCalculate() }
    }

    private fun onCalculate() {
        hideKeyboard()

        val amount = etAmount.text.toString().toDoubleOrNull()
        val rate = etRate.text.toString().toDoubleOrNull()
        val months = etMonths.text.toString().toIntOrNull()

        when {
            amount == null || amount <= 0 -> showError("Enter a loan amount greater than 0")
            rate == null || rate < 0 || rate > 100 -> showError("Enter an interest rate between 0 and 100")
            months == null || months < 1 || months > 360 -> showError("Enter a duration between 1 and 360 months")
            else -> showResult(LoanCalculator.calculate(amount, rate, months))
        }
    }

    private fun showResult(result: LoanResult) {
        tvError.visibility = View.GONE
        findViewById<TextView>(R.id.tvMonthly).text = formatEgp(result.monthlyPayment)
        findViewById<TextView>(R.id.tvTotal).text = formatEgp(result.totalPayment)
        findViewById<TextView>(R.id.tvInterest).text = formatEgp(result.totalInterest)
        resultCard.visibility = View.VISIBLE
    }

    private fun showError(message: String) {
        resultCard.visibility = View.GONE
        tvError.text = message
        tvError.visibility = View.VISIBLE
    }

    private fun formatEgp(value: Double) = String.format(Locale.US, "%,.2f EGP", value)
}
