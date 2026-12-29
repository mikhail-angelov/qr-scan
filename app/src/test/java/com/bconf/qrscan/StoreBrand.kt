package com.bconf.qrscan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import java.io.File

// Draw store exports directly from the adaptive launcher foreground.
internal fun renderBrand(context: Context, dir: File, locale: String) {
    val mark = requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground))
    val blue = context.getColor(R.color.ic_launcher_background)
    val mint = Color.rgb(121, 245, 212)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun export(name: String, width: Int, height: Int, alpha: Boolean, draw: Canvas.() -> Unit) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setHasAlpha(alpha)
        Canvas(bitmap).draw()
        File(dir, "$name.png").outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }

    export("icon", 512, 512, true) {
        drawColor(blue)
        mark.setBounds(-112, -112, 624, 624)
        mark.draw(this)
    }

    export("featureGraphic", 1024, 500, false) {
        paint.shader = LinearGradient(
            0f, 0f, 1024f, 500f, Color.rgb(11, 16, 32), Color.rgb(32, 54, 117), Shader.TileMode.CLAMP,
        )
        drawPaint(paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.argb(42, 140, 158, 255)
        for (r in 154..378 step 56) drawCircle(758f, 250f, r.toFloat(), paint)
        paint.style = Paint.Style.FILL
        paint.color = blue
        drawRoundRect(648f, 140f, 868f, 360f, 56f, 56f, paint)
        mark.setBounds(604, 96, 912, 404)
        mark.draw(this)
        paint.color = Color.WHITE
        paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        paint.textSize = 94f
        drawText("QR Scan", 108f, 246f, paint)
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        paint.color = mint
        paint.textSize = 37f
        val tagline = if (locale == "ru-RU") "Сканируйте офлайн" else "Scan offline"
        check(paint.measureText(tagline) <= 460f)
        drawText(tagline, 112f, 320f, paint)
    }
}
