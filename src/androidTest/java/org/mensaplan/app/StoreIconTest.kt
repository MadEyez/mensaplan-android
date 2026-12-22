package org.mensaplan.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import java.io.File

/** Render a launcher preview. The supplied store artwork is maintained separately. */
class StoreIconTest {
    @Test fun renderLauncherPreview() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(context.getColor(R.color.launcher_background))
        requireNotNull(context.getDrawable(R.drawable.lunch)).apply {
            setBounds(-163, -163, 675, 675)
            draw(canvas)
        }
        File(context.cacheDir, "launcher-preview.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
