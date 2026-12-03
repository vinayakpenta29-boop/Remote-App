package com.tablecreator.app

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

internal fun MainActivity.showCellEditorDialog() {
    val doc = tableView.document
    val r = tableView.selectedRow
    val c = tableView.selectedCol
    val cell = doc.rows.getOrNull(r)?.cells?.getOrNull(c) ?: return

    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    val input = EditText(this).apply {
        stylePremiumInput(this, "Enter cell text")
        setText(cell.text)
    }

    val optionsCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundedBackground(MainActivity.SURFACE_TINT, MainActivity.BORDER_HAIRLINE, radiusDp = 14f, strokeDp = 1f)
        setPadding(dpInt(12f), dpInt(8f), dpInt(12f), dpInt(8f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dpInt(12f), 0, 0)
        layoutParams = lp
    }

    val boldCheck = CheckBox(this).apply {
        text = "Bold Text"
        isChecked = cell.isBold
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        buttonTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
    }
    val centerCheck = CheckBox(this).apply {
        text = "Center Align Text"
        isChecked = cell.alignCenter
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        buttonTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
    }

    optionsCard.addView(boldCheck)
    optionsCard.addView(centerCheck)
    layout.addView(input)
    layout.addView(optionsCard)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Edit Cell [Row ${r + 1}, Col ${c + 1}]")
        .setView(layout)
        .setPositiveButton("Save") { _, _ ->
            cell.text = input.text.toString()
            cell.isBold = boldCheck.isChecked
            cell.alignCenter = centerCheck.isChecked
            tableView.invalidate()
            saveDocumentState()
        }
        .setNegativeButton("Cancel", null)
    showPremiumDialog(builder)
}

internal fun MainActivity.showHeaderEditorDialog(colIdx: Int) {
    val col = tableView.document.columns.getOrNull(colIdx) ?: return
    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    val nameLabel = TextView(this).apply {
        text = "Header Text (use क्र. for auto serial numbers)"
        textSize = 12f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, 0, 0, dpInt(6f))
    }
    val nameInput = EditText(this).apply {
        stylePremiumInput(this, "Column Header Title")
        setText(col.headerText)
    }

    val widthLabel = TextView(this).apply {
        text = "Column Width (cm)"
        textSize = 12f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(6f))
    }
    val widthInput = EditText(this).apply {
        stylePremiumInput(this, "Column Width in cm")
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        setText(String.format(Locale.US, "%.2f", col.widthCm))
    }

    layout.addView(nameLabel)
    layout.addView(nameInput)
    layout.addView(widthLabel)
    layout.addView(widthInput)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Column ${colIdx + 1} Settings")
        .setView(layout)
        .setPositiveButton("Apply") { _, _ ->
            col.headerText = nameInput.text.toString()
            val newW = widthInput.text.toString().toFloatOrNull()
            if (newW != null && newW in 0.5f..25f) {
                col.widthCm = newW
            }
            tableView.document.autoFillSerialNumbers()
            tableView.requestLayout()
            tableView.invalidate()
            saveDocumentState()
            updateStatus()
        }
        .setNegativeButton("Cancel", null)
    showPremiumDialog(builder)
}

