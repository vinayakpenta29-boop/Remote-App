package com.tablecreator.app

import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AssignmentMode {
    NONE,
    SALESMAN,
    SEMI_SALESMAN,
    HELPER
}

data class CellData(
    var text: String = "",
    var isBold: Boolean = false,
    var bgColor: Int = Color.WHITE,
    var textColor: Int = Color.BLACK,
    var alignCenter: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("text", text)
        put("isBold", isBold)
        put("bgColor", bgColor)
        put("textColor", textColor)
        put("alignCenter", alignCenter)
    }

    companion object {
        fun fromJson(obj: JSONObject): CellData = CellData(
            text = obj.optString("text", ""),
            isBold = obj.optBoolean("isBold", false),
            bgColor = obj.optInt("bgColor", Color.WHITE),
            textColor = obj.optInt("textColor", Color.BLACK),
            alignCenter = obj.optBoolean("alignCenter", false)
        )
    }
}

data class ColumnConfig(
    var headerText: String,
    var widthCm: Float = 2.5f,
    var salesmanChecked: Boolean = false,
    var semiSalesmanChecked: Boolean = false,
    var helperChecked: Boolean = false,
    var rowCount: Int = 25
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("headerText", headerText)
        put("widthCm", widthCm.toDouble())
        put("salesmanChecked", salesmanChecked)
        put("semiSalesmanChecked", semiSalesmanChecked)
        put("helperChecked", helperChecked)
        put("rowCount", rowCount)
    }

    companion object {
        fun fromJson(obj: JSONObject, fallbackRowCount: Int = 25): ColumnConfig = ColumnConfig(
            headerText = obj.optString("headerText", ""),
            widthCm = obj.optDouble("widthCm", 2.5).toFloat(),
            salesmanChecked = obj.optBoolean("salesmanChecked", false),
            semiSalesmanChecked = obj.optBoolean("semiSalesmanChecked", false),
            helperChecked = obj.optBoolean("helperChecked", false),
            rowCount = obj.optInt("rowCount", fallbackRowCount).coerceAtLeast(1)
        )
    }
}

data class RowConfig(
    var heightCm: Float = 0.7f,
    val cells: MutableList<CellData>
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("heightCm", heightCm.toDouble())
        put("cells", JSONArray().apply {
            cells.forEach { put(it.toJson()) }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject): RowConfig {
            val cellList = mutableListOf<CellData>()
            val arr = obj.optJSONArray("cells")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { cellList.add(CellData.fromJson(it)) }
                }
            }
            return RowConfig(
                heightCm = obj.optDouble("heightCm", 0.7).toFloat(),
                cells = cellList
            )
        }
    }
}

