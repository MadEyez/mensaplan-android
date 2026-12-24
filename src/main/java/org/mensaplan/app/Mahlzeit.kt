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
    private val dishesDark = listOf(Color(0xFFD96452), Color(0xFF3FA8DB), Color(0xFFDC8634))
    fun todayCard(dark: Boolean) = if (dark) Color(0xFF1D35AD) else blue
    fun accentOrange(dark: Boolean) = if (dark) Color(0xFFE58C38) else orange
    fun bookedBg(dark: Boolean) = if (dark) Color(0xFFA6DC4C) else booked
    fun dishColor(index: Int, dark: Boolean) = (if (dark) dishesDark else dishes).let { it[index.mod(it.size)] }
    fun ratingTint(rating: String, dark: Boolean, blueCard: Boolean) = when (rating) {
        "+" -> when {
            blueCard -> Color(0xFFFF8DA1)
            dark -> Color(0xFFFF6B81)
            else -> Color(0xFFD41E47)
        }
        "-" -> when {
            blueCard -> Color(0xFFCBB8F7)
            dark -> Color(0xFFB79EE8)
            else -> Color(0xFF7454A6)
        }
        else -> when {
            blueCard -> Color(0xFFD8E4FF)
            dark -> Color(0xFF93A6BC)
            else -> Color(0xFF607285)
        }
    }
    private val ink = Color(0xFF15202B)
    private val snow = Color(0xFFE8EEF5)
    val light = lightColorScheme(
        primary = blue, onPrimary = Color.White,
        primaryContainer = Color(0xFFDBE4FF), onPrimaryContainer = Color(0xFF0A1D66),
        secondary = Color(0xFF475B78), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0E7FF), onSecondaryContainer = ink,
        tertiary = Color(0xFF086347), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFC8F3E1), onTertiaryContainer = Color(0xFF043B2A),
        background = Color(0xFFF2F6FC), onBackground = ink,
        surface = Color.White, onSurface = ink,
        surfaceVariant = Color(0xFFE6EEF8), onSurfaceVariant = Color(0xFF4B5C70),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF6F9FE),
        surfaceContainer = Color(0xFFEDF3FB),
        surfaceContainerHigh = Color(0xFFE8F0FA),
        surfaceContainerHighest = Color(0xFFDCE6F4),
        outline = Color(0xFF6B7C93), outlineVariant = Color(0xFFD2DCEB),
        error = Color(0xFFC62839), onError = Color.White,
        errorContainer = Color(0xFFFFDAD9), onErrorContainer = Color(0xFF5C0A15)
    )
    val dark = darkColorScheme(
        primary = Color(0xFF9DB4FF), onPrimary = Color(0xFF0B2A55),
        primaryContainer = Color(0xFF1E3480), onPrimaryContainer = Color(0xFFDDE5FF),
        secondary = Color(0xFFADC2DD), onSecondary = Color(0xFF17273C),
        secondaryContainer = Color(0xFF243863), onSecondaryContainer = snow,
        tertiary = Color(0xFF85DCB9), onTertiary = Color(0xFF043B2A),
        tertiaryContainer = Color(0xFF0E4D38), onTertiaryContainer = Color(0xFFC8F3E1),
        background = Color(0xFF0F1722), onBackground = snow,
        surface = Color(0xFF1B2736), onSurface = snow,
        surfaceVariant = Color(0xFF233245), onSurfaceVariant = Color(0xFFA7B8CC),
        surfaceContainerLowest = Color(0xFF0B121B),
        surfaceContainerLow = Color(0xFF141E2B),
        surfaceContainer = Color(0xFF1B2736),
        surfaceContainerHigh = Color(0xFF223044),
        surfaceContainerHighest = Color(0xFF2B3B52),
        outline = Color(0xFF7D90A8), outlineVariant = Color(0xFF2E3F55),
        error = Color(0xFFFF8A8A), onError = Color(0xFF5C0A15),
        errorContainer = Color(0xFF7A1724), onErrorContainer = Color(0xFFFFDAD9)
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
