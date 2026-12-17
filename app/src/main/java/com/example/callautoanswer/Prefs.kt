package com.example.callautoanswer

import android.content.Context

/** Stores the target numbers and the on/off switch. */
object Prefs {

    private const val FILE_NAME = "call_auto_answer_prefs"
    private const val KEY_NUMBERS = "target_numbers"
    private const val KEY_OLD_NUMBER = "target_number"
    private const val KEY_ENABLED = "enabled"
    private const val SEPARATOR = "\n"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun getTargetNumbers(context: Context): List<String> {
        val p = prefs(context)
        val raw = p.getString(KEY_NUMBERS, null)
        if (raw != null) {
            return raw.split(SEPARATOR).filter { it.isNotBlank() }
        }
        // Migrate the single number saved by the earlier version
        val old = p.getString(KEY_OLD_NUMBER, null)?.takeIf { it.isNotBlank() }
        return if (old != null) listOf(old) else emptyList()
    }

    fun addTargetNumber(context: Context, number: String) {
        val current = getTargetNumbers(context)
        if (current.any { PhoneNumbers.sameNumber(it, number) }) return
        saveNumbers(context, current + number)
    }

    fun removeTargetNumber(context: Context, number: String) {
        saveNumbers(context, getTargetNumbers(context).filterNot { it == number })
    }

    private fun saveNumbers(context: Context, numbers: List<String>) {
        prefs(context).edit()
            .putString(KEY_NUMBERS, numbers.joinToString(SEPARATOR))
            .remove(KEY_OLD_NUMBER)
            .apply()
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