data class TableDocument(
    var mainTitle: String = "व्हि. आर. पवार सारीज",
    var showMainTitle: Boolean = true,
    var mainTitleSizeSp: Float = 20f,
    var subHeaderLeft: String = "सेनापतीचे नाव :",
    var subHeaderMiddle: String = "तारीख :",
    var subHeaderRight: String = "/ वार :",
    var showSubHeader: Boolean = true,
    var subHeaderSizeSp: Float = 12f,
    var subHeaderRadiusDp: Float = 12f,
    var borderWidthDp: Float = 1.2f,
    var borderColor: Int = Color.BLACK,
    var tableCornerRadiusDp: Float = 8f,
    var fontSizeSp: Float = 12f,
    var useCustomColumnRows: Boolean = false,
    val salesmanNames: MutableList<String> = mutableListOf(),
    val semiSalesmanNames: MutableList<String> = mutableListOf(),
    val helperNames: MutableList<String> = mutableListOf(),
    val columns: MutableList<ColumnConfig> = mutableListOf(),
    val rows: MutableList<RowConfig> = mutableListOf()
) {
    fun getRowCountForColumn(colIdx: Int): Int {
        val total = rows.size.coerceAtLeast(1)
        if (!useCustomColumnRows) return total
        val col = columns.getOrNull(colIdx) ?: return total
        return col.rowCount.coerceIn(1, total)
    }

    fun ensureRowCapacity(requiredRows: Int) {
        val target = requiredRows.coerceAtLeast(1)
        val defaultHeight = rows.firstOrNull()?.heightCm ?: 0.68f
        while (rows.size < target) {
            rows.add(RowConfig(defaultHeight, MutableList(columns.size) { CellData("") }))
        }
        for (row in rows) {
            while (row.cells.size < columns.size) {
                row.cells.add(CellData(""))
            }
        }
    }

    fun applyNormalTableMode(uniformRowCount: Int = rows.size.coerceAtLeast(1)) {
        useCustomColumnRows = false
        val target = uniformRowCount.coerceAtLeast(1)
        ensureRowCapacity(target)
        while (rows.size > target) {
            rows.removeAt(rows.lastIndex)
        }
        columns.forEach { it.rowCount = target }
        autoFillSerialNumbers()
    }

    fun applyColumnRowRange(startColIdx: Int, endColIdx: Int, newRowCount: Int) {
        if (columns.isEmpty()) return
        val start = startColIdx.coerceIn(0, columns.lastIndex)
        val end = endColIdx.coerceIn(start, columns.lastIndex)
        val clampedCount = newRowCount.coerceIn(1, 100)

        if (!useCustomColumnRows) {
            val currentTotal = rows.size.coerceAtLeast(1)
            columns.forEach { it.rowCount = currentTotal }
            useCustomColumnRows = true
        }

        for (c in start..end) {
            columns[c].rowCount = clampedCount
        }

        val maxNeeded = columns.maxOfOrNull { it.rowCount }?.coerceAtLeast(1) ?: 1
        ensureRowCapacity(maxNeeded)
        while (rows.size > maxNeeded) {
            rows.removeAt(rows.lastIndex)
        }
        autoFillSerialNumbers()
    }

    fun isSerialColumn(colIdx: Int): Boolean {
        val header = columns.getOrNull(colIdx)?.headerText?.trim() ?: return false
        return header == "क्र." || header == "क्र" ||
            header.equals("Sr.", ignoreCase = true) ||
            header.equals("Sr.No.", ignoreCase = true) ||
            header.equals("No.", ignoreCase = true)
    }

    fun autoFillSerialNumbers() {
        for (c in columns.indices) {
            if (isSerialColumn(c)) {
                val activeCount = getRowCountForColumn(c)
                for (r in 0 until activeCount) {
                    val cell = rows.getOrNull(r)?.cells?.getOrNull(c) ?: continue
                    cell.text = (r + 1).toString()
                    cell.alignCenter = true
                }
            }
        }
    }

    fun removeCellAndShiftUp(rowIdx: Int, colIdx: Int) {
        val activeRows = getRowCountForColumn(colIdx)
        if (rowIdx !in 0 until activeRows || colIdx !in columns.indices) return
        if (isSerialColumn(colIdx)) {
            autoFillSerialNumbers()
            return
        }
        for (r in rowIdx until (activeRows - 1)) {
            val currentCell = rows[r].cells.getOrNull(colIdx) ?: continue
            val nextCell = rows[r + 1].cells.getOrNull(colIdx) ?: continue
            currentCell.text = nextCell.text
            currentCell.isBold = nextCell.isBold
            currentCell.bgColor = nextCell.bgColor
            currentCell.textColor = nextCell.textColor
            currentCell.alignCenter = nextCell.alignCenter
        }
        rows.getOrNull(activeRows - 1)?.cells?.getOrNull(colIdx)?.apply {
            text = ""
            isBold = false
            bgColor = Color.WHITE
            textColor = Color.BLACK
            alignCenter = false
        }
        autoFillSerialNumbers()
    }

    fun addCellBelowAndShiftDown(rowIdx: Int, colIdx: Int) {
        val activeRows = getRowCountForColumn(colIdx)
        if (rowIdx !in 0 until activeRows || colIdx !in columns.indices) return
        if (isSerialColumn(colIdx)) {
            autoFillSerialNumbers()
            return
        }

        val insertRow = rowIdx + 1
        if (insertRow >= activeRows) return

        // Shift existing cell values downward from the bottom of the column up to insertRow
        for (r in (activeRows - 1) downTo (insertRow + 1)) {
            val currentCell = rows[r].cells.getOrNull(colIdx) ?: continue
            val prevCell = rows[r - 1].cells.getOrNull(colIdx) ?: continue
            currentCell.text = prevCell.text
            currentCell.isBold = prevCell.isBold
            currentCell.bgColor = prevCell.bgColor
            currentCell.textColor = prevCell.textColor
            currentCell.alignCenter = prevCell.alignCenter
        }

        // Clear the newly inserted cell right below the selected cell
        rows.getOrNull(insertRow)?.cells?.getOrNull(colIdx)?.apply {
            text = ""
            isBold = false
            bgColor = Color.WHITE
            textColor = Color.BLACK
            alignCenter = false
        }
        autoFillSerialNumbers()
    }


    fun isColumnChecked(colIdx: Int, mode: AssignmentMode): Boolean {
        val col = columns.getOrNull(colIdx) ?: return false
        return when (mode) {
            AssignmentMode.SALESMAN -> col.salesmanChecked
            AssignmentMode.SEMI_SALESMAN -> col.semiSalesmanChecked
            AssignmentMode.HELPER -> col.helperChecked
            AssignmentMode.NONE -> false
        }
    }

    fun setColumnChecked(colIdx: Int, mode: AssignmentMode, checked: Boolean) {
        val col = columns.getOrNull(colIdx) ?: return
        when (mode) {
            AssignmentMode.SALESMAN -> col.salesmanChecked = checked
            AssignmentMode.SEMI_SALESMAN -> col.semiSalesmanChecked = checked
            AssignmentMode.HELPER -> col.helperChecked = checked
            AssignmentMode.NONE -> Unit
        }
    }

    fun getUsedNamesInCheckedColumns(mode: AssignmentMode, excludeRow: Int, excludeCol: Int): Set<String> {
        val used = mutableSetOf<String>()
        for (c in columns.indices) {
            if (!isColumnChecked(c, mode)) continue
            val activeRows = getRowCountForColumn(c)
            for (r in 0 until activeRows) {
                if (r == excludeRow && c == excludeCol) continue
                val value = rows.getOrNull(r)?.cells?.getOrNull(c)?.text?.trim().orEmpty()
                if (value.isNotEmpty()) {
                    used.add(value)
                }
            }
        }
        return used
    }

    fun deepCopy(clearCellValues: Boolean = false): TableDocument {
        val copied = fromJsonString(toJsonString()) ?: createSampleLikeImage()
        if (clearCellValues) {
            for (r in copied.rows.indices) {
                for (c in copied.columns.indices) {
                    if (!copied.isSerialColumn(c)) {
                        copied.rows[r].cells.getOrNull(c)?.apply {
                            text = ""
                            isBold = false
                            bgColor = Color.WHITE
                        }
                    }
                }
            }
            copied.autoFillSerialNumbers()
        }
        return copied
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("mainTitle", mainTitle)
        put("showMainTitle", showMainTitle)
        put("mainTitleSizeSp", mainTitleSizeSp.toDouble())
        put("subHeaderLeft", subHeaderLeft)
        put("subHeaderMiddle", subHeaderMiddle)
        put("subHeaderRight", subHeaderRight)
        put("showSubHeader", showSubHeader)
        put("subHeaderSizeSp", subHeaderSizeSp.toDouble())
        put("subHeaderRadiusDp", subHeaderRadiusDp.toDouble())
        put("borderWidthDp", borderWidthDp.toDouble())
        put("borderColor", borderColor)
        put("tableCornerRadiusDp", tableCornerRadiusDp.toDouble())
        put("fontSizeSp", fontSizeSp.toDouble())
        put("useCustomColumnRows", useCustomColumnRows)
        put("salesmanNames", JSONArray().apply { salesmanNames.forEach { put(it) } })
        put("semiSalesmanNames", JSONArray().apply { semiSalesmanNames.forEach { put(it) } })
        put("helperNames", JSONArray().apply { helperNames.forEach { put(it) } })
        put("columns", JSONArray().apply { columns.forEach { put(it.toJson()) } })
        put("rows", JSONArray().apply { rows.forEach { put(it.toJson()) } })
    }

    fun toJsonString(): String = toJsonObject().toString()

    companion object {
        fun fromJsonObject(obj: JSONObject): TableDocument? {
            return try {
                val doc = TableDocument(
                    mainTitle = obj.optString("mainTitle", "व्हि. आर. पवार सारीज"),
                    showMainTitle = obj.optBoolean("showMainTitle", true),
                    mainTitleSizeSp = obj.optDouble("mainTitleSizeSp", 20.0).toFloat(),
                    subHeaderLeft = obj.optString("subHeaderLeft", "सेनापतीचे नाव :"),
                    subHeaderMiddle = obj.optString("subHeaderMiddle", "तारीख :"),
                    subHeaderRight = obj.optString("subHeaderRight", "/ वार :"),
                    showSubHeader = obj.optBoolean("showSubHeader", true),
                    subHeaderSizeSp = obj.optDouble("subHeaderSizeSp", 12.0).toFloat(),
                    subHeaderRadiusDp = obj.optDouble("subHeaderRadiusDp", 12.0).toFloat(),
                    borderWidthDp = obj.optDouble("borderWidthDp", 1.2).toFloat(),
                    borderColor = obj.optInt("borderColor", Color.BLACK),
                    tableCornerRadiusDp = obj.optDouble("tableCornerRadiusDp", 8.0).toFloat(),
                    fontSizeSp = obj.optDouble("fontSizeSp", 12.0).toFloat(),
                    useCustomColumnRows = obj.optBoolean("useCustomColumnRows", false)
                )

                obj.optJSONArray("salesmanNames")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) doc.salesmanNames.add(s)
                    }
                }

                obj.optJSONArray("semiSalesmanNames")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) doc.semiSalesmanNames.add(s)
                    }
                }

                obj.optJSONArray("helperNames")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) doc.helperNames.add(s)
                    }
                }

                obj.optJSONArray("rows")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { doc.rows.add(RowConfig.fromJson(it)) }
                    }
                }

                val fallbackRows = doc.rows.size.coerceAtLeast(1)
                obj.optJSONArray("columns")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { doc.columns.add(ColumnConfig.fromJson(it, fallbackRows)) }
                    }
                }

                if (doc.columns.isEmpty() || doc.rows.isEmpty()) null else doc
            } catch (_: Exception) {
                null
            }
        }

        fun fromJsonString(json: String): TableDocument? {
            return try {
                fromJsonObject(JSONObject(json))
            } catch (_: Exception) {
                null
            }
        }

        fun createSampleLikeImage(): TableDocument {
            val doc = TableDocument()
            val defaultCols = listOf(
                ColumnConfig("क्र.", 1.1f),
                ColumnConfig("सेल्समन", 3.6f, salesmanChecked = true),
                ColumnConfig("वेळ", 1.8f),
                ColumnConfig("क्र.", 1.1f),
                ColumnConfig("हेल्पर", 3.8f, helperChecked = true),
                ColumnConfig("वेळ", 1.8f),
                ColumnConfig("डबा मागवणे", 4.5f),
                ColumnConfig("सेल्समन सुट्टी", 4.5f),
                ColumnConfig("सेल्समन अर्धी सुट्टी", 4.5f)
            )
            doc.columns.addAll(defaultCols)

            for (r in 1..25) {
                val cells = MutableList(defaultCols.size) { colIdx ->
                    when (colIdx) {
                        0, 3 -> CellData(r.toString(), alignCenter = true)
                        else -> CellData("")
                    }
                }
                doc.rows.add(RowConfig(0.68f, cells))
            }

            doc.rows[9].cells[7].apply {
                text = "हेल्पर सुट्टी"
                isBold = true
                bgColor = Color.parseColor("#FFF9DB")
                alignCenter = true
            }
            doc.rows[14].cells[8].apply {
                text = "हेल्पर अर्धी सुट्टी"
                isBold = true
                alignCenter = true
            }
            doc.rows[16].cells[6].apply {
                text = "हेल्पर"
                isBold = true
                bgColor = Color.parseColor("#FFF9DB")
                alignCenter = true
            }
            doc.rows[18].cells[7].apply {
                text = "बाहेर जाणारे"
                isBold = true
                alignCenter = true
            }
            doc.autoFillSerialNumbers()
            return doc
        }
    }
}

