package com.example.smartbank.ui.balance

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.R
import com.example.smartbank.util.applySystemBarsPadding
import com.example.smartbank.util.setupTopBar

/** Hosts [BalanceFragment] (total balance + quick actions). */
class BalanceActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_balance)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()
        setupTopBar("My Account")
    }
}
