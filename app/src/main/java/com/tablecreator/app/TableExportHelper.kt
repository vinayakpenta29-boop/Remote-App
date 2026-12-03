package com.tablecreator.app

import android.content.ContentValues
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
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
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

internal fun MainActivity.showBackupRestoreDialog() {
    saveDocumentState()

    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(10f))
    }

    val totalFloors = workspace.floors.size
    val totalNames = workspace.floors.sumOf {
        it.document.salesmanNames.size +
            it.document.semiSalesmanNames.size +
            it.document.helperNames.size
    }

    val summaryBadge = TextView(this).apply {
        text = "Current Data: $totalFloors Floors • $totalNames Saved Roster Names"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor("#1E3A8A"))
        background = roundedBackground(MainActivity.INDIGO_SOFT, MainActivity.INDIGO_BORDER, radiusDp = 12f, strokeDp = 1f)
        setPadding(dpInt(12f), dpInt(9f), dpInt(12f), dpInt(9f))
    }

    val infoText = TextView(this).apply {
        text = "Export a complete backup file (.json) before uninstalling the app. After reinstalling, import that file to restore all floors, tables, names, notes, and settings."
        textSize = 12.5f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(14f))
    }

    var dialogRef: AlertDialog? = null

    val exportBackupBtn = MaterialButton(this).apply {
        text = "Export Backup File (.json)"
        isAllCaps = false
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.WHITE)
        backgroundTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        cornerRadius = dpInt(16f)
        setPadding(0, dpInt(12f), 0, dpInt(12f))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        setOnClickListener {
            dialogRef?.dismiss()
            launchBackupExportPicker()
        }
    }

    val importBackupBtn = MaterialButton(this).apply {
        text = "Import Backup File (.json)"
        isAllCaps = false
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.TEAL_PDF))
        backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F0FDFA"))
        strokeColor = ColorStateList.valueOf(Color.parseColor("#99F6E4"))
        strokeWidth = dpInt(1.2f)
        cornerRadius = dpInt(16f)
        setPadding(0, dpInt(12f), 0, dpInt(12f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dpInt(10f), 0, 0)
        layoutParams = lp
        setOnClickListener {
            dialogRef?.dismiss()
            launchBackupImportPicker()
        }
    }

    container.addView(summaryBadge)
    container.addView(infoText)
    container.addView(exportBackupBtn)
    container.addView(importBackupBtn)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Backup & Restore Data")
        .setView(container)
        .setNegativeButton("Close", null)
    dialogRef = showPremiumDialog(builder)
}

internal fun MainActivity.writeBackupToUri(uri: Uri) {
    try {
        saveDocumentState()
        val envelope = JSONObject().apply {
            put("app", "TableCreator")
            put("backupVersion", 1)
            put("exportedAtMillis", System.currentTimeMillis())
            put("workspace", JSONObject(workspace.toJsonString()))
        }
        contentResolver.openOutputStream(uri)?.use { out ->
            out.write(envelope.toString(2).toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Could not open destination file")

        Toast.makeText(
            this,
            "Backup exported successfully (${workspace.floors.size} floors saved)",
            Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        Toast.makeText(this, "Backup export failed: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

internal fun MainActivity.readAndConfirmBackupFromUri(uri: Uri) {
    try {
        val rawText = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: throw IllegalStateException("Unable to read selected file")

        val restoredWorkspace = parseBackupWorkspace(rawText)
        if (restoredWorkspace == null || restoredWorkspace.floors.isEmpty()) {
            Toast.makeText(this, "Invalid or empty Table Creator backup file", Toast.LENGTH_LONG).show()
            return
        }

        val floorNamesList = restoredWorkspace.floors.joinToString(", ") { it.floorName }
        val totalNames = restoredWorkspace.floors.sumOf {
            it.document.salesmanNames.size +
                it.document.semiSalesmanNames.size +
                it.document.helperNames.size
        }

        val builder = MaterialAlertDialogBuilder(this)
            .setTitle("Restore Backup?")
            .setMessage(
                "Found ${restoredWorkspace.floors.size} floors ($floorNamesList) with $totalNames saved names.\n\n" +
                    "Restoring will replace your current in-app data with this backup."
            )
            .setPositiveButton("Restore Now") { _, _ ->
                workspace = restoredWorkspace
                val targetIndex = workspace.activeFloorIndex.coerceIn(0, workspace.floors.lastIndex)
                switchToFloor(targetIndex, saveCurrentBeforeSwitch = false)
                Toast.makeText(
                    this,
                    "Restored ${workspace.floors.size} floors & all settings!",
                    Toast.LENGTH_LONG
                ).show()
            }
            .setNegativeButton("Cancel", null)
        showPremiumDialog(builder)
    } catch (e: Exception) {
        Toast.makeText(this, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

private fun parseBackupWorkspace(rawJson: String): MultiFloorWorkspace? {
    return try {
        val root = JSONObject(rawJson)
        val workspaceObj = root.optJSONObject("workspace")
        if (workspaceObj != null) {
            MultiFloorWorkspace.fromJsonString(workspaceObj.toString())
        } else {
            MultiFloorWorkspace.fromJsonString(rawJson)
        }
    } catch (_: Exception) {
        null
    }
}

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
    val sideMarginPts = 1.0f * MainActivity.PT_PER_CM // Exact 1 cm left and 1 cm right margin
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
