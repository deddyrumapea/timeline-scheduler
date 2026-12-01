package com.deddyrumapea.scheduler.presentation.uitest

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

private const val EvidenceDirectoryName = "test-evidence"
private const val PngQuality = 100

actual fun saveScreenshot(
    image: ImageBitmap,
    fileName: String,
) {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val directory = context.getExternalFilesDir(EvidenceDirectoryName) ?: error("No external files directory")
    File(
        directory,
        "$fileName.png",
    ).outputStream().use { stream ->
        image.asAndroidBitmap().compress(
            Bitmap.CompressFormat.PNG,
            PngQuality,
            stream,
        )
    }
}
