
package com.example.mytask

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val certificateNames = arrayOf(
        "1 Year Certificate - 20%",
        "3 Years Certificate - 18%",
        "5 Years Certificate - 16%"
    )

    private val rates = doubleArrayOf(20.0, 18.0, 16.0)
    private val durations = intArrayOf(1, 3, 5)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val certificateSpinner =
            findViewById<Spinner>(R.id.certificateSpinner)

        val amountInput =
            findViewById<EditText>(R.id.amountInput)

        val calculateButton =
            findViewById<Button>(R.id.calculateButton)

        val interestResult =
            findViewById<TextView>(R.id.interestResult)

        val maturityResult =
            findViewById<TextView>(R.id.maturityResult)

        val roiResult =
            findViewById<TextView>(R.id.roiResult)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            certificateNames
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        certificateSpinner.adapter = adapter

        calculateButton.setOnClickListener {

            val amountText = amountInput.text.toString().trim()

            if (amountText.isEmpty()) {
                amountInput.error = "Enter an amount"
                return@setOnClickListener
            }

            val amount = amountText.toDoubleOrNull()

            if (amount == null || amount <= 0) {
                amountInput.error = "Enter a valid amount"
                return@setOnClickListener
            }

            val selectedIndex = certificateSpinner.selectedItemPosition

            val rate = rates[selectedIndex]
            val years = durations[selectedIndex]

            val interest = amount * (rate / 100) * years
            val maturity = amount + interest
            val roi = (interest / amount) * 100

            interestResult.text =
                "Total Interest: %.2f EGP".format(interest)

            maturityResult.text =
                "Maturity Amount: %.2f EGP".format(maturity)

            roiResult.text =
                "ROI: %.2f%%".format(roi)
        }
    }
}
