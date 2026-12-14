package com.weekstep.ui

import android.content.Context
import android.graphics.*
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.weekstep.R
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class AdaptiveIconTest {
    @Test fun launcherHasForegroundBackgroundAndThemedLayer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val icon = context.packageManager.getApplicationIcon(context.packageName)
        assertTrue(icon is AdaptiveIconDrawable)
        icon as AdaptiveIconDrawable
        assertNotNull(icon.background); assertNotNull(icon.foreground)
        if (Build.VERSION.SDK_INT >= 33) assertNotNull(icon.monochrome)
        for (size in listOf(48, 192)) {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            icon.setBounds(0, 0, size, size); icon.draw(Canvas(bitmap))
            File(context.getExternalFilesDir(null), "launcher-$size.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        for (round in listOf(true, false)) {
            val preview=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888)
            val output=Canvas(preview)
            val mask=Path().apply { if(round) addCircle(96f,96f,96f,Path.Direction.CW) else addRoundRect(0f,0f,192f,192f,40f,40f,Path.Direction.CW) }
            output.clipPath(mask); output.drawColor(Color.rgb(11,17,25))
            icon.foreground.setBounds(-48,-48,240,240); icon.foreground.draw(output)
            File(context.getExternalFilesDir(null),"launcher-${if(round) "circle" else "rounded"}.png").outputStream().use { preview.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        val themed = context.getDrawable(R.drawable.ic_launcher_monochrome)!!
        val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap); canvas.drawColor(Color.rgb(30, 33, 39))
        themed.setBounds(-48, -48, 240, 240); themed.draw(canvas)
        File(context.getExternalFilesDir(null), "launcher-monochrome.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
