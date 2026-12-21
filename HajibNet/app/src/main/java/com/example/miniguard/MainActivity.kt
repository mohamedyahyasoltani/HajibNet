package com.example.miniguard

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.net.VpnService
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("rules", MODE_PRIVATE) }
    private lateinit var toggle: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        val systemDark = resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val dark = prefs.getBoolean("dark", systemDark)
        setTheme(
            if (dark) android.R.style.Theme_DeviceDefault
            else android.R.style.Theme_DeviceDefault_Light
        )
        super.onCreate(savedInstanceState)
        val apps = packageManager.getInstalledApplications(0)
            .filter {
                it.packageName != packageName && packageManager.checkPermission(
                    Manifest.permission.INTERNET, it.packageName
                ) == PackageManager.PERMISSION_GRANTED
            }
            .map { it.loadLabel(packageManager).toString() to it.packageName }
            .sortedBy { it.first.lowercase() }

        toggle = Switch(this).apply {
            text = "Firewall (tick apps to block)"
            setPadding(32, 32, 32, 32)
        }
        var shown = apps
        val icons = HashMap<String, Drawable>()
        fun blocked() = prefs.getStringSet("blocked", emptySet()).orEmpty()

        val adapter = object : BaseAdapter() {
            override fun getCount() = shown.size
            override fun getItem(position: Int) = shown[position]
            override fun getItemId(position: Int) = position.toLong()

            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView as? CheckedTextView ?: layoutInflater.inflate(
                    android.R.layout.simple_list_item_multiple_choice, parent, false
                ) as CheckedTextView
                val (label, pkg) = shown[position]
                val icon = icons.getOrPut(pkg) { packageManager.getApplicationIcon(pkg) }
                val size = (40 * resources.displayMetrics.density).toInt()
                icon.setBounds(0, 0, size, size)
                row.setCompoundDrawablesRelative(icon, null, null, null)
                row.compoundDrawablePadding = size / 3
                row.text = "$label\n$pkg"
                row.isChecked = pkg in blocked()
                return row
            }
        }

        val list = ListView(this)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, i, _ ->
            val set = blocked().toMutableSet()
            val pkg = shown[i].second
            if (!set.remove(pkg)) set.add(pkg)
            prefs.edit().putStringSet("blocked", set).apply()
            adapter.notifyDataSetChanged()
            if (toggle.isChecked) apply()
        }

        val search = EditText(this).apply {
            hint = "Search apps"
            isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val q = s.toString().trim()
                    shown = apps.filter {
                        it.first.contains(q, true) || it.second.contains(q, true)
                    }
                    adapter.notifyDataSetChanged()
                }
            })
        }

        val themeButton = Button(this).apply {
            text = if (dark) "Light theme" else "Dark theme"
            setOnClickListener {
                prefs.edit().putBoolean("dark", !dark).apply()
                recreate()
            }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            addView(toggle)
            addView(themeButton)
            addView(search)
            addView(list)
        })

        toggle.isChecked = prefs.getBoolean("on", false)
        toggle.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("on", on).apply()
            if (!on) apply() else {
                val ask = VpnService.prepare(this)
                if (ask != null) startActivityForResult(ask, 1) else apply()
            }
        }
        if (toggle.isChecked && VpnService.prepare(this) == null) apply()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode == RESULT_OK) apply() else toggle.isChecked = false
    }

    private fun apply() {
        startService(Intent(this, BlockerService::class.java))
    }
}
