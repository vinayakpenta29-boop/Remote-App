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
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

internal fun MainActivity.dp(value: Float): Float = value * resources.displayMetrics.density
internal fun MainActivity.dpInt(value: Float): Int = (value * resources.displayMetrics.density).toInt()

internal fun MainActivity.roundedBackground(
    fillHex: String,
    strokeHex: String = MainActivity.BORDER_HAIRLINE,
    radiusDp: Float = 16f,
    strokeDp: Float = 1f
): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    cornerRadius = dp(radiusDp)
    setColor(Color.parseColor(fillHex))
    if (strokeDp > 0f) {
        setStroke(dpInt(strokeDp), Color.parseColor(strokeHex))
    }
}

internal fun MainActivity.stylePremiumInput(editText: EditText, hintText: String) {
    editText.apply {
        hint = hintText
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        setHintTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        textSize = 14f
        background = roundedBackground(MainActivity.SURFACE_TINT, MainActivity.BORDER_HAIRLINE, radiusDp = 14f, strokeDp = 1.2f)
        setPadding(dpInt(14f), dpInt(12f), dpInt(14f), dpInt(12f))
    }
}

internal fun MainActivity.showPremiumDialog(
    builder: MaterialAlertDialogBuilder,
    isDestructive: Boolean = false
): AlertDialog {
    val dialog = builder.create()
    dialog.setOnShowListener {
        dialog.window?.let { win ->
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(26f)
                setColor(Color.parseColor(MainActivity.SURFACE_WHITE))
                setStroke(dpInt(1.2f), Color.parseColor(MainActivity.BORDER_HAIRLINE))
            }
            win.setBackgroundDrawable(bg)
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setTextColor(
                Color.parseColor(if (isDestructive) MainActivity.DANGER_RED else MainActivity.INDIGO_ACCENT)
            )
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAllCaps = false
        }
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
            isAllCaps = false
        }
    }
    dialog.show()
    return dialog
}

