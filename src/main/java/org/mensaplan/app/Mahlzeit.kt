package org.mensaplan.app

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

internal object Mahlzeit {
    val blue = Color(0xFF2340D9)
    val orange = Color(0xFFFF9F43)
    val onOrange = Color(0xFF2B1700)
    val booked = Color(0xFFB8F05A)
    val onBooked = Color(0xFF17240A)
    val dishes = listOf(Color(0xFFFF7A62), Color(0xFF5CC8FF), orange)
    private val ink = Color(0xFF15202B)
    private val snow = Color(0xFFE8EEF5)
    val light = lightColorScheme(
        primary = blue, onPrimary = Color.White, surface = Color.White,
        background = Color(0xFFF2F6FC), onBackground = ink, onSurface = ink,
        secondaryContainer = Color(0xFFE0E7FF), onSecondaryContainer = ink,
        tertiary = Color(0xFF086347)
    )
    val dark = darkColorScheme(
        primary = Color(0xFF9DB4FF), onPrimary = Color(0xFF0B2A55),
        background = Color(0xFF0F1722), surface = Color(0xFF1B2736),
        onBackground = snow, onSurface = snow,
        secondaryContainer = Color(0xFF243863), onSecondaryContainer = snow,
        tertiary = Color(0xFF85DCB9)
    )
}

internal val todayBadge = GenericShape { size, _ ->
    val radius = size.minDimension / 2
    val step = Math.PI.toFloat() / 6
    moveTo(radius, 0f)
    repeat(12) {
        val angle = it * step
        val middle = angle + step / 2
        quadraticTo(
            radius * (1 + .83f * sin(middle)), radius * (1 - .83f * cos(middle)),
            radius * (1 + sin(angle + step)), radius * (1 - cos(angle + step))
        )
    }
    close()
}
