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
import org.json.JSONArray
import org.json.JSONObject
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

private fun moveOrInsertAtPosition(
    list: MutableList<String>,
    item: String,
    oneBasedPosition: Int?
) {
    val safeIndex = if (oneBasedPosition != null) {
        (oneBasedPosition - 1).coerceIn(0, list.size)
    } else {
        list.size
    }
    list.add(safeIndex, item)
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

    val posInput = EditText(this).apply {
        stylePremiumInput(this, "#")
        inputType = InputType.TYPE_CLASS_NUMBER
        gravity = Gravity.CENTER
        val lp = LinearLayout.LayoutParams(dpInt(54f), ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, 0, dpInt(6f), 0)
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
        lp.setMargins(dpInt(6f), 0, 0, 0)
        layoutParams = lp
    }

    inputRow.addView(posInput)
    inputRow.addView(nameInput)
    inputRow.addView(addBtn)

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

    val rawNamesOrder = mutableListOf<String>()

    fun refreshSelectionUi() {
        styleRolePill(salesmanPill, selectedRole == AssignmentMode.SALESMAN, MainActivity.INDIGO_ACCENT)
        styleRolePill(semiSalesmanPill, selectedRole == AssignmentMode.SEMI_SALESMAN, MainActivity.AMBER_ACCENT)
        styleRolePill(helperPill, selectedRole == AssignmentMode.HELPER, MainActivity.TEAL_PDF)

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

        val targetFloor = workspace.floors.getOrNull(selectedFloorIdx) ?: return
        val sourceList = targetFloor.document.getNameListForRole(selectedRole)

        // Keep exact manual order — never sort by leading numbers inside the name
        val roleText = roleDisplayName(selectedRole)
        nameInput.hint = "Enter $roleText for ${targetFloor.floorName}"
        listHeaderLabel.text = "${targetFloor.floorName} • $roleText List (${sourceList.size}) • Long-press to edit/reorder"

        rawNamesOrder.clear()
        rawNamesOrder.addAll(sourceList)

        displayedNames.clear()
        sourceList.forEachIndexed { idx, name ->
            displayedNames.add("${idx + 1}.  $name")
        }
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
        val manualPos = posInput.text.toString().trim().toIntOrNull()
        moveOrInsertAtPosition(targetList, newName, manualPos)
        saveDocumentState()
        posInput.setText("")
        nameInput.setText("")
        refreshSelectionUi()
    }

    listView.setOnItemLongClickListener { _, _, position, _ ->
        val existingName = rawNamesOrder.getOrNull(position) ?: return@setOnItemLongClickListener true
        showEditExistingNameDialog(
            currentName = existingName,
            currentFloorIdx = selectedFloorIdx,
            currentRole = selectedRole,
            currentPositionOneBased = position + 1,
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
    currentPositionOneBased: Int,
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
        text = "Current: #$currentPositionOneBased • ${currentFloor.floorName} • $currentRoleLabel"
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor("#1E3A8A"))
        background = roundedBackground(MainActivity.INDIGO_SOFT, MainActivity.INDIGO_BORDER, radiusDp = 12f, strokeDp = 1f)
        setPadding(dpInt(12f), dpInt(8f), dpInt(12f), dpInt(8f))
    }

    val posLabel = TextView(this).apply {
        text = "Series Number (1, 2, 3...):"
        textSize = 11.5f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(4f))
    }

    val editPosInput = EditText(this).apply {
        stylePremiumInput(this, "Position number (e.g. 1)")
        inputType = InputType.TYPE_CLASS_NUMBER
        setText(currentPositionOneBased.toString())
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
    container.addView(posLabel)
    container.addView(editPosInput)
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
            val targetPos = editPosInput.text.toString().trim().toIntOrNull()

            oldList.remove(currentName)
            if (destinationList.none { it.equals(updatedText, ignoreCase = true) }) {
                moveOrInsertAtPosition(destinationList, updatedText, targetPos)
            }

            // Immediately replace the old name with the updated name in the table
            var updatedCells = 0
            val targetDoc = currentFloor.document
            for (r in targetDoc.rows.indices) {
                for (c in targetDoc.columns.indices) {
                    val cell = targetDoc.rows[r].cells.getOrNull(c) ?: continue
                    if (cell.text.trim().equals(currentName.trim(), ignoreCase = true)) {
                        cell.text = updatedText
                        updatedCells++
                    }
                }
            }

            tableView.invalidate()
            saveDocumentState()
            onUpdated()
            val destRole = roleDisplayName(editedRole)
            val cellNote = if (updatedCells > 0) " • Updated $updatedCells cell(s) in table" else ""
            Toast.makeText(
                this,
                "Updated #$targetPos: $updatedText → ${destinationFloor.floorName} ($destRole)$cellNote",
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

    val outerScroll = ScrollView(this)
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpInt(18f), dpInt(10f), dpInt(18f), dpInt(8f))
    }

    // 1. Floor Selector Pills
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

    // 2. Capture Current Table Dimensions into the Notes Table
    val captureBtn = MaterialButton(this).apply {
        text = "+ Capture Current Table Specs"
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

    // 3. Summary Badge (Total Columns & Max Rows)
    val summaryBadge = TextView(this).apply {
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor("#1E3A8A"))
        background = roundedBackground(MainActivity.INDIGO_SOFT, MainActivity.INDIGO_BORDER, radiusDp = 12f, strokeDp = 1f)
        setPadding(dpInt(12f), dpInt(8f), dpInt(12f), dpInt(8f))
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, 0, 0, dpInt(8f))
        layoutParams = lp
    }

    // 4. Rounded Card Wrapping the Specs Table (Col | Header | Width | Rows | Height)
    val tableCard = MaterialCardView(this).apply {
        setCardBackgroundColor(Color.parseColor(MainActivity.SURFACE_WHITE))
        radius = dp(14f)
        cardElevation = 0f
        strokeWidth = dpInt(1f)
        strokeColor = Color.parseColor(MainActivity.BORDER_HAIRLINE)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    val tableRowsContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    tableCard.addView(tableRowsContainer)

    // 5. Extra Custom Note Box
    val extraNoteLabel = TextView(this).apply {
        text = "Extra Custom Note:"
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(0, dpInt(12f), 0, dpInt(5f))
    }

    val notesInput = EditText(this).apply {
        stylePremiumInput(this, "Write any extra reminder for this floor...")
        minLines = 2
        maxLines = 5
        gravity = Gravity.TOP or Gravity.START
        isSingleLine = false
        inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    }

    val helperCaption = TextView(this).apply {
        text = "Saved separately per floor • Notes never modify your live table."
        textSize = 11f
        setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
        setPadding(dpInt(4f), dpInt(6f), 0, 0)
    }

    fun makeCellView(
        text: String,
        weight: Float,
        isHeader: Boolean,
        alignCenter: Boolean = true
    ): TextView = TextView(this).apply {
        this.text = text
        textSize = 11.5f
        typeface = Typeface.create(
            Typeface.SANS_SERIF,
            if (isHeader) Typeface.BOLD else Typeface.NORMAL
        )
        setTextColor(Color.parseColor(if (isHeader) MainActivity.SURFACE_WHITE else MainActivity.SLATE_INK))
        gravity = if (alignCenter) Gravity.CENTER else (Gravity.START or Gravity.CENTER_VERTICAL)
        setPadding(dpInt(6f), dpInt(8f), dpInt(6f), dpInt(8f))
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
    }

    fun buildSnapshotJson(floor: FloorSheet): String {
        val doc = floor.document
        val totalHeightCm = doc.rows.sumOf { it.heightCm.toDouble() }.toFloat()
        val colsArr = JSONArray()
        doc.columns.forEachIndexed { idx, col ->
            val colRows = doc.getRowCountForColumn(idx)
            val effRowH = if (doc.useCustomColumnRows) {
                totalHeightCm / colRows.coerceAtLeast(1)
            } else {
                doc.rows.firstOrNull()?.heightCm ?: 0.68f
            }
            colsArr.put(JSONObject().apply {
                put("col", "C${idx + 1}")
                put("header", col.headerText.ifBlank { "-" })
                put("width", String.format(Locale.US, "%.2f cm", col.widthCm))
                put("rows", colRows.toString())
                put("height", String.format(Locale.US, "%.2f cm", effRowH))
            })
        }
        return JSONObject().apply {
            put("totalCols", doc.columns.size)
            put("maxRows", doc.rows.size)
            put("items", colsArr)
        }.toString()
    }

    fun renderSpecsTable(floor: FloorSheet) {
        tableRowsContainer.removeAllViews()

        // Never auto-pull live table sizes; only show what was explicitly captured and locked
        if (floor.specNotesJson.isBlank()) {
            summaryBadge.text = "${floor.floorName} • No Locked Snapshot Yet"
            val emptyMsg = TextView(this).apply {
                text = "Tap '+ Capture Current Table Specs' above to lock this floor's current column widths and row heights."
                textSize = 12f
                setTextColor(Color.parseColor(MainActivity.SLATE_MUTED))
                gravity = Gravity.CENTER
                setPadding(dpInt(16f), dpInt(20f), dpInt(16f), dpInt(20f))
            }
            tableRowsContainer.addView(emptyMsg)
            return
        }

        val rootObj = try {
            JSONObject(floor.specNotesJson)
        } catch (_: Exception) {
            summaryBadge.text = "${floor.floorName} • Saved Snapshot Error"
            return
        }

        val totalCols = rootObj.optInt("totalCols", 0)
        val maxRows = rootObj.optInt("maxRows", 0)
        summaryBadge.text = "${floor.floorName} Locked Snapshot  •  $totalCols Cols  |  $maxRows Max Rows"

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor(MainActivity.INDIGO_ACCENT))
        }
        headerRow.addView(makeCellView("Col", 0.75f, isHeader = true))
        headerRow.addView(makeCellView("Header", 1.75f, isHeader = true, alignCenter = false))
        headerRow.addView(makeCellView("Width", 1.15f, isHeader = true))
        headerRow.addView(makeCellView("Rows", 0.80f, isHeader = true))
        headerRow.addView(makeCellView("Height", 1.15f, isHeader = true))
        tableRowsContainer.addView(headerRow)

        val items = rootObj.optJSONArray("items") ?: JSONArray()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val rowView = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(
                    Color.parseColor(if (i % 2 == 0) MainActivity.SURFACE_WHITE else MainActivity.SURFACE_TINT)
                )
            }
            rowView.addView(makeCellView(item.optString("col"), 0.75f, isHeader = false))
            rowView.addView(makeCellView(item.optString("header"), 1.75f, isHeader = false, alignCenter = false))
            rowView.addView(makeCellView(item.optString("width"), 1.15f, isHeader = false))
            rowView.addView(makeCellView(item.optString("rows"), 0.80f, isHeader = false))
            rowView.addView(makeCellView(item.optString("height"), 1.15f, isHeader = false))

            val divider = View(this).apply {
                setBackgroundColor(Color.parseColor(MainActivity.BORDER_HAIRLINE))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpInt(0.8f))
            }
            tableRowsContainer.addView(divider)
            tableRowsContainer.addView(rowView)
        }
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
        renderSpecsTable(targetFloor)
        notesInput.hint = "Write extra note for ${targetFloor.floorName}..."
        notesInput.setText(targetFloor.notes)
        notesInput.setSelection(notesInput.text.length)
    }

    captureBtn.setOnClickListener {
        val targetFloor = workspace.floors.getOrNull(selectedFloorIdx) ?: return@setOnClickListener
        targetFloor.specNotesJson = buildSnapshotJson(targetFloor)
        saveDocumentState()
        renderSpecsTable(targetFloor)
        Toast.makeText(
            this,
            "Locked ${targetFloor.floorName} table specs! Won't change until you capture again.",
            Toast.LENGTH_SHORT
        ).show()
    }

    container.addView(floorLabel)
    container.addView(floorScroll)
    container.addView(captureBtn)
    container.addView(summaryBadge)
    container.addView(tableCard)
    container.addView(extraNoteLabel)
    container.addView(notesInput)
    container.addView(helperCaption)

    outerScroll.addView(container)
    refreshFloorNotesUi()

    val builder = MaterialAlertDialogBuilder(this)
        .setTitle("Floor Notes")
        .setView(outerScroll)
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