data class FloorSheet(
    val id: String = UUID.randomUUID().toString(),
    var floorName: String,
    var document: TableDocument,
    var notes: String = "",
    var specNotesJson: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("floorName", floorName)
        put("document", document.toJsonObject())
        put("notes", notes)
        put("specNotesJson", specNotesJson)
    }

    companion object {
        fun fromJson(obj: JSONObject): FloorSheet? {
            val name = obj.optString("floorName", "").trim().ifEmpty { "Floor" }
            val docObj = obj.optJSONObject("document") ?: return null
            val doc = TableDocument.fromJsonObject(docObj) ?: return null
            return FloorSheet(
                id = obj.optString("id", UUID.randomUUID().toString()),
                floorName = name,
                document = doc,
                notes = obj.optString("notes", ""),
                specNotesJson = obj.optString("specNotesJson", "")
            )
        }
    }
}

data class MultiFloorWorkspace(
    val floors: MutableList<FloorSheet> = mutableListOf(),
    var activeFloorIndex: Int = 0
) {
    val activeFloor: FloorSheet
        get() {
            if (floors.isEmpty()) {
                floors.add(FloorSheet(floorName = "4th Floor", document = TableDocument.createSampleLikeImage()))
            }
            activeFloorIndex = activeFloorIndex.coerceIn(0, floors.lastIndex)
            return floors[activeFloorIndex]
        }

    fun toJsonString(): String = JSONObject().apply {
        put("activeFloorIndex", activeFloorIndex)
        put("floors", JSONArray().apply {
            floors.forEach { put(it.toJson()) }
        })
    }.toString()

    companion object {
        fun fromJsonString(json: String): MultiFloorWorkspace? {
            return try {
                val obj = JSONObject(json)
                val list = mutableListOf<FloorSheet>()
                val arr = obj.optJSONArray("floors")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { FloorSheet.fromJson(it)?.let(list::add) }
                    }
                }
                if (list.isEmpty()) return null
                val idx = obj.optInt("activeFloorIndex", 0).coerceIn(0, list.lastIndex)
                MultiFloorWorkspace(floors = list, activeFloorIndex = idx)
            } catch (_: Exception) {
                null
            }
        }
    }
}
