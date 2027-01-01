package com.yourcollege.graphgenerator

import android.graphics.Rect
import android.graphics.RectF
import com.google.mlkit.vision.text.Text
import kotlin.math.abs

/**
 * Robust Structural-First Table Parser for the Scan Graph Data module.
 *
 * Pipeline:
 *  1. Element extraction + fragment fusion (handwritten digits split by OCR gaps)
 *  2. Row banding — group elements into horizontal bands by overlapping vertical bounds
 *  3. LTR sort — within each band, order elements by [Rect.left]
 *  4. Column alignment — cluster horizontal midpoints into consistent column indices -> N x M matrix
 *  5. Normalization — all bounds mapped to [0.0, 1.0] relative to frame dimensions
 *  6. Numeric gate — regex `^-?\d+(\.\d+)?$` filters OCR noise; `Double.NaN` fills missing cells
 *  7. Stabilization — optional 3-frame buffer (see [Stabilizer]) emits a table only when the
 *     grid dimensions stay static across consecutive frames.
 */
object TableParser {

    private val NUMERIC_REGEX = Regex("^-?\\d+(\\.\\d+)?$")

    /** A parsed grid cell with its normalized [0,1] bounds. */
    data class ParsedCell(
        val text: String,
        val bounds: RectF
    )

    /**
     * Reconstructed 2D matrix.
     *
     * @property headers  top row (axis/series labels)
     * @property rows     numeric data rows; `Double.NaN` marks missing cells
     * @property columnCount  detected column count M
     * @property rowCount     detected data row count N-1
     * @property cells    raw cell grid (text + normalized bounds) for debugging/preview
     */
    data class ParsedTable(
        val headers: List<String>,
        val rows: List<List<Double>>,
        val columnCount: Int,
        val rowCount: Int,
        val cells: List<List<ParsedCell?>>
    ) {
        /** Stability key: only the grid shape is compared across frames. */
        val gridSignature: String get() = "$rowCount x $columnCount"

        /** (X, Y1) pairs aligned row-by-row from the first two columns; skips rows with missing/NaN values. */
        val dataPoints: List<DataPoint> get() = rows.mapNotNull { row ->
            val x = row.getOrNull(0)
            val y = row.getOrNull(1)
            if (x != null && y != null && x.isFinite() && y.isFinite()) {
                DataPoint(x = x, y = y)
            } else {
                null
            }
        }

        /**
         * Converts all detected columns (up to 5 Y-series) into multi-series [EngineeringDataPoint]s.
         * Rows with non-finite X are skipped; missing Y cells fall back to 0.0.
         */
        fun toEngineeringPayload(): Triple<String, List<String>, List<EngineeringDataPoint>> {
            val yCount = (columnCount - 1).coerceIn(1, 5)
            val xTitle = headers.getOrNull(0)?.takeIf { it.isNotBlank() } ?: "X Axis"
            val yLabels = List(yCount) { i ->
                headers.getOrNull(i + 1)?.takeIf { it.isNotBlank() } ?: "Series ${i + 1}"
            }
            val pts = rows.mapNotNull { row ->
                val x = row.getOrNull(0) ?: return@mapNotNull null
                if (!x.isFinite()) return@mapNotNull null
                val ys = List(yCount) { i ->
                    row.getOrNull(i + 1)?.takeIf { it.isFinite() } ?: 0.0
                }
                EngineeringDataPoint(x = x, yValues = ys)
            }
            return Triple(xTitle, yLabels, pts)
        }
    }

    /**
     * 3-frame stability buffer. Only emits a [ParsedTable] when the grid dimensions
     * (rows x columns) are identical across [requiredFrames] consecutive frames.
     */
    class Stabilizer(private val requiredFrames: Int = 3) {
        private val window = ArrayDeque<String>()
        private var lastStable: ParsedTable? = null

        fun push(table: ParsedTable?): ParsedTable? {
            if (table == null || table.rowCount == 0) {
                window.clear()
                lastStable = null
                return null
            }
            window.addLast(table.gridSignature)
            while (window.size > requiredFrames) window.removeFirst()
            if (window.size < requiredFrames) return null
            return if (window.all { it == table.gridSignature }) {
                lastStable = table
                lastStable
            } else {
                null
            }
        }

        fun reset() {
            window.clear()
            lastStable = null
        }
    }

    /** Parses using the union of all recognized element bounds as the frame reference. */
    fun parse(text: Text): ParsedTable? {
        val frame = text.textBlocks
            .flatMap { it.lines }
            .flatMap { it.elements }
            .mapNotNull { it.boundingBox }
            .fold(Rect()) { acc, b -> acc.union(b); acc }
        if (frame.isEmpty) return null
        return parse(text, frame.width(), frame.height())
    }

