package com.glassdock
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
internal object FloatingRoot {
    fun glassBackground(radius: Float = 28f) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(Color.argb(225, 22, 34, 54))
        setStroke(1, Color.argb(115, 190, 225, 255))
    }
    fun label(context: Context, value: String, size: Float = 14f) = TextView(context).apply {
        text = value; textSize = size; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(14, 10, 14, 10)
    }
    fun button(context: Context, value: String, action: () -> Unit) = label(context, value).apply {
        background = GradientDrawable().apply { cornerRadius = 18f; setColor(Color.argb(55, 210, 235, 255)); setStroke(1, Color.argb(90, 210, 235, 255)) }
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }
    fun horizontal(context: Context) = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
}
