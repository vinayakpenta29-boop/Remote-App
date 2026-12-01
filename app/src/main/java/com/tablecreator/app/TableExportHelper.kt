package com.tablecreator.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

internal fun MainActivity.showExportMenu(anchor: View) {
    val popup = PopupMenu(this, anchor)
    popup.menu.add(0, 1, 0, "Open Print")
    popup.menu.add(0, 2, 1, "Download Print Table")
    popup.setOnMenuItemClickListener { item ->
        when (item.itemId) {
            1 -> {
                openPrintPreviewA4Landscape()
                true
            }
            2 -> {
                downloadPrintTableA4Landscape()
                true
            }
            else -> false
        }
    }
    popup.show()
}

internal fun MainActivity.drawTableFittedOnA4Landscape(
    canvas: Canvas,
    pageWidthPts: Int,
    pageHeightPts: Int
) {
    val sideMarginPts = 1.0f * MainActivity.PT_PER_CM   // Exact 1 cm left and 1 cm right margin
    val topBottomMarginPts = 0.6f * MainActivity.PT_PER_CM

    val availW = (pageWidthPts - sideMarginPts * 2f).coerceAtLeast(1f)
    val availH = (pageHeightPts - topBottomMarginPts * 2f).coerceAtLeast(1f)

    val contentW = tableView.getContentWidthPx().coerceAtLeast(1f)
    val contentH = tableView.getContentHeightPx().coerceAtLeast(1f)

    val scaleX = availW / contentW
    val scaleY = availH / contentH

    canvas.drawColor(Color.WHITE)
    canvas.save()
    canvas.translate(sideMarginPts, topBottomMarginPts)
    canvas.scale(scaleX, scaleY)

    tableView.isExporting = true
    tableView.draw(canvas)
    tableView.isExporting = false

    canvas.restore()
}

internal fun MainActivity.downloadPrintTableA4Landscape() {
    val pdfDocument = PdfDocument()
    try {
        val pageInfo = PdfDocument.PageInfo.Builder(
            MainActivity.A4_LANDSCAPE_WIDTH_PT,
            MainActivity.A4_LANDSCAPE_HEIGHT_PT,
            1
        ).create()
        val page = pdfDocument.startPage(pageInfo)

        drawTableFittedOnA4Landscape(
            page.canvas,
            MainActivity.A4_LANDSCAPE_WIDTH_PT,
            MainActivity.A4_LANDSCAPE_HEIGHT_PT
        )

        pdfDocument.finishPage(page)

        val floorSlug = workspace.activeFloor.floorName
            .replace(Regex("[^a-zA-Z0-9\\u0900-\\u097F_-]"), "_")
            .ifBlank { "Floor" }
        val safeTitle = tableView.document.mainTitle
            .replace(Regex("[^a-zA-Z0-9\\u0900-\\u097F_-]"), "_")
            .ifBlank { "Print_Table" }
        val fileName = "${safeTitle}_${floorSlug}_A4_${System.currentTimeMillis()}.pdf"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            uri?.let {
                contentResolver.openOutputStream(it)?.use { out ->
                    pdfDocument.writeTo(out)
                }
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, fileName)
            FileOutputStream(file).use { out ->
                pdfDocument.writeTo(out)
            }
        }

        Toast.makeText(
            this,
            "Downloaded ${workspace.activeFloor.floorName} PDF: Downloads/$fileName",
            Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        Toast.makeText(this, "Download error: ${e.message}", Toast.LENGTH_LONG).show()
    } finally {
        tableView.isExporting = false
        tableView.invalidate()
        pdfDocument.close()
    }
}

internal fun MainActivity.openPrintPreviewA4Landscape() {
    val printManager = getSystemService(Context.PRINT_SERVICE) as? PrintManager
    if (printManager == null) {
        Toast.makeText(this, "Print service not available", Toast.LENGTH_SHORT).show()
        return
    }

    val floorLabel = workspace.activeFloor.floorName
    val jobName = "${tableView.document.mainTitle.ifBlank { "Table" }}_${floorLabel}_A4_Landscape"
    val attributes = PrintAttributes.Builder()
        .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
        .setResolution(PrintAttributes.Resolution("a4_300dpi", "A4 300 DPI", 300, 300))
        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
        .build()

    val adapter = object : PrintDocumentAdapter() {
        private var pageWidthPts = MainActivity.A4_LANDSCAPE_WIDTH_PT
        private var pageHeightPts = MainActivity.A4_LANDSCAPE_HEIGHT_PT

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            val mediaSize = newAttributes.mediaSize ?: PrintAttributes.MediaSize.ISO_A4.asLandscape()
            pageWidthPts = (mediaSize.widthMils * 72f / 1000f).toInt().coerceAtLeast(1)
            pageHeightPts = (mediaSize.heightMils * 72f / 1000f).toInt().coerceAtLeast(1)

            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }

            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()

            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val pdfDocument = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPts, pageHeightPts, 1).create()
                val page = pdfDocument.startPage(pageInfo)

                drawTableFittedOnA4Landscape(page.canvas, pageWidthPts, pageHeightPts)

                pdfDocument.finishPage(page)

                pdfDocument.writeTo(FileOutputStream(destination.fileDescriptor))
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            } finally {
                tableView.isExporting = false
                tableView.invalidate()
                pdfDocument.close()
            }
        }
    }

    printManager.print(jobName, adapter, attributes)
}
