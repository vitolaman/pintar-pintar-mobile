package com.getmobilestack.kmp.pintar.certificate

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.FileOutputStream
import java.io.IOException

/** Opens the system print dialog on one landscape A4 page, where "Save as PDF" stores the certificate, as on the web. */
@Composable
actual fun rememberCertificatePrinter(): ((image: ImageBitmap, documentName: String) -> Unit)? {
    val context = LocalContext.current
    return remember(context) {
        { image, name ->
            val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
            manager.print(name, BitmapPrintAdapter(context, softwareCopy(image.asAndroidBitmap()), name), attributes)
        }
    }
}

// A captured layer may be a hardware bitmap, which the PDF canvas (software rendering) cannot draw.
private fun softwareCopy(bitmap: Bitmap): Bitmap =
    if (android.os.Build.VERSION.SDK_INT >= 26 && bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap

private class BitmapPrintAdapter(private val context: Context, private val bitmap: Bitmap, private val name: String) : PrintDocumentAdapter() {
    private var attributes: PrintAttributes? = null

    override fun onLayout(old: PrintAttributes?, new: PrintAttributes, cancel: CancellationSignal, callback: LayoutResultCallback, extras: Bundle?) {
        if (cancel.isCanceled) { callback.onLayoutCancelled(); return }
        attributes = new
        val info = PrintDocumentInfo.Builder("$name.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO).setPageCount(1).build()
        callback.onLayoutFinished(info, new != old)
    }

    override fun onWrite(pages: Array<out PageRange>, destination: ParcelFileDescriptor, cancel: CancellationSignal, callback: WriteResultCallback) {
        val document = PrintedPdfDocument(context, attributes ?: return callback.onWriteFailed(null))
        try {
            val page = document.startPage(0)
            val area = page.info.contentRect
            val scale = minOf(area.width().toFloat() / bitmap.width, area.height().toFloat() / bitmap.height)
            val width = bitmap.width * scale
            val height = bitmap.height * scale
            val left = area.left + (area.width() - width) / 2
            val top = area.top + (area.height() - height) / 2
            page.canvas.drawBitmap(bitmap, null, RectF(left, top, left + width, top + height), Paint(Paint.FILTER_BITMAP_FLAG))
            document.finishPage(page)
            if (cancel.isCanceled) { callback.onWriteCancelled(); return }
            FileOutputStream(destination.fileDescriptor).use { document.writeTo(it) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (error: IOException) {
            callback.onWriteFailed(error.message)
        } finally {
            document.close()
        }
    }
}
