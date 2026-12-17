package com.example.callautoanswer

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat

class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        // Only act when a call is ringing
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        if (state != TelephonyManager.EXTRA_STATE_RINGING) return

        if (!Prefs.isEnabled(context)) return

        val target = Prefs.getTargetNumber(context) ?: return

        // Android 9+ only provides the number when READ_CALL_LOG is granted
        val incoming = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
        if (incoming.isNullOrBlank()) {
            Log.d(TAG, "Incoming number not available (hidden or permission missing)")
            return
        }

        if (!PhoneNumbers.sameNumber(incoming, target)) {
            Log.d(TAG, "Ringing number does not match target, ignoring")
            return
        }

        Log.i(TAG, "Call from target number, answering")
        answerCall(context)
    }

    @SuppressLint("MissingPermission")
    private fun answerCall(context: Context) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            Log.w(TAG, "ANSWER_PHONE_CALLS not granted, cannot answer")
            return
        }

        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        if (telecom == null) {
            Log.w(TAG, "TelecomManager unavailable")
            return
        }

        try {
            telecom.acceptRingingCall()
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to accept call", e)
        }
    }

    companion object {
        private const val TAG = "CallReceiver"
    }
}
