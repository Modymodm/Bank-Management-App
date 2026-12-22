package com.example.smartbank.ui.certificates

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.R
import com.example.smartbank.domain.CertificateCalculator
import com.example.smartbank.util.applySystemBarsPadding
import com.example.smartbank.util.hideKeyboard
import com.example.smartbank.util.setupTopBar

/** Savings certificate calculator: pick a plan, enter an amount, see interest and maturity value. */
class CertificatesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_certificates)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()
        setupTopBar("Savings Certificates")

        val spinner = findViewById<Spinner>(R.id.certificateSpinner)
        val amountInput = findViewById<EditText>(R.id.amountInput)

        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, CertificateCalculator.PLANS.map { it.label }
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        findViewById<View>(R.id.calculateButton).setOnClickListener {
            hideKeyboard()
            val amount = amountInput.text.toString().trim().toDoubleOrNull()
            if (amount == null || amount <= 0) {
                amountInput.error = "Enter a valid amount"
                return@setOnClickListener
            }
            val result = CertificateCalculator.calculate(amount, CertificateCalculator.PLANS[spinner.selectedItemPosition])
            findViewById<TextView>(R.id.interestResult).text = "Total Interest: %.2f EGP".format(result.interest)
            findViewById<TextView>(R.id.maturityResult).text = "Maturity Amount: %.2f EGP".format(result.maturity)
            findViewById<TextView>(R.id.roiResult).text = "ROI: %.2f%%".format(result.roiPercent)
        }
    }
}
