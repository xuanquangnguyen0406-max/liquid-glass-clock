package com.liquidglass.clock

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.app.WallpaperManager
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class SettingsActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private val swatchDrawables = mutableListOf<GradientDrawable>()
    private val swatchColors = intArrayOf(
        0xFF7DD3FC.toInt(), // xanh bang
        0xFFA78BFA.toInt(), // tim
        0xFFF472B6.toInt(), // hong
        0xFF34D399.toInt(), // xanh la
        0xFFFBBF24.toInt(), // vang
        0xFFF87171.toInt(), // do
        0xFFFFFFFF.toInt()  // trang
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = getSharedPreferences(Prefs.FILE, MODE_PRIVATE)
        val cfg = Prefs.load(prefs)

        findViewById<Button>(R.id.btnSetWallpaper).setOnClickListener {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, GlassClockWallpaperService::class.java)
            )
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnPickImage).setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(intent, REQ_PICK)
        }

        findViewById<Button>(R.id.btnDefaultImage).setOnClickListener {
            prefs.edit().remove(Prefs.KEY_URI).apply()
            updateImageStatus()
        }

        buildSwatches(cfg.accent)

        val rg = findViewById<RadioGroup>(R.id.rgPosition)
        rg.check(
            when (cfg.position) {
                0 -> R.id.rbTop
                2 -> R.id.rbBottom
                else -> R.id.rbCenter
            }
        )
        rg.setOnCheckedChangeListener { _, id ->
            val pos = when (id) {
                R.id.rbTop -> 0
                R.id.rbBottom -> 2
                else -> 1
            }
            prefs.edit().putInt(Prefs.KEY_POSITION, pos).apply()
        }

        val seek = findViewById<SeekBar>(R.id.seekBlur)
        val blurValue = findViewById<TextView>(R.id.tvBlurValue)
        seek.progress = cfg.blur
        blurValue.text = getString(R.string.blur_value, cfg.blur)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                blurValue.text = getString(R.string.blur_value, progress)
            }

            override fun onStartTrackingTouch(sb: SeekBar) {}

            override fun onStopTrackingTouch(sb: SeekBar) {
                prefs.edit().putInt(Prefs.KEY_BLUR, sb.progress).apply()
            }
        })

        val swHour24 = findViewById<Switch>(R.id.swHour24)
        swHour24.isChecked = cfg.hour24
        swHour24.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean(Prefs.KEY_HOUR24, checked).apply()
        }

        val swShowDate = findViewById<Switch>(R.id.swShowDate)
        swShowDate.isChecked = cfg.showDate
        swShowDate.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean(Prefs.KEY_SHOW_DATE, checked).apply()
        }

        updateImageStatus()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
                // Mot so may khong cho persist; van dung duoc trong phien nay
            }
            prefs.edit().putString(Prefs.KEY_URI, uri.toString()).apply()
            updateImageStatus()
        }
    }

    private fun buildSwatches(selected: Int) {
        val row = findViewById<LinearLayout>(R.id.swatchRow)
        row.removeAllViews()
        swatchDrawables.clear()
        val size = dp(40)
        val margin = dp(6)
        for (color in swatchColors) {
            val d = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
            swatchDrawables.add(d)
            val v = View(this).apply {
                background = d
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = margin
                }
                setOnClickListener {
                    prefs.edit().putInt(Prefs.KEY_ACCENT, color).apply()
                    refreshSwatchSelection()
                }
            }
            row.addView(v)
        }
        refreshSwatchSelection()
    }

    private fun refreshSwatchSelection() {
        val selected = prefs.getInt(Prefs.KEY_ACCENT, Prefs.DEFAULT_ACCENT)
        swatchColors.forEachIndexed { i, color ->
            swatchDrawables[i].setStroke(
                if (color == selected) dp(3) else 0,
                0xFFFFFFFF.toInt()
            )
        }
    }

    private fun updateImageStatus() {
        val tv = findViewById<TextView>(R.id.tvImageStatus)
        tv.text = if (prefs.getString(Prefs.KEY_URI, null) != null) {
            getString(R.string.image_status_custom)
        } else {
            getString(R.string.image_status_default)
        }
    }

    private fun dp(v: Int): Int = (resources.displayMetrics.density * v).toInt()

    companion object {
        private const val REQ_PICK = 1001
    }
}