internal fun MainActivity.showColorPickerDialog() {
    val doc = tableView.document
    val colors = listOf(
        "White (Default)" to Color.WHITE,
        "Soft Cream Yellow" to Color.parseColor("#FFF9DB"),
        "Mint Green" to Color.parseColor("#E8F5E9"),
        "Sky Blue" to Color.parseColor("#E3F2FD"),
        "Rose Pink" to Color.parseColor("#FCE4EC"),
        "Warm Peach" to Color.parseColor("#FBE9E7"),
        "Light Gray" to Color.parseColor("#ECEFF1")
    )

    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(20f), dpInt(10f), dpInt(20f), dpInt(12f))
    }

    var dialogRef: AlertDialog? = null

    for ((label, colorInt) in colors) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBackground(MainActivity.SURFACE_TINT, MainActivity.BORDER_HAIRLINE, radiusDp = 14f, strokeDp = 1f)
            setPadding(dpInt(14f), dpInt(11f), dpInt(14f), dpInt(11f))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, dpInt(4f), 0, dpInt(4f))
            layoutParams = lp
        }

        val swatch = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(colorInt)
                setStroke(dpInt(1.2f), Color.parseColor("#94A3B8"))
            }
            val size = dpInt(22f)
            layoutParams = LinearLayout.LayoutParams(size, size)
        }

        val text = TextView(this).apply {
            this.text = label
            textSize = 14f
            setTextColor(Color.parseColor(MainActivity.SLATE_INK))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setPadding(dpInt(12f), 0, 0, 0)
        }

        row.addView(swatch)
        row.addView(text)
        row.setOnClickListener {
            if (tableView.isMultiSelectMode && tableView.multiSelectedCells.isNotEmpty()) {
                for ((r, c) in tableView.multiSelectedCells) {
                    doc.rows.getOrNull(r)?.cells?.getOrNull(c)?.bgColor = colorInt
                }
            } else {
                doc.rows.getOrNull(tableView.selectedRow)?.cells?.getOrNull(tableView.selectedCol)?.bgColor = colorInt
            }
            tableView.invalidate()
            saveDocumentState()
            dialogRef?.dismiss()
        }
        container.addView(row)
    }

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Cell Fill Color")
        .setView(container)
        .setNegativeButton("Cancel", null)
    dialogRef = showPremiumDialog(builder)
}

internal fun MainActivity.showColumnWidthDialog() {
    val c = tableView.selectedCol
    val col = tableView.document.columns.getOrNull(c) ?: return

    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(14f), dpInt(22f), dpInt(8f))
    }
    val label = TextView(this).apply {
        text = String.format(Locale.US, "Width: %.2f cm", col.widthCm)
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setPadding(0, 0, 0, dpInt(10f))
    }
    val seekBar = SeekBar(this).apply {
        max = 95
        progress = ((col.widthCm - 0.5f) * 10).toInt().coerceIn(0, 95)
        progressTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        thumbTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                val cm = 0.5f + (p / 10f)
                label.text = String.format(Locale.US, "Width: %.2f cm", cm)
                col.widthCm = cm
                tableView.requestLayout()
                tableView.invalidate()
                saveDocumentState()
                updateStatus()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    layout.addView(label)
    layout.addView(seekBar)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Resize Column ${c + 1} (${col.headerText})")
        .setView(layout)
        .setPositiveButton("Done") { _, _ -> saveDocumentState() }
    showPremiumDialog(builder)
}

