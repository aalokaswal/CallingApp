package com.example.callautoanswer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var numberInput: EditText
    private lateinit var saveButton: Button
    private lateinit var enableSwitch: SwitchCompat
    private lateinit var permissionButton: Button
    private lateinit var statusText: TextView

    private val requiredPermissions = arrayOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.ANSWER_PHONE_CALLS
    )

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val allGranted = results.values.all { it }
            if (!allGranted) {
                Toast.makeText(this, R.string.permissions_denied, Toast.LENGTH_LONG).show()
            }
            updateStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        numberInput = findViewById(R.id.numberInput)
        saveButton = findViewById(R.id.saveButton)
        enableSwitch = findViewById(R.id.enableSwitch)
        permissionButton = findViewById(R.id.permissionButton)
        statusText = findViewById(R.id.statusText)

        numberInput.setText(Prefs.getTargetNumber(this).orEmpty())

        saveButton.setOnClickListener { saveNumber() }

        permissionButton.setOnClickListener {
            permissionLauncher.launch(requiredPermissions)
        }

        enableSwitch.isChecked = Prefs.isEnabled(this)
        enableSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (Prefs.getTargetNumber(this) == null) {
                    Toast.makeText(this, R.string.save_number_first, Toast.LENGTH_SHORT).show()
                    enableSwitch.isChecked = false
                    return@setOnCheckedChangeListener
                }
                if (!hasAllPermissions()) {
                    permissionLauncher.launch(requiredPermissions)
                }
            }
            Prefs.setEnabled(this, isChecked)
            updateStatus()
        }

        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun saveNumber() {
        val number = numberInput.text.toString().trim()
        if (!PhoneNumbers.isValid(number)) {
            Toast.makeText(this, R.string.invalid_number, Toast.LENGTH_SHORT).show()
            return
        }
        Prefs.setTargetNumber(this, number)
        Toast.makeText(this, R.string.number_saved, Toast.LENGTH_SHORT).show()
        updateStatus()
    }

    private fun hasAllPermissions(): Boolean =
        requiredPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

    private fun updateStatus() {
        val number = Prefs.getTargetNumber(this)
        val enabled = Prefs.isEnabled(this)
        val permsOk = hasAllPermissions()

        permissionButton.visibility = if (permsOk) android.view.View.GONE else android.view.View.VISIBLE

        val lines = mutableListOf<String>()
        lines += if (number != null) {
            getString(R.string.status_target, number)
        } else {
            getString(R.string.status_no_target)
        }
        lines += if (enabled) {
            getString(R.string.status_enabled)
        } else {
            getString(R.string.status_disabled)
        }
        lines += if (permsOk) {
            getString(R.string.status_perms_ok)
        } else {
            getString(R.string.status_perms_missing)
        }
        statusText.text = lines.joinToString("\n")
    }
}
