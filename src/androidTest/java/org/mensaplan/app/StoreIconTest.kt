package org.mensaplan.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import java.io.File

/** Render the same vector and background as the adaptive launcher icon. */
class StoreIconTest {
    @Test fun renderStoreIcon() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(context.getColor(R.color.launcher_background))
        requireNotNull(context.getDrawable(R.drawable.lunch)).apply {
            setBounds(-52, -52, 564, 564)
            draw(canvas)
        }
        File(context.cacheDir, "store-icon.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