internal fun MainActivity.showAddFloorDialog() {
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    val floorInput = EditText(this).apply {
        stylePremiumInput(this, "Enter floor name (e.g. 3rd Floor)")
    }

    val presetsLabel = TextView(this).apply {
        text = "Quick Select Floor Name:"
        textSize = 12f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(6f))
    }

    val presetsScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
    }
    val presetsRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }

    val presets = listOf("Ground Floor", "1st Floor", "2nd Floor", "3rd Floor", "4th Floor", "5th Floor")
    for (preset in presets) {
        val chip = TextView(this).apply {
            text = preset
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setTextColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
            background = roundedBackground(MainActivity.INDIGO_SOFT, MainActivity.INDIGO_BORDER, radiusDp = 12f, strokeDp = 1f)
            setPadding(dpInt(11f), dpInt(6f), dpInt(11f), dpInt(6f))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 0, dpInt(6f), 0)
            layoutParams = lp
            setOnClickListener { floorInput.setText(preset) }
        }
        presetsRow.addView(chip)
    }
    presetsScroll.addView(presetsRow)

    val copyLayoutCheck = CheckBox(this).apply {
        text = "Copy current floor's columns & header layout"
        isChecked = true
        setTextColor(Color.parseColor(MainActivity.SLATE_INK))
        buttonTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setPadding(0, dpInt(12f), 0, 0)
    }

    container.addView(floorInput)
    container.addView(presetsLabel)
    container.addView(presetsScroll)
    container.addView(copyLayoutCheck)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Add New Floor Table")
        .setMessage("Create a separate table sheet with its own Salesman, Semi Salesman & Helper lists.")
        .setView(container)
        .setPositiveButton("Create Floor") { _, _ ->
            val newFloorName = floorInput.text.toString().trim()
            if (newFloorName.isEmpty()) {
                Toast.makeText(this, "Please enter a floor name", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }
            if (workspace.floors.any { it.floorName.equals(newFloorName, ignoreCase = true) }) {
                Toast.makeText(this, "\"$newFloorName\" already exists", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            saveDocumentState()
            val newDoc = if (copyLayoutCheck.isChecked) {
                tableView.document.deepCopy(clearCellValues = true)
            } else {
                TableDocument.createSampleLikeImage()
            }
            newDoc.salesmanNames.clear()
            newDoc.semiSalesmanNames.clear()
            newDoc.helperNames.clear()

            workspace.floors.add(FloorSheet(floorName = newFloorName, document = newDoc))
            switchToFloor(workspace.floors.lastIndex, saveCurrentBeforeSwitch = true)
            Toast.makeText(this, "Added & opened $newFloorName", Toast.LENGTH_SHORT).show()
        }
        .setNegativeButton("Cancel", null)
    showPremiumDialog(builder)
}

internal fun MainActivity.showFloorOptionsDialog(floorIndex: Int) {
    val floor = workspace.floors.getOrNull(floorIndex) ?: return

    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    val renameInput = EditText(this).apply {
        stylePremiumInput(this, "Floor Name")
        setText(floor.floorName)
    }
    container.addView(renameInput)

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Manage \"${floor.floorName}\"")
        .setView(container)
        .setPositiveButton("Save Name") { _, _ ->
            val updated = renameInput.text.toString().trim()
            if (updated.isNotEmpty()) {
                floor.floorName = updated
                rebuildFloorTabs()
                saveDocumentState()
                updateStatus()
            }
        }
        .setNegativeButton("Cancel", null)

    if (workspace.floors.size > 1) {
        builder.setNeutralButton("Delete Floor") { _, _ ->
            confirmDeleteFloor(floorIndex)
        }
    }

    val dialog = showPremiumDialog(builder)
    dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.apply {
        setTextColor(Color.parseColor(MainActivity.DANGER_RED))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAllCaps = false
    }
}

private fun MainActivity.confirmDeleteFloor(floorIndex: Int) {
    val floorToDelete = workspace.floors.getOrNull(floorIndex) ?: return
    val deletedName = floorToDelete.floorName
    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Delete \"$deletedName\"?")
        .setMessage("This will permanently remove \"$deletedName\" and its entire table without affecting other floors.")
        .setPositiveButton("Delete") { _, _ ->
            if (workspace.activeFloorIndex in workspace.floors.indices) {
                workspace.activeFloor.document = tableView.document
            }
            val currentFloorId = workspace.floors.getOrNull(workspace.activeFloorIndex)?.id

            workspace.floors.removeAt(floorIndex)

            val targetIndex = if (currentFloorId != null && currentFloorId != floorToDelete.id) {
                workspace.floors.indexOfFirst { it.id == currentFloorId }
                    .takeIf { it >= 0 }
                    ?: (floorIndex - 1).coerceIn(0, workspace.floors.lastIndex)
            } else {
                (floorIndex - 1).coerceIn(0, workspace.floors.lastIndex)
            }

            switchToFloor(targetIndex, saveCurrentBeforeSwitch = false)
            Toast.makeText(this, "Deleted $deletedName", Toast.LENGTH_SHORT).show()
        }
        .setNegativeButton("Cancel", null)
    showPremiumDialog(builder, isDestructive = true)
}

internal fun MainActivity.confirmResetTable() {
    val floorName = workspace.activeFloor.floorName
    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Reset $floorName Table?")
        .setMessage("This resets $floorName's table layout and cell entries while keeping $floorName's Salesman, Semi Salesman, and Helper lists.")
        .setPositiveButton("Reset") { _, _ ->
            val savedFloorSalesmen = ArrayList(tableView.document.salesmanNames)
            val savedFloorSemiSalesmen = ArrayList(tableView.document.semiSalesmanNames)
            val savedFloorHelpers = ArrayList(tableView.document.helperNames)
            val fresh = TableDocument.createSampleLikeImage().apply {
                salesmanNames.addAll(savedFloorSalesmen)
                semiSalesmanNames.addAll(savedFloorSemiSalesmen)
                helperNames.addAll(savedFloorHelpers)
            }
            workspace.activeFloor.document = fresh
            tableView.clearMultiSelection()
            tableView.document = fresh
            saveDocumentState()
            updateStatus()
            Toast.makeText(this, "$floorName table reset", Toast.LENGTH_SHORT).show()
        }
        .setNegativeButton("Cancel", null)
    showPremiumDialog(builder, isDestructive = true)
}

private fun roleDisplayName(role: AssignmentMode): String = when (role) {
    AssignmentMode.SALESMAN -> "Salesman"
    AssignmentMode.SEMI_SALESMAN -> "Semi Salesman"
    AssignmentMode.HELPER -> "Helper"
    AssignmentMode.NONE -> "Salesman"
}

