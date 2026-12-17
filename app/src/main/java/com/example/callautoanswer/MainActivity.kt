package com.example.callautoanswer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var numberInput: EditText
    private lateinit var addButton: Button
    private lateinit var numbersList: ListView
    private lateinit var enableSwitch: SwitchCompat
    private lateinit var permissionButton: Button
    private lateinit var statusText: TextView
    private lateinit var adapter: ArrayAdapter<String>

    private val requiredPermissions = arrayOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.ANSWER_PHONE_CALLS
    )

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            if (!results.values.all { it }) {
                Toast.makeText(this, R.string.permissions_denied, Toast.LENGTH_LONG).show()
            }
            refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        numberInput = findViewById(R.id.numberInput)
        addButton = findViewById(R.id.addButton)
        numbersList = findViewById(R.id.numbersList)
        enableSwitch = findViewById(R.id.enableSwitch)
        permissionButton = findViewById(R.id.permissionButton)
        statusText = findViewById(R.id.statusText)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, ArrayList<String>())
        numbersList.adapter = adapter
        numbersList.setOnItemClickListener { _, _, position, _ ->
            val number = adapter.getItem(position) ?: return@setOnItemClickListener
            confirmRemove(number)
        }

        addButton.setOnClickListener { addNumber() }

        permissionButton.setOnClickListener {
            permissionLauncher.launch(requiredPermissions)
        }

        enableSwitch.isChecked = Prefs.isEnabled(this)
        enableSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (Prefs.getTargetNumbers(this).isEmpty()) {
                    Toast.makeText(this, R.string.save_number_first, Toast.LENGTH_SHORT).show()
                    enableSwitch.isChecked = false
                    return@setOnCheckedChangeListener
                }
                if (!hasAllPermissions()) {
                    permissionLauncher.launch(requiredPermissions)
                }
            }
            Prefs.setEnabled(this, isChecked)
            refresh()
        }

        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun addNumber() {
        val number = numberInput.text.toString().trim()
        if (!PhoneNumbers.isValid(number)) {
            Toast.makeText(this, R.string.invalid_number, Toast.LENGTH_SHORT).show()
            return
        }
        if (Prefs.getTargetNumbers(this).any { PhoneNumbers.sameNumber(it, number) }) {
            Toast.makeText(this, R.string.number_exists, Toast.LENGTH_SHORT).show()
            return
        }
        Prefs.addTargetNumber(this, number)
        numberInput.text.clear()
        Toast.makeText(this, R.string.number_saved, Toast.LENGTH_SHORT).show()
        refresh()
    }

    private fun confirmRemove(number: String) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.confirm_remove, number))
            .setPositiveButton(R.string.remove) { _, _ ->
                Prefs.removeTargetNumber(this, number)
                refresh()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun hasAllPermissions(): Boolean =
        requiredPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

    private fun refresh() {
        val numbers = Prefs.getTargetNumbers(this)
        adapter.clear()
        adapter.addAll(numbers)
        adapter.notifyDataSetChanged()

        val permsOk = hasAllPermissions()
        permissionButton.visibility = if (permsOk) View.GONE else View.VISIBLE

        val lines = mutableListOf<String>()
        lines += if (numbers.isEmpty()) {
            getString(R.string.status_no_target)
        } else {
            getString(R.string.status_count, numbers.size)
        }
        lines += if (Prefs.isEnabled(this)) {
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
