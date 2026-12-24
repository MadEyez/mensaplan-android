package org.mensaplan.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint

// A software canvas lets the shadow follow the illustration's alpha, including in RemoteViews.
internal fun Context.dishArtwork(drawable: Int, pixels: Int): Bitmap {
    val size = pixels.coerceIn(32, 320)
    val pad = (size * .075f).toInt()
    val dish = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    requireNotNull(getDrawable(drawable)).apply {
        setBounds(pad, pad, size - pad, size - pad)
        draw(Canvas(dish))
    }
    val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xB8132034.toInt()
        maskFilter = BlurMaskFilter(size * .048f, BlurMaskFilter.Blur.NORMAL)
    }
    Canvas(result).apply {
        drawBitmap(dish.extractAlpha(), 0f, size * .036f, shadow)
        drawBitmap(dish, 0f, 0f, null)
    }
    return result
}