private fun TableDocument.getNameListForRole(role: AssignmentMode): MutableList<String> = when (role) {
    AssignmentMode.SALESMAN -> salesmanNames
    AssignmentMode.SEMI_SALESMAN -> semiSalesmanNames
    AssignmentMode.HELPER -> helperNames
    AssignmentMode.NONE -> salesmanNames
}

internal fun MainActivity.showUnifiedAddNamesDialog() {
    saveDocumentState()

    var selectedFloorIdx = workspace.activeFloorIndex.coerceIn(0, workspace.floors.lastIndex)
    var selectedRole = AssignmentMode.SALESMAN

    val displayedNames = mutableListOf<String>()
    val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayedNames)

    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(20f), dpInt(10f), dpInt(20f), dpInt(8f))
    }

    // 1. Role Pill Selector ("Salesman" / "Semi Salesman" / "Helper")
    val roleLabel = TextView(this).apply {
        text = "Select Role:"
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, 0, 0, dpInt(6f))
    }

    val roleScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
    }
    val roleRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }

    val salesmanPill = TextView(this).apply {
        text = "Salesman"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dpInt(14f), dpInt(8f), dpInt(14f), dpInt(8f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, 0, dpInt(6f), 0)
        layoutParams = lp
    }

    val semiSalesmanPill = TextView(this).apply {
        text = "Semi Salesman"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dpInt(14f), dpInt(8f), dpInt(14f), dpInt(8f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, 0, dpInt(6f), 0)
        layoutParams = lp
    }

    val helperPill = TextView(this).apply {
        text = "Helper"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dpInt(14f), dpInt(8f), dpInt(14f), dpInt(8f))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    roleRow.addView(salesmanPill)
    roleRow.addView(semiSalesmanPill)
    roleRow.addView(helperPill)
    roleScroll.addView(roleRow)

    // 2. Floor Pill Selector ("4th Floor", "3rd Floor", etc.)
    val floorLabel = TextView(this).apply {
        text = "Select Floor:"
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(6f))
    }

    val floorScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
    }
    val floorRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }
    floorScroll.addView(floorRow)

    // 3. Name Input Box + Add Button
    val inputRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dpInt(12f), 0, 0)
        layoutParams = lp
    }

    val nameInput = EditText(this).apply {
        stylePremiumInput(this, "Enter name")
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }

    val addBtn = MaterialButton(this).apply {
        text = "Add"
        isAllCaps = false
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.WHITE)
        backgroundTintList = ColorStateList.valueOf(Color.parseColor(MainActivity.INDIGO_ACCENT))
        cornerRadius = dpInt(14f)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(dpInt(8f), 0, 0, 0)
        layoutParams = lp
    }

    inputRow.addView(nameInput)
    inputRow.addView(addBtn)

    // 4. Isolated List Header + ListView for Selected Floor & Role ONLY
    val listHeaderLabel = TextView(this).apply {
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
        setPadding(0, dpInt(12f), 0, dpInt(6f))
    }

    val listCard = MaterialCardView(this).apply {
        setCardBackgroundColor(Color.parseColor(MainActivity.SURFACE_TINT))
        radius = dp(16f)
        cardElevation = 0f
        strokeWidth = dpInt(1f)
        strokeColor = Color.parseColor(MainActivity.BORDER_HAIRLINE)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dpInt(210f)
        )
    }

    val listView = ListView(this).apply {
        divider = GradientDrawable().apply {
            setColor(Color.parseColor(MainActivity.BORDER_HAIRLINE))
            setSize(0, dpInt(1f))
        }
        dividerHeight = dpInt(1f)
        this.adapter = adapter
    }
    listCard.addView(listView)

    fun styleRolePill(pill: TextView, active: Boolean, activeColorHex: String) {
        pill.setTextColor(Color.parseColor(if (active) MainActivity.SURFACE_WHITE else MainActivity.SLATE_INK))
        pill.background = roundedBackground(
            fillHex = if (active) activeColorHex else MainActivity.SURFACE_PILL,
            strokeHex = if (active) activeColorHex else MainActivity.BORDER_HAIRLINE,
            radiusDp = 14f,
            strokeDp = 1f
        )
    }

    fun refreshSelectionUi() {
        styleRolePill(salesmanPill, selectedRole == AssignmentMode.SALESMAN, MainActivity.INDIGO_ACCENT)
        styleRolePill(semiSalesmanPill, selectedRole == AssignmentMode.SEMI_SALESMAN, MainActivity.AMBER_ACCENT)
        styleRolePill(helperPill, selectedRole == AssignmentMode.HELPER, MainActivity.TEAL_PDF)

        // Rebuild Floor Pills
        floorRow.removeAllViews()
        for (i in workspace.floors.indices) {
            val floor = workspace.floors[i]
            val active = i == selectedFloorIdx
            val chip = TextView(this).apply {
                text = floor.floorName
                textSize = 12f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setTextColor(Color.parseColor(if (active) MainActivity.SURFACE_WHITE else MainActivity.SLATE_INK))
                background = roundedBackground(
                    fillHex = if (active) MainActivity.INDIGO_ACCENT else MainActivity.SURFACE_PILL,
                    strokeHex = if (active) MainActivity.INDIGO_ACCENT else MainActivity.BORDER_HAIRLINE,
                    radiusDp = 13f,
                    strokeDp = 1f
                )
                setPadding(dpInt(13f), dpInt(7f), dpInt(13f), dpInt(7f))
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(0, 0, dpInt(6f), 0)
                layoutParams = lp
                setOnClickListener {
                    selectedFloorIdx = i
                    refreshSelectionUi()
                }
            }
            floorRow.addView(chip)
        }

        // Load ONLY the selected Floor + Role list (never other floors)
        val targetFloor = workspace.floors.getOrNull(selectedFloorIdx) ?: return
        val sourceList = targetFloor.document.getNameListForRole(selectedRole)
        val roleText = roleDisplayName(selectedRole)
        nameInput.hint = "Enter $roleText for ${targetFloor.floorName}"
        listHeaderLabel.text = "${targetFloor.floorName} • $roleText List (${sourceList.size}) • Long-press to edit/move"

        displayedNames.clear()
        displayedNames.addAll(sourceList)
        adapter.notifyDataSetChanged()
    }

    salesmanPill.setOnClickListener {
        selectedRole = AssignmentMode.SALESMAN
        refreshSelectionUi()
    }

    semiSalesmanPill.setOnClickListener {
        selectedRole = AssignmentMode.SEMI_SALESMAN
        refreshSelectionUi()
    }

    helperPill.setOnClickListener {
        selectedRole = AssignmentMode.HELPER
        refreshSelectionUi()
    }

    addBtn.setOnClickListener {
        val newName = nameInput.text.toString().trim()
        if (newName.isEmpty()) {
            Toast.makeText(this, "Please enter a name", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }
        val targetFloor = workspace.floors.getOrNull(selectedFloorIdx) ?: return@setOnClickListener
        val targetList = targetFloor.document.getNameListForRole(selectedRole)
        if (targetList.any { it.equals(newName, ignoreCase = true) }) {
            Toast.makeText(this, "Already exists in ${targetFloor.floorName}", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }
        targetList.add(newName)
        saveDocumentState()
        nameInput.setText("")
        refreshSelectionUi()
    }

    listView.setOnItemLongClickListener { _, _, position, _ ->
        val existingName = displayedNames.getOrNull(position) ?: return@setOnItemLongClickListener true
        showEditExistingNameDialog(
            currentName = existingName,
            currentFloorIdx = selectedFloorIdx,
            currentRole = selectedRole,
            onUpdated = {
                refreshSelectionUi()
            }
        )
        true
    }

    container.addView(roleLabel)
    container.addView(roleScroll)
    container.addView(floorLabel)
    container.addView(floorScroll)
    container.addView(inputRow)
    container.addView(listHeaderLabel)
    container.addView(listCard)

    refreshSelectionUi()

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Add & Manage Names")
        .setView(container)
        .setPositiveButton("Done") { _, _ ->
            saveDocumentState()
        }
    showPremiumDialog(builder)
}

internal fun MainActivity.showEditExistingNameDialog(
    currentName: String,
    currentFloorIdx: Int,
    currentRole: AssignmentMode,
    onUpdated: () -> Unit
) {
    val currentFloor = workspace.floors.getOrNull(currentFloorIdx) ?: return
    val currentRoleLabel = roleDisplayName(currentRole)

    var editedFloorIdx = currentFloorIdx
    var editedRole = currentRole

    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    val infoBadge = TextView(this).apply {
        text = "Current: ${currentFloor.floorName} • $currentRoleLabel"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor("#1E3A8A"))
        background = roundedBackground(MainActivity.INDIGO_SOFT, MainActivity.INDIGO_BORDER, radiusDp = 12f, strokeDp = 1f)
        setPadding(dpInt(12f), dpInt(8f), dpInt(12f), dpInt(8f))
    }

    val nameLabel = TextView(this).apply {
        text = "Edit Name:"
        textSize = 11.5f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(4f))
    }

    val editNameInput = EditText(this).apply {
        stylePremiumInput(this, "Enter name")
        setText(currentName)
    }

    val roleLabel = TextView(this).apply {
        text = "Change Role:"
        textSize = 11.5f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(6f))
    }

    val roleScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
    }
    val roleRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }

    val salesmanChip = TextView(this).apply {
        text = "Salesman"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dpInt(14f), dpInt(8f), dpInt(14f), dpInt(8f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, 0, dpInt(6f), 0)
        layoutParams = lp
    }

    val semiSalesmanChip = TextView(this).apply {
        text = "Semi Salesman"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dpInt(14f), dpInt(8f), dpInt(14f), dpInt(8f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, 0, dpInt(6f), 0)
        layoutParams = lp
    }

    val helperChip = TextView(this).apply {
        text = "Helper"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dpInt(14f), dpInt(8f), dpInt(14f), dpInt(8f))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    roleRow.addView(salesmanChip)
    roleRow.addView(semiSalesmanChip)
    roleRow.addView(helperChip)
    roleScroll.addView(roleRow)

    val floorLabel = TextView(this).apply {
        text = "Change Floor:"
        textSize = 11.5f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(6f))
    }

    val floorScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
    }
    val floorRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }
    floorScroll.addView(floorRow)

    fun styleChip(chip: TextView, active: Boolean, activeColorHex: String) {
        chip.setTextColor(Color.parseColor(if (active) MainActivity.SURFACE_WHITE else MainActivity.SLATE_INK))
        chip.background = roundedBackground(
            fillHex = if (active) activeColorHex else MainActivity.SURFACE_PILL,
            strokeHex = if (active) activeColorHex else MainActivity.BORDER_HAIRLINE,
            radiusDp = 14f,
            strokeDp = 1f
        )
    }

    fun refreshEditChips() {
        styleChip(salesmanChip, editedRole == AssignmentMode.SALESMAN, MainActivity.INDIGO_ACCENT)
        styleChip(semiSalesmanChip, editedRole == AssignmentMode.SEMI_SALESMAN, MainActivity.AMBER_ACCENT)
        styleChip(helperChip, editedRole == AssignmentMode.HELPER, MainActivity.TEAL_PDF)

        floorRow.removeAllViews()
        for (i in workspace.floors.indices) {
            val fl = workspace.floors[i]
            val active = i == editedFloorIdx
            val chip = TextView(this).apply {
                text = fl.floorName
                textSize = 12f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setTextColor(Color.parseColor(if (active) MainActivity.SURFACE_WHITE else MainActivity.SLATE_INK))
                background = roundedBackground(
                    fillHex = if (active) MainActivity.INDIGO_ACCENT else MainActivity.SURFACE_PILL,
                    strokeHex = if (active) MainActivity.INDIGO_ACCENT else MainActivity.BORDER_HAIRLINE,
                    radiusDp = 13f,
                    strokeDp = 1f
                )
                setPadding(dpInt(13f), dpInt(7f), dpInt(13f), dpInt(7f))
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(0, 0, dpInt(6f), 0)
                layoutParams = lp
                setOnClickListener {
                    editedFloorIdx = i
                    refreshEditChips()
                }
            }
            floorRow.addView(chip)
        }
    }

    salesmanChip.setOnClickListener {
        editedRole = AssignmentMode.SALESMAN
        refreshEditChips()
    }
    semiSalesmanChip.setOnClickListener {
        editedRole = AssignmentMode.SEMI_SALESMAN
        refreshEditChips()
    }
    helperChip.setOnClickListener {
        editedRole = AssignmentMode.HELPER
        refreshEditChips()
    }

    container.addView(infoBadge)
    container.addView(nameLabel)
    container.addView(editNameInput)
    container.addView(roleLabel)
    container.addView(roleScroll)
    container.addView(floorLabel)
    container.addView(floorScroll)

    refreshEditChips()

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Name Details & Edit")
        .setView(container)
        .setPositiveButton("Update") { _, _ ->
            val updatedText = editNameInput.text.toString().trim()
            if (updatedText.isEmpty()) {
                Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            val oldList = currentFloor.document.getNameListForRole(currentRole)
            val destinationFloor = workspace.floors.getOrNull(editedFloorIdx) ?: return@setPositiveButton
            val destinationList = destinationFloor.document.getNameListForRole(editedRole)

            oldList.remove(currentName)
            if (destinationList.none { it.equals(updatedText, ignoreCase = true) }) {
                destinationList.add(updatedText)
            }

            saveDocumentState()
            onUpdated()
            val destRole = roleDisplayName(editedRole)
            Toast.makeText(
                this,
                "Updated: $updatedText → ${destinationFloor.floorName} ($destRole)",
                Toast.LENGTH_SHORT
            ).show()
        }
        .setNegativeButton("Cancel", null)
        .setNeutralButton("Delete") { _, _ ->
            currentFloor.document.getNameListForRole(currentRole).remove(currentName)
            saveDocumentState()
            onUpdated()
            Toast.makeText(this, "Deleted \"$currentName\"", Toast.LENGTH_SHORT).show()
        }

    val dialog = showPremiumDialog(builder)
    dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.apply {
        setTextColor(Color.parseColor(MainActivity.DANGER_RED))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAllCaps = false
    }
}

