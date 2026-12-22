package com.example.smartbank.data

import android.content.Context

/** Remembers which user is logged in. "Remember me" keeps it across app restarts. */
object Session {
    private const val PREFS = "session"
    private const val KEY_EMAIL = "email"

    @Volatile
    private var inMemory: String? = null

    fun start(context: Context, email: String, remember: Boolean) {
        inMemory = email
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (remember) editor.putString(KEY_EMAIL, email) else editor.remove(KEY_EMAIL)
        editor.apply()
    }

    fun current(context: Context): String? =
        inMemory ?: context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_EMAIL, null)

    fun clear(context: Context) {
        inMemory = null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
