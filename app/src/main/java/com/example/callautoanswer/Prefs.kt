package com.example.callautoanswer

import android.content.Context

/** Stores the target number and the on/off switch. */
object Prefs {

    private const val FILE_NAME = "call_auto_answer_prefs"
    private const val KEY_NUMBER = "target_number"
    private const val KEY_ENABLED = "enabled"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun getTargetNumber(context: Context): String? =
        prefs(context).getString(KEY_NUMBER, null)?.takeIf { it.isNotBlank() }

    fun setTargetNumber(context: Context, number: String) {
        prefs(context).edit().putString(KEY_NUMBER, number).apply()
    }

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }
}

/** Compares phone numbers while ignoring spaces, dashes, brackets and country-code differences. */
object PhoneNumbers {

    fun digitsOnly(number: String): String = number.filter { it.isDigit() }

    /**
     * Two numbers match if their digits are equal, or if both have at least
     * 10 digits and their last 10 digits are equal (handles +91 vs 0 prefixes).
     */
    fun sameNumber(a: String, b: String): Boolean {
        val da = digitsOnly(a)
        val db = digitsOnly(b)
        if (da.isEmpty() || db.isEmpty()) return false
        if (da == db) return true
        if (da.length >= 10 && db.length >= 10) {
            return da.takeLast(10) == db.takeLast(10)
        }
        return false
    }

    fun isValid(number: String): Boolean = digitsOnly(number).length >= 7
}