    /** Parses with explicit frame dimensions for resolution-independent normalization. */
    fun parse(text: Text, frameWidth: Int, frameHeight: Int): ParsedTable? {
        val nodes = toNodes(text)
        if (nodes.isEmpty()) return null

        val frameW = frameWidth.coerceAtLeast(1).toFloat()
        val frameH = frameHeight.coerceAtLeast(1).toFloat()

        // 1. Fragment fusion: merge OCR-split pieces of the same number
        val fused = fuseFragments(nodes)
        if (fused.isEmpty()) return null

        // 2. Row banding by vertical overlap
        val rows = groupIntoRows(fused)
        if (rows.isEmpty()) return null

        // 3. Normalize bounds, 4. cluster columns by horizontal midpoint
        val normalized = rows.map { row -> row.map { node -> NodeCell(node, normalize(node.bounds, frameW, frameH)) } }
        val columnCenters = clusterColumns(normalized.flatten())
        if (columnCenters.isEmpty()) return null
        val colCount = columnCenters.size

        // 5. Assign every cell to its nearest column -> clean grid
        val grid = MutableList(rows.size) { arrayOfNulls<ParsedCell?>(colCount) }
        normalized.forEachIndexed { r, rowCells ->
            rowCells.forEach { (node, bounds) ->
                val c = nearestColumn(bounds.centerX(), columnCenters)
                grid[r][c] = ParsedCell(text = node.text, bounds = bounds)
            }
        }

        // 6. Header row = labels; remaining rows = numeric pairs with NaN placeholders
        val headers = (0 until colCount).map { c -> grid[0][c]?.text?.trim().orEmpty() }

        val dataRows = mutableListOf<List<Double>>()
        for (r in 1 until grid.size) {
            val rowVals = (0 until colCount).map { c ->
                val cell = grid[r][c] ?: return@map Double.NaN
                val cleaned = normalizeNumber(cell.text)
                if (NUMERIC_REGEX.matches(cleaned)) cleaned.toDouble() else Double.NaN
            }
            dataRows.add(rowVals)
        }

        return ParsedTable(
            headers = headers,
            rows = dataRows,
            columnCount = colCount,
            rowCount = dataRows.size,
            cells = grid.map { it.toList() }
        )
    }

    // ------------------------------------------------------------------
    // Stage 1 — element extraction & fragment fusion
    // ------------------------------------------------------------------

    private data class MNode(val text: String, val bounds: Rect, val confidence: Float)

    private fun toNodes(text: Text): List<MNode> =
        text.textBlocks
            .flatMap { it.lines }
            .flatMap { it.elements }
            .mapNotNull { e ->
                val b = e.boundingBox
                if (b == null || b.isEmpty) null else MNode(e.text, b, e.confidence)
            }

    /** Merges horizontally-close, vertically-aligned fragments (e.g. "1" "2" -> "12"). */
    private fun fuseFragments(nodes: List<MNode>): List<MNode> {
        val sorted = nodes.sortedBy { it.bounds.left }
        val visited = mutableSetOf<MNode>()
        val merged = mutableListOf<MNode>()

        for (i in sorted.indices) {
            val node = sorted[i]
            if (node in visited) continue

            var text = node.text
            var bounds = Rect(node.bounds)
            var confidence = node.confidence
            visited.add(node)

            for (j in i + 1 until sorted.size) {
                val next = sorted[j]
                if (next in visited) continue

                val hGap = next.bounds.left - bounds.right
                val vOverlap = abs(next.bounds.centerY() - bounds.centerY())

                if (hGap < bounds.height() && vOverlap < bounds.height() * 0.4f) {
                    text += next.text
                    bounds.union(next.bounds)
                    confidence = minOf(confidence, next.confidence)
                    visited.add(next)
                }
            }
            merged.add(MNode(text, bounds, confidence))
        }
        return merged
    }

    // ------------------------------------------------------------------
    // Stage 2 — row banding & LTR sort
    // ------------------------------------------------------------------

    /**
     * Groups nodes into horizontal row bands. A node joins the current band when its top edge
     * overlaps the band's accumulated vertical extent; otherwise a new band begins.
     */
    private fun groupIntoRows(nodes: List<MNode>): List<List<MNode>> {
        val byTop = nodes.sortedBy { it.bounds.top }
        val rows = mutableListOf<MutableList<MNode>>()

        for (node in byTop) {
            val current = rows.lastOrNull()
            if (current != null) {
                val bandBottom = current.maxOf { it.bounds.bottom }
                if (node.bounds.top <= bandBottom) {
                    current.add(node)
                    continue
                }
            }
            rows.add(mutableListOf(node))
        }

        // Strict LTR ordering using horizontal start position
        return rows.map { row -> row.sortedBy { it.bounds.left } }
    }

    // ------------------------------------------------------------------
    // Stage 4 — column clustering
    // ------------------------------------------------------------------

    private data class NodeCell(val node: MNode, val bounds: RectF)

    /**
     * Clusters normalized horizontal midpoints into column centers. Tolerance scales with the
     * median cell width so tightly-packed columns do not collapse.
     */
    private fun clusterColumns(cells: List<NodeCell>): List<Float> {
        if (cells.isEmpty()) return emptyList()

        val widths = cells.map { it.bounds.width() }.sorted()
        val medianWidth = widths[widths.size / 2]
        val tolerance = (medianWidth * 0.6f).coerceAtLeast(0.005f)

        val mids = cells.map { it.bounds.centerX() }.sorted()
        val clusters = mutableListOf<MutableList<Float>>()

        for (mid in mids) {
            val last = clusters.lastOrNull()
            if (last != null && mid - last.average() <= tolerance) {
                last.add(mid)
            } else {
                clusters.add(mutableListOf(mid))
            }
        }
        return clusters.map { it.average().toFloat() }
    }

    private fun nearestColumn(xMid: Float, centers: List<Float>): Int =
        centers.indices.minByOrNull { abs(centers[it] - xMid) } ?: 0

    // ------------------------------------------------------------------
    // Stage 5 — normalization & numeric gate
    // ------------------------------------------------------------------

    private fun normalize(b: Rect, frameW: Float, frameH: Float): RectF =
        RectF(
            b.left / frameW,
            b.top / frameH,
            b.right / frameW,
            b.bottom / frameH
        ).apply { sort() }

    /** Maps OCR dashes/commas to canonical tokens before the regex gate. */
    internal fun normalizeNumber(raw: String): String =
        raw.trim()
            .replace("—", "-")
            .replace("–", "-")
            .replace("−", "-")
            .replace("~", "-")
            .replace(",", ".")

    internal fun isNumericToken(raw: String): Boolean = NUMERIC_REGEX.matches(normalizeNumber(raw))
}