internal fun MainActivity.showRowHeightDialog() {
    val r = tableView.selectedRow
    val row = tableView.document.rows.getOrNull(r) ?: return

    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(14f), dpInt(22f), dpInt(8f))
    }
    val label = TextView(this).apply {
        text = String.format(Locale.US, "Row Height: %.2f cm", row.heightCm)
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setPadding(0, 0, 0, dpInt(10f))
    }
    val seekBar = SeekBar(this).apply {
        max = 46
        progress = ((row.heightCm - 0.4f) * 10).toInt().coerceIn(0, 46)
        progressTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        thumbTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                val cm = 0.4f + (p / 10f)
                label.text = String.format(Locale.US, "Row Height: %.2f cm", cm)
                row.heightCm = cm
                tableView.requestLayout()
                tableView.invalidate()
                saveDocumentState()
                updateStatus()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }
    val applyAllBtn = MaterialButton(this).apply {
        text = "Apply Height to ALL Rows"
        isAllCaps = false
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
        backgroundTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_SOFT))
        strokeColor = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_BORDER))
        strokeWidth = dpInt(1f)
        cornerRadius = dpInt(14f)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dpInt(14f), 0, 0)
        layoutParams = lp
        setOnClickListener {
            val h = row.heightCm
            tableView.document.rows.forEach { it.heightCm = h }
            tableView.requestLayout()
            tableView.invalidate()
            saveDocumentState()
            Toast.makeText(
                this@showRowHeightDialog,
                "Updated all rows to ${String.format(Locale.US, "%.2f", h)} cm",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    layout.addView(label)
    layout.addView(seekBar)
    layout.addView(applyAllBtn)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Resize Row ${r + 1} Height (cm)")
        .setView(layout)
        .setPositiveButton("Done") { _, _ -> saveDocumentState() }
    showPremiumDialog(builder)
}

internal fun MainActivity.showTopHeaderDialog() {
    val doc = tableView.document
    val scroll = ScrollView(this)
    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    val showTitleCb = CheckBox(this).apply {
        text = "Show Big Top Title"
        isChecked = doc.showMainTitle
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        buttonTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
    }
    val titleInput = EditText(this).apply {
        stylePremiumInput(this, "Big Top Header Text")
        setText(doc.mainTitle)
    }

    val mainTitleSizeLabel = TextView(this).apply {
        text = String.format(Locale.US, "Main Big Header Size: %.0f sp", doc.mainTitleSizeSp)
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setPadding(0, dpInt(10f), 0, dpInt(4f))
    }
    val mainTitleSizeSeek = SeekBar(this).apply {
        max = 22
        progress = (doc.mainTitleSizeSp - 14f).toInt().coerceIn(0, 22)
        progressTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        thumbTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                doc.mainTitleSizeSp = 14f + p
                mainTitleSizeLabel.text = String.format(Locale.US, "Main Big Header Size: %.0f sp", doc.mainTitleSizeSp)
                tableView.requestLayout()
                tableView.invalidate()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    val showSubCb = CheckBox(this).apply {
        text = "Show Top Info Bar (सेनापतीचे नाव)"
        isChecked = doc.showSubHeader
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        buttonTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setPadding(0, dpInt(12f), 0, 0)
    }
    val leftInput = EditText(this).apply {
        stylePremiumInput(this, "Left Label (e.g. सेनापतीचे नाव :)")
        setText(doc.subHeaderLeft)
    }
    val midInput = EditText(this).apply {
        stylePremiumInput(this, "Middle Label (e.g. तारीख :)")
        setText(doc.subHeaderMiddle)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dpInt(8f), 0, dpInt(8f))
        layoutParams = lp
    }
    val rightInput = EditText(this).apply {
        stylePremiumInput(this, "Right Label (e.g. / वार :)")
        setText(doc.subHeaderRight)
    }

    val subHeaderSizeLabel = TextView(this).apply {
        text = String.format(Locale.US, "Top Info Bar (सेनापतीचे नाव) Text Size: %.0f sp", doc.subHeaderSizeSp)
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setPadding(0, dpInt(10f), 0, dpInt(4f))
    }
    val subHeaderSizeSeek = SeekBar(this).apply {
        max = 16
        progress = (doc.subHeaderSizeSp - 8f).toInt().coerceIn(0, 16)
        progressTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        thumbTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                doc.subHeaderSizeSp = 8f + p
                subHeaderSizeLabel.text = String.format(
                    Locale.US,
                    "Top Info Bar (सेनापतीचे नाव) Text Size: %.0f sp",
                    doc.subHeaderSizeSp
                )
                tableView.requestLayout()
                tableView.invalidate()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    layout.addView(showTitleCb)
    layout.addView(titleInput)
    layout.addView(mainTitleSizeLabel)
    layout.addView(mainTitleSizeSeek)
    layout.addView(showSubCb)
    layout.addView(leftInput)
    layout.addView(midInput)
    layout.addView(rightInput)
    layout.addView(subHeaderSizeLabel)
    layout.addView(subHeaderSizeSeek)

    scroll.addView(layout)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Top Big Header & Info Bar")
        .setView(scroll)
        .setPositiveButton("Save") { _, _ ->
            doc.showMainTitle = showTitleCb.isChecked
            doc.mainTitle = titleInput.text.toString()
            doc.showSubHeader = showSubCb.isChecked
            doc.subHeaderLeft = leftInput.text.toString()
            doc.subHeaderMiddle = midInput.text.toString()
            doc.subHeaderRight = rightInput.text.toString()
            tableView.requestLayout()
            tableView.invalidate()
            saveDocumentState()
        }
        .setNegativeButton("Cancel") { _, _ ->
            saveDocumentState()
        }
    showPremiumDialog(builder)
}

internal fun MainActivity.showBorderStyleDialog() {
    val doc = tableView.document
    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    val widthLabel = TextView(this).apply {
        text = String.format(Locale.US, "Border Thickness: %.1f dp", doc.borderWidthDp)
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val widthSeek = SeekBar(this).apply {
        max = 45
        progress = ((doc.borderWidthDp - 0.5f) * 10).toInt().coerceIn(0, 45)
        progressTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        thumbTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                doc.borderWidthDp = 0.5f + (p / 10f)
                widthLabel.text = String.format(Locale.US, "Border Thickness: %.1f dp", doc.borderWidthDp)
                tableView.invalidate()
                saveDocumentState()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    val curveLabel = TextView(this).apply {
        text = String.format(Locale.US, "Table Corner Curve: %.0f dp", doc.tableCornerRadiusDp)
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setPadding(0, dpInt(12f), 0, 0)
    }
    val curveSeek = SeekBar(this).apply {
        max = 36
        progress = doc.tableCornerRadiusDp.toInt().coerceIn(0, 36)
        progressTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        thumbTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                doc.tableCornerRadiusDp = p.toFloat()
                doc.subHeaderRadiusDp = (p * 1.2f).coerceAtLeast(4f)
                curveLabel.text = String.format(Locale.US, "Table Corner Curve: %.0f dp", doc.tableCornerRadiusDp)
                tableView.invalidate()
                saveDocumentState()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    val fontLabel = TextView(this).apply {
        text = String.format(Locale.US, "Table Font Size: %.0f sp", doc.fontSizeSp)
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setPadding(0, dpInt(12f), 0, 0)
    }
    val fontSeek = SeekBar(this).apply {
        max = 16
        progress = (doc.fontSizeSp - 8f).toInt().coerceIn(0, 16)
        progressTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        thumbTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                doc.fontSizeSp = 8f + p
                fontLabel.text = String.format(Locale.US, "Table Font Size: %.0f sp", doc.fontSizeSp)
                tableView.invalidate()
                saveDocumentState()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    layout.addView(widthLabel)
    layout.addView(widthSeek)
    layout.addView(curveLabel)
    layout.addView(curveSeek)
    layout.addView(fontLabel)
    layout.addView(fontSeek)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Table Borders, Corner Curve & Font")
        .setView(layout)
        .setPositiveButton("Done") { _, _ -> saveDocumentState() }
    showPremiumDialog(builder)
}

internal fun MainActivity.showColumnRowSplitDialog() {
    val doc = tableView.document
    val totalCols = doc.columns.size.coerceAtLeast(1)
    val defaultFromCol = (tableView.selectedCol + 1).coerceIn(1, totalCols)

    val scroll = ScrollView(this)
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    // Mode Toggle Pills: "Normal Table" vs "Custom Column Rows"
    var isCustomMode = doc.useCustomColumnRows

    val modeRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }

    val normalPill = TextView(this).apply {
        text = "Normal Table"
        textSize = 12.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dpInt(14f), dpInt(9f), dpInt(14f), dpInt(9f))
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.setMargins(0, 0, dpInt(6f), 0)
        layoutParams = lp
    }

    val customPill = TextView(this).apply {
        text = "Custom Col Rows"
        textSize = 12.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dpInt(14f), dpInt(9f), dpInt(14f), dpInt(9f))
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.setMargins(dpInt(6f), 0, 0, 0)
        layoutParams = lp
    }

    modeRow.addView(normalPill)
    modeRow.addView(customPill)

    // Quick Preset Chip for 1..9 = 25 rows & 10..11 = 30 rows
    val presetBtn = MaterialButton(this).apply {
        text = "Quick Preset: Col 1–9 (25 Rows) & Col 10–11 (30 Rows)"
        textSize = 11.5f
        isAllCaps = false
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.TEAL_PDF))
        backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F0FDFA"))
        strokeColor = ColorStateList.valueOf(Color.parseColor("#99F6E4"))
        strokeWidth = dpInt(1f)
        cornerRadius = dpInt(14f)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dpInt(12f), 0, 0)
        layoutParams = lp
    }

    // Column Range Inputs (From Col -> To Col -> Row Count)
    val rangeLabel = TextView(this).apply {
        text = "Set Row Count for Column Range (1 to $totalCols):"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(6f))
    }

    val rangeRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    val fromColInput = EditText(this).apply {
        stylePremiumInput(this, "From Col")
        inputType = InputType.TYPE_CLASS_NUMBER
        setText(defaultFromCol.toString())
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }

    val toLabel = TextView(this).apply {
        text = "to"
        textSize = 13f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(dpInt(8f), 0, dpInt(8f), 0)
    }

    val toColInput = EditText(this).apply {
        stylePremiumInput(this, "To Col")
        inputType = InputType.TYPE_CLASS_NUMBER
        setText(defaultFromCol.toString())
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }

    val rowsInput = EditText(this).apply {
        stylePremiumInput(this, "Rows")
        inputType = InputType.TYPE_CLASS_NUMBER
        setText(doc.getRowCountForColumn(defaultFromCol - 1).toString())
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f)
        lp.setMargins(dpInt(8f), 0, 0, 0)
        layoutParams = lp
    }

    rangeRow.addView(fromColInput)
    rangeRow.addView(toLabel)
    rangeRow.addView(toColInput)
    rangeRow.addView(rowsInput)

    val applyRangeBtn = MaterialButton(this).apply {
        text = "Apply to Selected Columns"
        isAllCaps = false
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.WHITE)
        backgroundTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        cornerRadius = dpInt(14f)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dpInt(10f), 0, 0)
        layoutParams = lp
    }

    // Live Summary of All Columns & Their Row Counts
    val summaryBox = TextView(this).apply {
        textSize = 12f
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        background = roundedBackground(MainActivity.SURFACE_TINT, MainActivity.BORDER_HAIRLINE, radiusDp = 14f, strokeDp = 1f)
        setPadding(dpInt(12f), dpInt(10f), dpInt(12f), dpInt(10f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dpInt(12f), 0, 0)
        layoutParams = lp
    }

    fun refreshSummary() {
        normalPill.setTextColor(Color.parseColor(if (!isCustomMode) MainActivity.SURFACE_WHITE else MainActivity.SLATE_INK))
        normalPill.background = roundedBackground(
            fillHex = if (!isCustomMode) MainActivity.INDIGO_ACCENT else MainActivity.SURFACE_PILL,
            strokeHex = if (!isCustomMode) MainActivity.INDIGO_ACCENT else MainActivity.BORDER_HAIRLINE,
            radiusDp = 14f,
            strokeDp = 1f
        )

        customPill.setTextColor(Color.parseColor(if (isCustomMode) MainActivity.SURFACE_WHITE else MainActivity.SLATE_INK))
        customPill.background = roundedBackground(
            fillHex = if (isCustomMode) MainActivity.INDIGO_ACCENT else MainActivity.SURFACE_PILL,
            strokeHex = if (isCustomMode) MainActivity.INDIGO_ACCENT else MainActivity.BORDER_HAIRLINE,
            radiusDp = 14f,
            strokeDp = 1f
        )

        val lines = doc.columns.mapIndexed { idx, col ->
            "Col ${idx + 1} (${col.headerText.ifBlank { "-" }}): ${doc.getRowCountForColumn(idx)} rows"
        }
        val modeStatus = if (doc.useCustomColumnRows) "Custom Per-Column Rows (Equal Height)" else "Normal Uniform Table"
        summaryBox.text = "Mode: $modeStatus\n\n" + lines.joinToString("\n")
    }

    normalPill.setOnClickListener {
        isCustomMode = false
        val uniformRows = rowsInput.text.toString().toIntOrNull()?.coerceIn(1, 100)
            ?: doc.rows.size.coerceAtLeast(1)
        doc.applyNormalTableMode(uniformRows)
        tableView.selectedRow = tableView.selectedRow.coerceIn(0, (uniformRows - 1).coerceAtLeast(0))
        tableView.requestLayout()
        tableView.invalidate()
        saveDocumentState()
        updateStatus()
        refreshSummary()
        Toast.makeText(this, "Switched to Normal Table ($uniformRows rows)", Toast.LENGTH_SHORT).show()
    }

    customPill.setOnClickListener {
        isCustomMode = true
        if (!doc.useCustomColumnRows) {
            val currentTotal = doc.rows.size.coerceAtLeast(1)
            doc.columns.forEach { it.rowCount = currentTotal }
            doc.useCustomColumnRows = true
        }
        tableView.requestLayout()
        tableView.invalidate()
        saveDocumentState()
        updateStatus()
        refreshSummary()
    }

    presetBtn.setOnClickListener {
        if (doc.columns.size < 10) {
            Toast.makeText(
                this,
                "Add at least 10 columns first (currently ${doc.columns.size} columns)",
                Toast.LENGTH_SHORT
            ).show()
            return@setOnClickListener
        }
        isCustomMode = true
        doc.applyColumnRowRange(0, 8.coerceAtMost(doc.columns.lastIndex), 25)
        doc.applyColumnRowRange(9, 10.coerceAtMost(doc.columns.lastIndex), 30)
        tableView.selectedRow = tableView.selectedRow.coerceIn(0, 24)
        tableView.requestLayout()
        tableView.invalidate()
        saveDocumentState()
        updateStatus()
        refreshSummary()
        Toast.makeText(this, "Applied: Cols 1–9 = 25 rows, Cols 10–11 = 30 rows", Toast.LENGTH_SHORT).show()
    }

    applyRangeBtn.setOnClickListener {
        val fromCol = fromColInput.text.toString().toIntOrNull()
        val toCol = toColInput.text.toString().toIntOrNull()
        val targetRows = rowsInput.text.toString().toIntOrNull()

        if (fromCol == null || toCol == null || targetRows == null) {
            Toast.makeText(this, "Enter valid column numbers and row count", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }
        if (fromCol !in 1..totalCols || toCol !in 1..totalCols || fromCol > toCol) {
            Toast.makeText(this, "Column range must be between 1 and $totalCols", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }
        if (targetRows !in 1..100) {
            Toast.makeText(this, "Row count must be between 1 and 100", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }

        isCustomMode = true
        doc.applyColumnRowRange(fromCol - 1, toCol - 1, targetRows)
        tableView.selectedRow = tableView.selectedRow.coerceIn(0, targetRows - 1)
        tableView.requestLayout()
        tableView.invalidate()
        saveDocumentState()
        updateStatus()
        refreshSummary()
        Toast.makeText(
            this,
            "Set Col $fromCol–$toCol to $targetRows equal-height rows",
            Toast.LENGTH_SHORT
        ).show()
    }

    container.addView(modeRow)
    container.addView(presetBtn)
    container.addView(rangeLabel)
    container.addView(rangeRow)
    container.addView(applyRangeBtn)
    container.addView(summaryBox)

    scroll.addView(container)
    refreshSummary()

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Column Rows & Table Layout")
        .setView(scroll)
        .setPositiveButton("Done") { _, _ -> saveDocumentState() }
    showPremiumDialog(builder)
}

internal fun MainActivity.showAppInformationDialog() {
    val scroll = ScrollView(this)
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(18f), dpInt(10f), dpInt(18f), dpInt(10f))
    }

    val introBadge = TextView(this).apply {
        text = "Table Creator • Complete User Manual & Feature Guide"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor("#1E3A8A"))
        background = roundedBackground(MainActivity.INDIGO_SOFT, MainActivity.INDIGO_BORDER, radiusDp = 12f, strokeDp = 1f)
        setPadding(dpInt(12f), dpInt(9f), dpInt(12f), dpInt(9f))
    }
    container.addView(introBadge)

    val sections = listOf(
        "1. Multi-Floor Workspace" to (
            "• Switch Floors: Tap any floor pill (e.g. 4th Floor, 3rd Floor) in the top bar to open that floor's independent table.\n" +
            "• Add Floor: Tap '+ Add Floor' to create a new floor sheet. You can copy the current floor's column & header layout or start fresh.\n" +
            "• Rename or Delete Floor: Long-press any floor pill to rename it or delete that floor without affecting other floors."
        ),
        "2. Roster Assignment (Salesman, Semi Salesman & Helper)" to (
            "• Add Names: Open ⋮ → 'Add Names', select the Role pill (Salesman / Semi Salesman / Helper) and Floor pill, type a name, and tap Add. Each floor keeps its own separate name lists.\n" +
            "• Edit or Move Names: Long-press any name in the list to edit its text, switch its role, or move it to another floor.\n" +
            "• Assign to Table: Turn ON the Salesman, Semi Salesman, or Helper switch on the home screen. Tap column headers to check/uncheck which columns accept that role, then tap any cell in a checked column to pick a name (already-assigned names are automatically hidden to prevent duplicates)."
        ),
        "3. Eye Icon & Bottom Editing Dock" to (
            "• Eye Button (Top Bar): Disabled by default when opening the app for a clean full-screen table view. Tap the Eye icon to show or hide all bottom editing tools.\n" +
            "• Single & Multi-Select: Tap a cell to select it. Long-press a cell to enter Multi-Select mode, tap additional cells, and apply 'Bold Toggle', 'Fill Color', or 'Remove Cell' to all of them at once.\n" +
            "• Safe Deletion: 'Remove Cell' shifts cells below it upward in that column. Remove Cell, - Column, and - Row always ask for confirmation first."
        ),
        "4. Column Rows, Sizing & Styling" to (
            "• Col Rows (Split Layout): Tap 'Col Rows' in the bottom dock to set different row counts per column range (e.g., Cols 1–9 = 25 equal-height rows and Cols 10–11 = 30 rows) or switch back to 'Normal Table'.\n" +
            "• Dimensions in cm: Use 'Col Width (cm)' and 'Row Height (cm)' sliders (or tap any column header) for exact centimeter sizing. Use 'क्र.' as a header for automatic serial numbering.\n" +
            "• Headers & Borders: Customize the big top title, info bar (सेनापतीचे नाव / तारीख / वार), border thickness, corner curve, and font size."
        ),
        "5. Floor Notes, Export PDF & Backup" to (
            "• Floor Notes (⋮ → Floor Notes): Capture a snapshot table of each floor's column widths, row counts, and row heights plus extra reminders—saved separately per floor without changing your live table.\n" +
            "• Export PDF: Tap 'Export PDF' to open system Print Preview or download an A4 Landscape PDF fitted with exact 1 cm side margins.\n" +
            "• Backup & Restore (⋮ → Backup & Restore): Export a .json backup file before uninstalling the app, and import it after reinstalling to restore all floors, tables, names, notes, and settings."
        )
    )

    for ((heading, body) in sections) {
        val card = com.google.android.material.card.MaterialCardView(this).apply {
            setCardBackgroundColor(Color.parseColor(MainActivity.SURFACE_TINT))
            radius = dp(16f)
            cardElevation = 0f
            strokeWidth = dpInt(1f)
            strokeColor = Color.parseColor(MainActivity.BORDER_HAIRLINE)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, dpInt(10f), 0, 0)
            layoutParams = lp
        }

        val cardBody = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpInt(14f), dpInt(12f), dpInt(14f), dpInt(12f))
        }

        val titleView = TextView(this).apply {
            text = heading
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setTextColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
            setPadding(0, 0, 0, dpInt(6f))
        }

        val descView = TextView(this).apply {
            text = body
            textSize = 12f
            lineHeight = dpInt(18f)
            setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        }

        cardBody.addView(titleView)
        cardBody.addView(descView)
        card.addView(cardBody)
        container.addView(card)
    }

    scroll.addView(container)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("How to Use App")
        .setView(scroll)
        .setPositiveButton("Got It", null)
    showPremiumDialog(builder)
}

