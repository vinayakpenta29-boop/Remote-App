package com.tablecreator.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    internal lateinit var tableView: TableCanvasView
    internal lateinit var statusText: TextView
    internal lateinit var clearSelectionBtn: TextView
    internal lateinit var salesmanSwitch: SwitchMaterial
    internal lateinit var semiSalesmanSwitch: SwitchMaterial
    internal lateinit var helperSwitch: SwitchMaterial
    internal lateinit var dockCard: MaterialCardView
    internal lateinit var eyeToggleBtn: ImageButton
    internal lateinit var floorTabsContainer: LinearLayout
    internal lateinit var floorTabsScroll: HorizontalScrollView

    internal val bottomButtons = mutableListOf<MaterialButton>()
    internal var suppressSwitchCallbacks = false
    internal var isBottomDockVisible = false

    internal var workspace: MultiFloorWorkspace = MultiFloorWorkspace()

    internal val prefs by lazy {
        getSharedPreferences("table_creator_prefs", Context.MODE_PRIVATE)
    }

    // Native Storage Access Framework launchers for Export & Import Backup (no storage permission needed)
    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            writeBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            readAndConfirmBackupFromUri(uri)
        }
    }

    companion object {
        internal const val KEY_SALESMAN_JSON = "salesman_names_json"
        internal const val KEY_HELPER_JSON = "helper_names_json"
        internal const val KEY_TABLE_DOC_JSON = "table_document_json"
        internal const val KEY_FLOORS_WORKSPACE_JSON = "multi_floor_workspace_json"

        internal const val BG_CANVAS = "#F1F5F9"
        internal const val SURFACE_WHITE = "#FFFFFF"
        internal const val SURFACE_TINT = "#F8FAFC"
        internal const val SURFACE_PILL = "#EEF2F6"
        internal const val BORDER_HAIRLINE = "#CBD5E1"
        internal const val SLATE_INK = "#0F172A"
        internal const val SLATE_MUTED = "#64748B"
        internal const val INDIGO_ACCENT = "#2563EB"
        internal const val INDIGO_SOFT = "#EFF6FF"
        internal const val INDIGO_BORDER = "#BFDBFE"
        internal const val TEAL_PDF = "#0F766E"
        internal const val AMBER_ACCENT = "#B45309"
        internal const val DANGER_RED = "#DC2626"

        internal const val PT_PER_CM = 72f / 2.54f
        internal const val A4_LANDSCAPE_WIDTH_PT = 842
        internal const val A4_LANDSCAPE_HEIGHT_PT = 595
    }

    internal fun launchBackupExportPicker() {
        saveDocumentState()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        exportBackupLauncher.launch("TableCreator_Backup_$stamp.json")
    }

    internal fun launchBackupImportPicker() {
        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(BG_CANVAS))
        }

        // 1. Rounded Floating Top Header Card
        val topCard = MaterialCardView(this).apply {
            setCardBackgroundColor(Color.parseColor(SURFACE_WHITE))
            radius = dp(22f)
            cardElevation = dp(2f)
            strokeWidth = dpInt(1f)
            strokeColor = Color.parseColor(BORDER_HAIRLINE)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(dpInt(12f), dpInt(10f), dpInt(12f), dpInt(6f))
            layoutParams = lp
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dpInt(18f), dpInt(12f), dpInt(12f), dpInt(12f))
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val appTitle = TextView(this).apply {
            text = "Table Creator"
            setTextColor(Color.parseColor(SLATE_INK))
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val appSubtitle = TextView(this).apply {
            text = "Multi-Floor Roster & Sheet Studio"
            setTextColor(Color.parseColor(SLATE_MUTED))
            textSize = 11f
        }

        titleBlock.addView(appTitle)
        titleBlock.addView(appSubtitle)

        eyeToggleBtn = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_view)
            contentDescription = "Toggle Bottom Tools"
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dpInt(8f), dpInt(8f), dpInt(8f), dpInt(8f))
            val sizePx = dpInt(38f)
            val lp = LinearLayout.LayoutParams(sizePx, sizePx)
            lp.setMargins(dpInt(6f), 0, dpInt(8f), 0)
            layoutParams = lp
            setOnClickListener {
                isBottomDockVisible = !isBottomDockVisible
                updateBottomDockVisibility()
            }
        }

        val exportBtn = MaterialButton(this).apply {
            text = "Export PDF"
            textSize = 12f
            isAllCaps = false
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor(TEAL_PDF))
            cornerRadius = dpInt(16f)
            setOnClickListener { showExportMenu(this) }
        }

        val menuBtn = TextView(this).apply {
            text = "⋮"
            textSize = 20f
            setTextColor(Color.parseColor(SLATE_INK))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(SURFACE_PILL))
                setStroke(dpInt(1f), Color.parseColor(BORDER_HAIRLINE))
            }
            val sizePx = dpInt(38f)
            val lp = LinearLayout.LayoutParams(sizePx, sizePx)
            lp.setMargins(dpInt(8f), 0, 0, 0)
            layoutParams = lp
            setOnClickListener { showTopOverflowMenu(this) }
        }

        topBar.addView(titleBlock)
        topBar.addView(eyeToggleBtn)
        topBar.addView(exportBtn)
        topBar.addView(menuBtn)
        topCard.addView(topBar)
        root.addView(topCard)

        // 2. Floor Selector Strip Card
        val floorCard = MaterialCardView(this).apply {
            setCardBackgroundColor(Color.parseColor(SURFACE_WHITE))
            radius = dp(18f)
            cardElevation = dp(1.5f)
            strokeWidth = dpInt(1f)
            strokeColor = Color.parseColor(BORDER_HAIRLINE)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(dpInt(12f), 0, dpInt(12f), dpInt(6f))
            layoutParams = lp
        }

        floorTabsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        floorTabsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpInt(10f), dpInt(7f), dpInt(10f), dpInt(7f))
        }
        floorTabsScroll.addView(floorTabsContainer)
        floorCard.addView(floorTabsScroll)
        root.addView(floorCard)

        // 3. Rounded Salesman, Semi Salesman & Helper Toggle Card
        val toggleCard = MaterialCardView(this).apply {
            setCardBackgroundColor(Color.parseColor(SURFACE_WHITE))
            radius = dp(20f)
            cardElevation = dp(1.5f)
            strokeWidth = dpInt(1f)
            strokeColor = Color.parseColor(BORDER_HAIRLINE)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(dpInt(12f), 0, dpInt(12f), dpInt(6f))
            layoutParams = lp
        }

        val toggleScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }

        val toggleBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dpInt(14f), dpInt(4f), dpInt(14f), dpInt(4f))
            gravity = Gravity.CENTER_VERTICAL
        }

        val trackStates = ColorStateList(
            arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf()
            ),
            intArrayOf(
                Color.parseColor("#93C5FD"),
                Color.parseColor("#CBD5E1")
            )
        )

        val thumbStates = ColorStateList(
            arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf()
            ),
            intArrayOf(
                Color.parseColor(INDIGO_ACCENT),
                Color.parseColor("#F8FAFC")
            )
        )

        salesmanSwitch = SwitchMaterial(this).apply {
            text = "Salesman"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(SLATE_INK))
            thumbTintList = thumbStates
            trackTintList = trackStates
            setOnCheckedChangeListener { _, isChecked ->
                if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
                suppressSwitchCallbacks = true
                if (isChecked) {
                    semiSalesmanSwitch.isChecked = false
                    helperSwitch.isChecked = false
                    tableView.assignmentMode = AssignmentMode.SALESMAN
                } else {
                    tableView.assignmentMode = AssignmentMode.NONE
                }
                suppressSwitchCallbacks = false
                updateToolbarEnabledState()
                updateStatus()
            }
        }

        val divider1 = View(this).apply {
            setBackgroundColor(Color.parseColor(BORDER_HAIRLINE))
            val lp = LinearLayout.LayoutParams(dpInt(1f), dpInt(22f))
            lp.setMargins(dpInt(10f), 0, dpInt(10f), 0)
            layoutParams = lp
        }

        semiSalesmanSwitch = SwitchMaterial(this).apply {
            text = "Semi Salesman"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(SLATE_INK))
            thumbTintList = thumbStates
            trackTintList = trackStates
            setOnCheckedChangeListener { _, isChecked ->
                if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
                suppressSwitchCallbacks = true
                if (isChecked) {
                    salesmanSwitch.isChecked = false
                    helperSwitch.isChecked = false
                    tableView.assignmentMode = AssignmentMode.SEMI_SALESMAN
                } else {
                    tableView.assignmentMode = AssignmentMode.NONE
                }
                suppressSwitchCallbacks = false
                updateToolbarEnabledState()
                updateStatus()
            }
        }

        val divider2 = View(this).apply {
            setBackgroundColor(Color.parseColor(BORDER_HAIRLINE))
            val lp = LinearLayout.LayoutParams(dpInt(1f), dpInt(22f))
            lp.setMargins(dpInt(10f), 0, dpInt(10f), 0)
            layoutParams = lp
        }

        helperSwitch = SwitchMaterial(this).apply {
            text = "Helper"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(SLATE_INK))
            thumbTintList = thumbStates
            trackTintList = trackStates
            setOnCheckedChangeListener { _, isChecked ->
                if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
                suppressSwitchCallbacks = true
                if (isChecked) {
                    salesmanSwitch.isChecked = false
                    semiSalesmanSwitch.isChecked = false
                    tableView.assignmentMode = AssignmentMode.HELPER
                } else {
                    tableView.assignmentMode = AssignmentMode.NONE
                }
                suppressSwitchCallbacks = false
                updateToolbarEnabledState()
                updateStatus()
            }
        }

        toggleBar.addView(salesmanSwitch)
        toggleBar.addView(divider1)
        toggleBar.addView(semiSalesmanSwitch)
        toggleBar.addView(divider2)
        toggleBar.addView(helperSwitch)
        toggleScroll.addView(toggleBar)
        toggleCard.addView(toggleScroll)
        root.addView(toggleCard)

        // 4. Rounded Status Pill Card
        val statusCard = MaterialCardView(this).apply {
            setCardBackgroundColor(Color.parseColor(INDIGO_SOFT))
            radius = dp(16f)
            cardElevation = 0f
            strokeWidth = dpInt(1f)
            strokeColor = Color.parseColor(INDIGO_BORDER)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(dpInt(12f), 0, dpInt(12f), dpInt(8f))
            layoutParams = lp
        }

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpInt(16f), dpInt(7f), dpInt(12f), dpInt(7f))
        }

        statusText = TextView(this).apply {
            setTextColor(Color.parseColor("#1E3A8A"))
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        clearSelectionBtn = TextView(this).apply {
            text = "Clear"
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = roundedBackground("#2563EB", "#1D4ED8", radiusDp = 12f, strokeDp = 0f)
            setPadding(dpInt(10f), dpInt(4f), dpInt(10f), dpInt(4f))
            visibility = View.GONE
            setOnClickListener {
                tableView.clearMultiSelection()
                updateStatus()
            }
        }

        statusRow.addView(statusText)
        statusRow.addView(clearSelectionBtn)
        statusCard.addView(statusRow)
        root.addView(statusCard)

        // 5. Rounded Table Workspace Card
        val canvasCard = MaterialCardView(this).apply {
            setCardBackgroundColor(Color.parseColor(SURFACE_WHITE))
            radius = dp(24f)
            cardElevation = dp(2f)
            strokeWidth = dpInt(1f)
            strokeColor = Color.parseColor(BORDER_HAIRLINE)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            lp.setMargins(dpInt(12f), 0, dpInt(12f), dpInt(8f))
            layoutParams = lp
        }

        val verticalScroll = ScrollView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val horizontalScroll = HorizontalScrollView(this)

        tableView = TableCanvasView(this).apply {
            onCellSelectedListener = { r, c ->
                updateStatus()
                if (assignmentMode != AssignmentMode.NONE && document.isColumnChecked(c, assignmentMode)) {
                    showNameSpinnerDialog(r, c, assignmentMode)
                }
            }
            onHeaderSelectedListener = { c ->
                if (assignmentMode != AssignmentMode.NONE) {
                    saveDocumentState()
                    updateStatus()
                } else {
                    showHeaderEditorDialog(c)
                }
            }
            onSelectionChangedListener = {
                updateStatus()
            }
        }

        loadSavedStateIntoDocument()
        rebuildFloorTabs()

        horizontalScroll.addView(tableView)
        verticalScroll.addView(horizontalScroll)
        canvasCard.addView(verticalScroll)
        root.addView(canvasCard)

        // 6. Rounded Floating Bottom Action Dock (toggled by Eye button)
        dockCard = MaterialCardView(this).apply {
            setCardBackgroundColor(Color.parseColor(SURFACE_WHITE))
            radius = dp(24f)
            cardElevation = dp(4f)
            strokeWidth = dpInt(1f)
            strokeColor = Color.parseColor(BORDER_HAIRLINE)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(dpInt(12f), 0, dpInt(12f), dpInt(10f))
            layoutParams = lp
        }

        val toolbarScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dpInt(10f), dpInt(10f), dpInt(10f), dpInt(10f))
        }

        val actions = listOf(
            "Edit Cell" to { showCellEditorDialog() },
            "Bold Toggle" to { toggleCellBold() },
            "Add Cell" to { addCellBelowSelected() },
            "Remove Cell" to { confirmRemoveSelectedCell() },
            "Fill Color" to { showColorPickerDialog() },
            "Col Width (cm)" to { showColumnWidthDialog() },
            "Row Height (cm)" to { showRowHeightDialog() },
            "Col Rows" to { showColumnRowSplitDialog() },
            "+ Column" to { addColumn() },
            "- Column" to { confirmRemoveColumn() },
            "+ Row" to { addRow() },
            "- Row" to { confirmRemoveRow() },
            "Top Header" to { showTopHeaderDialog() },
            "Borders & Curve" to { showBorderStyleDialog() }
        )

        for ((index, pair) in actions.withIndex()) {
            val (label, action) = pair
            val isPrimaryAction = index == 0
            val btn = MaterialButton(
                this,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setTextColor(
                    if (isPrimaryAction) Color.WHITE else Color.parseColor(SLATE_INK)
                )
                backgroundTintList = ColorStateList.valueOf(
                    if (isPrimaryAction) Color.parseColor(INDIGO_ACCENT)
                    else Color.parseColor(SURFACE_PILL)
                )
                strokeColor = ColorStateList.valueOf(
                    if (isPrimaryAction) Color.parseColor(INDIGO_ACCENT)
                    else Color.parseColor(BORDER_HAIRLINE)
                )
                strokeWidth = dpInt(1f)
                cornerRadius = dpInt(16f)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(dpInt(4f), 0, dpInt(4f), 0)
                layoutParams = lp
                setOnClickListener {
                    if (tableView.assignmentMode == AssignmentMode.NONE) {
                        action()
                    }
                }
            }
            bottomButtons.add(btn)
            toolbar.addView(btn)
        }

        toolbarScroll.addView(toolbar)
        dockCard.addView(toolbarScroll)
        root.addView(dockCard)

        setContentView(root)
        updateBottomDockVisibility()
        updateToolbarEnabledState()
        updateStatus()
    }

    override fun onPause() {
        super.onPause()
        saveDocumentState()
    }

    override fun onStart() {
        super.onStart()
        isBottomDockVisible = false
        updateBottomDockVisibility()
    }

    internal fun rebuildFloorTabs() {
        floorTabsContainer.removeAllViews()

        for (i in workspace.floors.indices) {
            val floor = workspace.floors[i]
            val isSelected = i == workspace.activeFloorIndex

            val pill = TextView(this).apply {
                text = floor.floorName
                textSize = 12.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setTextColor(Color.parseColor(if (isSelected) SURFACE_WHITE else SLATE_INK))
                background = roundedBackground(
                    fillHex = if (isSelected) INDIGO_ACCENT else SURFACE_PILL,
                    strokeHex = if (isSelected) INDIGO_ACCENT else BORDER_HAIRLINE,
                    radiusDp = 14f,
                    strokeDp = 1f
                )
                setPadding(dpInt(14f), dpInt(7f), dpInt(14f), dpInt(7f))
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(0, 0, dpInt(6f), 0)
                layoutParams = lp

                setOnClickListener {
                    switchToFloor(i)
                }
                setOnLongClickListener {
                    showFloorOptionsDialog(i)
                    true
                }
            }
            floorTabsContainer.addView(pill)
        }

        val addFloorPill = TextView(this).apply {
            text = "+ Add Floor"
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setTextColor(Color.parseColor(TEAL_PDF))
            background = roundedBackground(
                fillHex = "#F0FDFA",
                strokeHex = "#99F6E4",
                radiusDp = 14f,
                strokeDp = 1.2f
            )
            setPadding(dpInt(13f), dpInt(7f), dpInt(13f), dpInt(7f))
            setOnClickListener {
                showAddFloorDialog()
            }
        }
        floorTabsContainer.addView(addFloorPill)
    }

    internal fun switchToFloor(index: Int, saveCurrentBeforeSwitch: Boolean = true) {
        if (index !in workspace.floors.indices) return
        if (saveCurrentBeforeSwitch && workspace.activeFloorIndex in workspace.floors.indices) {
            workspace.activeFloor.document = tableView.document
        }
        workspace.activeFloorIndex = index
        val targetFloor = workspace.activeFloor
        targetFloor.document.autoFillSerialNumbers()
        tableView.clearMultiSelection()
        tableView.selectedRow = 0
        tableView.selectedCol = 1.coerceIn(0, targetFloor.document.columns.lastIndex)
        tableView.document = targetFloor.document
        rebuildFloorTabs()
        saveDocumentState()
        updateStatus()
    }

    internal fun updateBottomDockVisibility() {
        dockCard.visibility = if (isBottomDockVisible) View.VISIBLE else View.GONE
        eyeToggleBtn.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            if (isBottomDockVisible) {
                setColor(Color.parseColor(INDIGO_SOFT))
                setStroke(dpInt(1.2f), Color.parseColor(INDIGO_ACCENT))
            } else {
                setColor(Color.parseColor(SURFACE_PILL))
                setStroke(dpInt(1f), Color.parseColor(BORDER_HAIRLINE))
            }
        }
        eyeToggleBtn.setColorFilter(
            Color.parseColor(if (isBottomDockVisible) INDIGO_ACCENT else SLATE_MUTED)
        )
        eyeToggleBtn.alpha = if (isBottomDockVisible) 1.0f else 0.65f
    }

    internal fun saveDocumentState() {
        if (workspace.floors.isNotEmpty() && workspace.activeFloorIndex in workspace.floors.indices) {
            workspace.activeFloor.document = tableView.document
        }
        prefs.edit()
            .putString(KEY_FLOORS_WORKSPACE_JSON, workspace.toJsonString())
            .putString(KEY_TABLE_DOC_JSON, tableView.document.toJsonString())
            .apply()
    }

    private fun loadSavedStateIntoDocument() {
        val savedWorkspaceJson = prefs.getString(KEY_FLOORS_WORKSPACE_JSON, null)
        val restoredWorkspace = savedWorkspaceJson?.let { MultiFloorWorkspace.fromJsonString(it) }

        if (restoredWorkspace != null && restoredWorkspace.floors.isNotEmpty()) {
            workspace = restoredWorkspace
        } else {
            val legacyDoc = prefs.getString(KEY_TABLE_DOC_JSON, null)
                ?.let { TableDocument.fromJsonString(it) }
                ?: TableDocument.createSampleLikeImage()

            if (legacyDoc.salesmanNames.isEmpty()) {
                readNamesFromPrefs(KEY_SALESMAN_JSON)?.let { legacyDoc.salesmanNames.addAll(it) }
            }
            if (legacyDoc.helperNames.isEmpty()) {
                readNamesFromPrefs(KEY_HELPER_JSON)?.let { legacyDoc.helperNames.addAll(it) }
            }

            workspace = MultiFloorWorkspace(
                floors = mutableListOf(FloorSheet(floorName = "4th Floor", document = legacyDoc)),
                activeFloorIndex = 0
            )
        }

        val currentDoc = workspace.activeFloor.document
        currentDoc.autoFillSerialNumbers()
        tableView.document = currentDoc
        saveDocumentState()
    }

    private fun readNamesFromPrefs(key: String): List<String>? {
        val rawJson = prefs.getString(key, null) ?: return null
        return try {
            val array = JSONArray(rawJson)
            val result = mutableListOf<String>()
            for (i in 0 until array.length()) {
                val item = array.optString(i, "").trim()
                if (item.isNotEmpty()) {
                    result.add(item)
                }
            }
            result
        } catch (_: Exception) {
            null
        }
    }

    private fun showTopOverflowMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, "Add Names")
        popup.menu.add(0, 2, 1, "Add / Manage Floors")
        popup.menu.add(0, 3, 2, "Floor Notes")
        popup.menu.add(0, 4, 3, "Backup & Restore")
        popup.menu.add(0, 5, 4, "App Guide & Info")
        popup.menu.add(0, 6, 5, "Reset Current Floor Table")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> {
                    showUnifiedAddNamesDialog()
                    true
                }
                2 -> {
                    showAddFloorDialog()
                    true
                }
                3 -> {
                    showFloorNotesDialog()
                    true
                }
                4 -> {
                    showBackupRestoreDialog()
                    true
                }
                5 -> {
                    showAppInformationDialog()
                    true
                }
                6 -> {
                    confirmResetTable()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }


    private fun updateToolbarEnabledState() {
        val enabled = tableView.assignmentMode == AssignmentMode.NONE
        for (btn in bottomButtons) {
            btn.isEnabled = enabled
            btn.alpha = if (enabled) 1.0f else 0.4f
        }
    }

    internal fun updateStatus() {
        val doc = tableView.document
        val r = tableView.selectedRow
        val c = tableView.selectedCol
        val colW = doc.columns.getOrNull(c)?.widthCm ?: 0f
        val rowH = tableView.getEffectiveRowHeightCm(c)
        val colRows = doc.getRowCountForColumn(c)
        val floorTitle = workspace.activeFloor.floorName

        clearSelectionBtn.visibility = if (tableView.isMultiSelectMode) View.VISIBLE else View.GONE

        statusText.text = when {
            tableView.assignmentMode == AssignmentMode.SALESMAN -> {
                val checked = if (doc.isColumnChecked(c, AssignmentMode.SALESMAN)) "CHECKED" else "UNCHECKED"
                "$floorTitle • Salesman mode • Col ${c + 1} is $checked"
            }
            tableView.assignmentMode == AssignmentMode.SEMI_SALESMAN -> {
                val checked = if (doc.isColumnChecked(c, AssignmentMode.SEMI_SALESMAN)) "CHECKED" else "UNCHECKED"
                "$floorTitle • Semi Salesman mode • Col ${c + 1} is $checked"
            }
            tableView.assignmentMode == AssignmentMode.HELPER -> {
                val checked = if (doc.isColumnChecked(c, AssignmentMode.HELPER)) "CHECKED" else "UNCHECKED"
                "$floorTitle • Helper mode • Col ${c + 1} is $checked"
            }
            tableView.isMultiSelectMode -> {
                "$floorTitle • ${tableView.multiSelectedCells.size} cells selected • Tap Bold Toggle"
            }
            else -> String.format(
                Locale.US,
                "%s • R%d/%d, C%d • W:%.2fcm • H:%.2fcm",
                floorTitle, r + 1, colRows, c + 1, colW, rowH
            )
        }
    }

    private fun toggleCellBold() {
        val doc = tableView.document
        if (tableView.isMultiSelectMode && tableView.multiSelectedCells.isNotEmpty()) {
            val targets = tableView.multiSelectedCells.mapNotNull { (r, c) ->
                doc.rows.getOrNull(r)?.cells?.getOrNull(c)
            }
            if (targets.isEmpty()) return
            val makeBold = targets.any { !it.isBold }
            targets.forEach { it.isBold = makeBold }
            tableView.invalidate()
            saveDocumentState()
            Toast.makeText(
                this,
                if (makeBold) "Bolded ${targets.size} cells" else "Unbolded ${targets.size} cells",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val cell = doc.rows
            .getOrNull(tableView.selectedRow)?.cells
            ?.getOrNull(tableView.selectedCol) ?: return
        cell.isBold = !cell.isBold
        tableView.invalidate()
        saveDocumentState()
    }

        private fun addCellBelowSelected() {
        val doc = tableView.document
        val r = tableView.selectedRow
        val c = tableView.selectedCol
        val activeRows = doc.getRowCountForColumn(c)

        if (doc.isSerialColumn(c)) {
            Toast.makeText(this, "Serial number column auto-updates", Toast.LENGTH_SHORT).show()
            return
        }
        if (r >= activeRows - 1) {
            Toast.makeText(this, "Already at the bottom row of this column", Toast.LENGTH_SHORT).show()
            return
        }

        doc.addCellBelowAndShiftDown(r, c)
        tableView.clearMultiSelection()
        tableView.selectedRow = r + 1
        tableView.invalidate()
        saveDocumentState()
        updateStatus()
        Toast.makeText(this, "Added blank cell at [R${r + 2}, C${c + 1}]", Toast.LENGTH_SHORT).show()
    }

    private fun confirmRemoveSelectedCell() {
        val doc = tableView.document
        if (tableView.isMultiSelectMode && tableView.multiSelectedCells.isNotEmpty()) {
            val count = tableView.multiSelectedCells.size
            val builder = MaterialAlertDialogBuilder(this)
                .setTitle("Remove $count Selected Cells?")
                .setMessage("This will delete the selected cell values and shift cells below them upward in their columns.")
                .setPositiveButton("Remove") { _, _ ->
                    val sortedTargets = tableView.multiSelectedCells.sortedWith(
                        compareBy<Pair<Int, Int>> { it.second }.thenByDescending { it.first }
                    )
                    for ((r, c) in sortedTargets) {
                        doc.removeCellAndShiftUp(r, c)
                    }
                    tableView.clearMultiSelection()
                    tableView.invalidate()
                    saveDocumentState()
                    updateStatus()
                    Toast.makeText(this, "Removed $count cells & shifted column up", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
            showPremiumDialog(builder, isDestructive = true)
            return
        }

        val r = tableView.selectedRow
        val c = tableView.selectedCol
        val cellText = doc.rows.getOrNull(r)?.cells?.getOrNull(c)?.text?.trim().orEmpty()
        val detail = if (cellText.isNotEmpty()) " (\"$cellText\")" else ""

        val builder = MaterialAlertDialogBuilder(this)
            .setTitle("Remove Cell [R${r + 1}, C${c + 1}]?")
            .setMessage("Delete this cell$detail and shift cells below it upward in this column?")
            .setPositiveButton("Remove") { _, _ ->
                doc.removeCellAndShiftUp(r, c)
                tableView.invalidate()
                saveDocumentState()
                updateStatus()
                Toast.makeText(this, "Removed cell [R${r + 1}, C${c + 1}]", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
        showPremiumDialog(builder, isDestructive = true)
    }

    private fun addColumn() {
        val doc = tableView.document
        val newColNum = doc.columns.size + 1
        val defaultRowsForNewCol = doc.rows.size.coerceAtLeast(1)
        doc.columns.add(ColumnConfig("Col $newColNum", 2.5f, rowCount = defaultRowsForNewCol))
        doc.rows.forEach { it.cells.add(CellData("")) }
        doc.autoFillSerialNumbers()
        tableView.requestLayout()
        tableView.invalidate()
        saveDocumentState()
    }

    private fun confirmRemoveColumn() {
        val doc = tableView.document
        if (doc.columns.size <= 1) {
            Toast.makeText(this, "At least 1 column is required", Toast.LENGTH_SHORT).show()
            return
        }
        val idx = tableView.selectedCol.coerceIn(0, doc.columns.lastIndex)
        val colName = doc.columns[idx].headerText

        val builder = MaterialAlertDialogBuilder(this)
            .setTitle("Remove Column ${idx + 1} (\"$colName\")?")
            .setMessage("This will permanently delete the entire \"$colName\" column and all data inside it.")
            .setPositiveButton("Remove") { _, _ ->
                doc.columns.removeAt(idx)
                doc.rows.forEach { if (idx < it.cells.size) it.cells.removeAt(idx) }
                tableView.selectedCol = (idx - 1).coerceAtLeast(0)
                tableView.clearMultiSelection()
                tableView.requestLayout()
                tableView.invalidate()
                saveDocumentState()
                updateStatus()
                Toast.makeText(this, "Removed column \"$colName\"", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
        showPremiumDialog(builder, isDestructive = true)
    }

    private fun addRow() {
        val doc = tableView.document
        if (doc.useCustomColumnRows) {
            val c = tableView.selectedCol.coerceIn(0, doc.columns.lastIndex)
            val nextCount = doc.getRowCountForColumn(c) + 1
            doc.applyColumnRowRange(c, c, nextCount)
        } else {
            val cells = MutableList(doc.columns.size) { CellData("") }
            doc.rows.add(RowConfig(0.68f, cells))
            doc.columns.forEach { it.rowCount = doc.rows.size }
            doc.autoFillSerialNumbers()
        }
        tableView.requestLayout()
        tableView.invalidate()
        saveDocumentState()
        updateStatus()
    }

    private fun confirmRemoveRow() {
        val doc = tableView.document
        if (doc.useCustomColumnRows) {
            val c = tableView.selectedCol.coerceIn(0, doc.columns.lastIndex)
            val currentCount = doc.getRowCountForColumn(c)
            if (currentCount <= 1) {
                Toast.makeText(this, "At least 1 row is required", Toast.LENGTH_SHORT).show()
                return
            }
            val colName = doc.columns[c].headerText
            val builder = MaterialAlertDialogBuilder(this)
                .setTitle("Reduce Col ${c + 1} (\"$colName\") to ${currentCount - 1} Rows?")
                .setMessage("This will reduce \"$colName\" from $currentCount rows to ${currentCount - 1} equal-height rows.")
                .setPositiveButton("Remove") { _, _ ->
                    doc.applyColumnRowRange(c, c, currentCount - 1)
                    tableView.selectedRow = tableView.selectedRow.coerceIn(0, (currentCount - 2).coerceAtLeast(0))
                    tableView.clearMultiSelection()
                    tableView.requestLayout()
                    tableView.invalidate()
                    saveDocumentState()
                    updateStatus()
                }
                .setNegativeButton("Cancel", null)
            showPremiumDialog(builder, isDestructive = true)
            return
        }

        if (doc.rows.size <= 1) {
            Toast.makeText(this, "At least 1 row is required", Toast.LENGTH_SHORT).show()
            return
        }
        val idx = tableView.selectedRow.coerceIn(0, doc.rows.lastIndex)

        val builder = MaterialAlertDialogBuilder(this)
            .setTitle("Remove Row ${idx + 1}?")
            .setMessage("This will permanently delete Row ${idx + 1} across all columns.")
            .setPositiveButton("Remove") { _, _ ->
                doc.rows.removeAt(idx)
                doc.columns.forEach { it.rowCount = doc.rows.size }
                doc.autoFillSerialNumbers()
                tableView.selectedRow = (idx - 1).coerceAtLeast(0)
                tableView.clearMultiSelection()
                tableView.requestLayout()
                tableView.invalidate()
                saveDocumentState()
                updateStatus()
                Toast.makeText(this, "Removed Row ${idx + 1}", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
        showPremiumDialog(builder, isDestructive = true)
    }
}
