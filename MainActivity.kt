package com.vapex.os

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val purple = Color.rgb(166, 107, 255)
    private lateinit var appList: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        render()
    }

    private fun render() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 18, 32, 22)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(5,5,12), Color.rgb(24,12,42), Color.BLACK))
        }
        setContentView(page)

        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(text("♛  Vapex OS", 28f, Color.WHITE, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(text("ANDROID TV  •  0.2", 13f, 0xFFBEB2D2.toInt(), true))
        page.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(26, 18, 26, 18)
            background = glass(28, Color.argb(48, 150, 90, 255), Color.argb(105,255,255,255))
        }
        hero.addView(text("Твой телевизор. Твои правила.", 29f, Color.WHITE, true))
        hero.addView(text("Премиальный интерфейс Vapex OS", 16f, 0xFFD4C9E8.toInt(), false))
        page.addView(hero, LinearLayout.LayoutParams(-1, 125).apply { topMargin = 20 })

        page.addView(text("БЫСТРЫЙ ЗАПУСК", 14f, 0xFFC9A9FF.toInt(), true).apply {
            setPadding(2, 22, 0, 10)
        })
        val quick = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val shortcuts = listOf("YouTube" to "▶", "Кинопоиск" to "К", "Музыка" to "♫", "Все приложения" to "▦")
        shortcuts.forEach { (name, symbol) ->
            quick.addView(card(symbol, name) { launchByName(name) },
                LinearLayout.LayoutParams(0, 94, 1f).apply { marginEnd = 10 })
        }
        page.addView(quick)

        page.addView(text("УСТАНОВЛЕННЫЕ ПРИЛОЖЕНИЯ", 14f, 0xFFC9A9FF.toInt(), true).apply {
            setPadding(2, 22, 0, 10)
        })
        val scroll = ScrollView(this)
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(appList)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        refreshApps()

        page.addView(text("Стрелки — перемещение   •   OK — запуск   •   Vapex OS 0.2",
            12f, 0xFF81788F.toInt(), false).apply { setPadding(2, 10, 0, 0) })
    }

    private fun refreshApps() {
        appList.removeAllViews()
        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        val found = LinkedHashMap<String, ResolveInfo>()
        intents.forEach { intent ->
            packageManager.queryIntentActivities(intent, 0).forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (pkg != packageName) found[pkg] = info
            }
        }
        if (found.isEmpty()) {
            appList.addView(text("Не удалось получить список приложений на этом устройстве.",
                15f, Color.LTGRAY, false))
            return
        }
        found.values.sortedBy { it.loadLabel(packageManager).toString().lowercase() }.forEach { info ->
            val title = info.loadLabel(packageManager).toString()
            val pkg = info.activityInfo.packageName
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(14, 8, 14, 8)
                background = glass(16, Color.argb(30,255,255,255), Color.argb(65,255,255,255))
                isFocusable = true
                isFocusableInTouchMode = true
                setOnFocusChangeListener { v, focused ->
                    v.background = if (focused) glass(16, Color.argb(95,130,65,240),
                        Color.argb(220,205,170,255)) else glass(16,
                        Color.argb(30,255,255,255), Color.argb(65,255,255,255))
                }
                setOnClickListener { launchPackage(pkg) }
            }
            val icon = info.loadIcon(packageManager)
            val iconView = android.widget.ImageView(this).apply {
                setImageDrawable(icon)
                layoutParams = LinearLayout.LayoutParams(42,42).apply { marginEnd = 14 }
            }
            row.addView(iconView)
            row.addView(text(title, 17f, Color.WHITE, true), LinearLayout.LayoutParams(0,-2,1f))
            row.addView(text("ОТКРЫТЬ  ›", 11f, 0xFFD2B9FF.toInt(), true))
            appList.addView(row, LinearLayout.LayoutParams(-1, 64).apply { bottomMargin = 8 })
        }
        appList.getChildAt(0)?.requestFocus()
    }

    private fun launchByName(name: String) {
        val target = when(name) {
            "YouTube" -> listOf("com.google.android.youtube.tv", "com.google.android.youtube")
            "Кинопоиск" -> listOf("ru.kinopoisk")
            "Музыка" -> listOf("ru.yandex.music")
            else -> emptyList()
        }
        for (pkg in target) if (launchPackage(pkg, false)) return
        if (name == "Все приложения") refreshApps()
        else Toast.makeText(this, "Не найдено установленное приложение $name. Ищи его ниже в списке.",
            Toast.LENGTH_LONG).show()
    }

    private fun launchPackage(pkg: String, showError: Boolean = true): Boolean {
        val intent = packageManager.getLeanbackLaunchIntentForPackage(pkg)
            ?: packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            return try { startActivity(intent); true } catch (_: Exception) { false }
        }
        if (showError) Toast.makeText(this, "Не удалось открыть приложение", Toast.LENGTH_SHORT).show()
        return false
    }

    private fun card(symbol: String, title: String, action: () -> Unit): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            background = glass(20, Color.argb(40,255,255,255), Color.argb(85,255,255,255))
            addView(text(symbol, 27f, Color.WHITE, true))
            addView(text(title, 13f, Color.WHITE, true))
            setOnFocusChangeListener { v, f ->
                v.background = if (f) glass(20, Color.argb(100,130,65,240),
                    Color.argb(220,205,170,255)) else glass(20,
                    Color.argb(40,255,255,255), Color.argb(85,255,255,255))
            }
            setOnClickListener { action() }
        }

    private fun text(s: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun glass(radius: Int, fill: Int, stroke: Int) = GradientDrawable().apply {
        cornerRadius = radius.toFloat(); setColor(fill); setStroke(2, stroke)
    }
}
