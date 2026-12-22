package com.example.smartbank.util

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.smartbank.R

fun Context.toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

/** Trimmed text of an EditText. */
fun EditText.clean(): String = text.toString().trim()

fun Activity.hideKeyboard() {
    currentFocus?.let {
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(it.windowToken, 0)
    }
}

/** Keeps content clear of the status bar, navigation bar and keyboard (edge-to-edge screens). */
fun View.applySystemBarsPadding() {
    val left = paddingLeft
    val top = paddingTop
    val right = paddingRight
    val bottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom)
        insets
    }
}

/** Sets the title and back button of the shared top bar (layout/view_top_bar.xml). */
fun AppCompatActivity.setupTopBar(title: String) {
    findViewById<TextView>(R.id.topTitle).text = title
    findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
}