internal fun MainActivity.showNameSpinnerDialog(rowIdx: Int, colIdx: Int, mode: AssignmentMode) {
    val doc = tableView.document
    val floorName = workspace.activeFloor.floorName
    val cell = doc.rows.getOrNull(rowIdx)?.cells?.getOrNull(colIdx) ?: return
    val masterList = doc.getNameListForRole(mode)
    val usedNames = doc.getUsedNamesInCheckedColumns(mode, excludeRow = rowIdx, excludeCol = colIdx)

    val availableNames = masterList.filter { it !in usedNames }
    val spinnerItems = mutableListOf("-- Clear Cell --").apply {
        addAll(availableNames)
        if (cell.text.isNotEmpty() && cell.text !in this) {
            add(cell.text)
        }
    }

    val dialogLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(22f), dpInt(12f), dpInt(22f), dpInt(8f))
    }

    val infoLabel = TextView(this).apply {
        text = "$floorName • ${availableNames.size} available (duplicates hidden)"
        textSize = 12f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, 0, 0, dpInt(12f))
    }

    val spinnerWrapper = LinearLayout(this).apply {
        background = roundedBackground(MainActivity.SURFACE_TINT, MainActivity.BORDER_HAIRLINE, radiusDp = 14f, strokeDp = 1.2f)
        setPadding(dpInt(8f), dpInt(4f), dpInt(8f), dpInt(4f))
    }

    val spinner = Spinner(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        adapter = ArrayAdapter(
            this@showNameSpinnerDialog,
            android.R.layout.simple_spinner_dropdown_item,
            spinnerItems
        )
        val currentIdx = spinnerItems.indexOf(cell.text).coerceAtLeast(0)
        setSelection(currentIdx)
    }

    spinnerWrapper.addView(spinner)
    dialogLayout.addView(infoLabel)
    dialogLayout.addView(spinnerWrapper)

    val labelType = roleDisplayName(mode)
    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Select $labelType [R${rowIdx + 1}, C${colIdx + 1}]")
        .setView(dialogLayout)
        .setPositiveButton("Set Name") { _, _ ->
            val chosen = spinner.selectedItem?.toString().orEmpty()
            if (chosen == "-- Clear Cell --") {
                cell.text = ""
            } else {
                if (chosen in usedNames) {
                    Toast.makeText(this, "Duplicate name is not allowed", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                cell.text = chosen
                cell.isBold = true
            }
            tableView.invalidate()
            saveDocumentState()
        }
        .setNegativeButton("Cancel", null)
    showPremiumDialog(builder)
}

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
