package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.create
import platform.Foundation.writeToFile

private const val EvidenceDirectoryVariable = "UI_TEST_EVIDENCE_DIR"

@OptIn(
    ExperimentalForeignApi::class,
    BetaInteropApi::class,
)
actual fun saveScreenshot(
    image: ImageBitmap,
    fileName: String,
) {
    val directory = NSProcessInfo.processInfo.environment[EvidenceDirectoryVariable] as? String
        ?: (NSTemporaryDirectory() + "test-evidence")
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = directory,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    val png = Image.makeFromBitmap(bitmap = image.asSkiaBitmap()).encodeToData(format = EncodedImageFormat.PNG)
        ?: error("Could not encode $fileName as PNG")
    val bytes = png.bytes
    val path = "$directory/$fileName.png"
    val written = bytes.usePinned { pinned ->
        NSData.create(
            bytes = pinned.addressOf(index = 0),
            length = bytes.size.toULong(),
        ).writeToFile(
            path = path,
            atomically = true,
        )
    }
    check(written) { "Could not write $path" }
}
