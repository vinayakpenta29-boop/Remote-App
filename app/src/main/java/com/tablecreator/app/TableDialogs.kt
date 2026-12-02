package com.tablecreator.app

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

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

internal fun roleDisplayName(role: AssignmentMode): String = when (role) {
    AssignmentMode.SALESMAN -> "Salesman"
    AssignmentMode.SEMI_SALESMAN -> "Semi Salesman"
    AssignmentMode.HELPER -> "Helper"
    AssignmentMode.NONE -> "Salesman"
}

internal fun TableDocument.getNameListForRole(role: AssignmentMode): MutableList<String> = when (role) {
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

internal fun MainActivity.showFloorNotesDialog() {
    saveDocumentState()

    var selectedFloorIdx = workspace.activeFloorIndex.coerceIn(0, workspace.floors.lastIndex)

    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(20f), dpInt(10f), dpInt(20f), dpInt(8f))
    }

    // 1. Floor Pill Selector so you can view/edit notes for any floor
    val floorLabel = TextView(this).apply {
        text = "Select Floor Notes:"
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, 0, 0, dpInt(6f))
    }

    val floorScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
    }
    val floorRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }
    floorScroll.addView(floorRow)

    // 2. One-tap helper button to paste current floor's exact dimensions into notes
    val insertSpecsBtn = MaterialButton(this).apply {
        text = "+ Paste Current Col Widths & Row Heights"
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
        lp.setMargins(0, dpInt(10f), 0, dpInt(8f))
        layoutParams = lp
    }

    // 3. Multi-line Notes Input Box (purely notes; never modifies table data)
    val notesInput = EditText(this).apply {
        stylePremiumInput(this, "Write row heights, column widths, or reminders here...")
        minLines = 7
        maxLines = 12
        gravity = Gravity.TOP or Gravity.START
        isSingleLine = false
        inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    }

    val helperCaption = TextView(this).apply {
        text = "Saved separately per floor • Notes never modify your table."
        textSize = 11f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(dpInt(4f), dpInt(6f), 0, 0)
    }

    fun saveDraftToSelectedFloor() {
        workspace.floors.getOrNull(selectedFloorIdx)?.notes = notesInput.text.toString()
        saveDocumentState()
    }

    fun refreshFloorNotesUi() {
        floorRow.removeAllViews()
        for (i in workspace.floors.indices) {
            val fl = workspace.floors[i]
            val active = i == selectedFloorIdx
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
                    saveDraftToSelectedFloor()
                    selectedFloorIdx = i
                    refreshFloorNotesUi()
                }
            }
            floorRow.addView(chip)
        }

        val targetFloor = workspace.floors.getOrNull(selectedFloorIdx) ?: return
        notesInput.hint = "Write notes for ${targetFloor.floorName} (e.g. Col widths, Row heights)..."
        notesInput.setText(targetFloor.notes)
        notesInput.setSelection(notesInput.text.length)
    }

    insertSpecsBtn.setOnClickListener {
        val targetFloor = workspace.floors.getOrNull(selectedFloorIdx) ?: return@setOnClickListener
        val doc = targetFloor.document
        val totalHeightCm = doc.rows.sumOf { it.heightCm.toDouble() }.toFloat()

        val sb = StringBuilder()
        sb.appendLine("--- ${targetFloor.floorName} Specs ---")
        sb.appendLine("Columns: ${doc.columns.size} | Total Rows: ${doc.rows.size}")
        doc.columns.forEachIndexed { idx, col ->
            val colRows = doc.getRowCountForColumn(idx)
            val effRowH = if (doc.useCustomColumnRows) {
                totalHeightCm / colRows.coerceAtLeast(1)
            } else {
                doc.rows.firstOrNull()?.heightCm ?: 0.68f
            }
            sb.appendLine(
                String.format(
                    Locale.US,
                    "C%d (%s): W=%.2fcm, %d rows (H=%.2fcm)",
                    idx + 1,
                    col.headerText.ifBlank { "-" },
                    col.widthCm,
                    colRows,
                    effRowH
                )
            )
        }

        val existing = notesInput.text.toString().trimEnd()
        val combined = if (existing.isEmpty()) sb.toString().trimEnd() else "$existing\n\n${sb.toString().trimEnd()}"
        notesInput.setText(combined)
        notesInput.setSelection(notesInput.text.length)
        saveDraftToSelectedFloor()
    }

    container.addView(floorLabel)
    container.addView(floorScroll)
    container.addView(insertSpecsBtn)
    container.addView(notesInput)
    container.addView(helperCaption)

    refreshFloorNotesUi()

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Floor Notes")
        .setView(container)
        .setPositiveButton("Save Notes") { _, _ ->
            saveDraftToSelectedFloor()
            val name = workspace.floors.getOrNull(selectedFloorIdx)?.floorName ?: "Floor"
            Toast.makeText(this, "Saved notes for $name", Toast.LENGTH_SHORT).show()
        }
        .setNegativeButton("Close") { _, _ ->
            saveDraftToSelectedFloor()
        }
    showPremiumDialog(builder)
}

