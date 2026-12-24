package com.glassdock

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

internal object FloatingRoot {
    fun glassBackground(radius: Float = 28f) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.argb(238, 35, 55, 82), Color.argb(205, 15, 24, 42), Color.argb(225, 55, 75, 105))
    ).apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setStroke(1, Color.argb(150, 205, 235, 255))
    }
    fun label(context: Context, value: String, size: Float = 14f) = TextView(context).apply {
        text = value; textSize = size; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(14, 10, 14, 10)
    }
    fun button(context: Context, value: String, action: () -> Unit) = label(context, value).apply {
        background = GradientDrawable().apply { cornerRadius = 18f; setColor(Color.argb(65, 210, 235, 255)); setStroke(1, Color.argb(120, 210, 235, 255)) }
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }
    fun horizontal(context: Context) = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
}