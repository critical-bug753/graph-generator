package com.yourcollege.graphgenerator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TableParserTest {

    @Test
    fun dataPointsKeepsRowAlignmentWhenCellIsNaN() {
        val table = TableParser.ParsedTable(
            headers = listOf("X", "Y"),
            rows = listOf(
                listOf(1.0, 2.0),
                listOf(2.0, Double.NaN),
                listOf(Double.NaN, 6.0),
                listOf(3.0, 9.0)
            ),
            columnCount = 2,
            rowCount = 4,
            cells = emptyList()
        )

        val points = table.dataPoints
        assertEquals(2, points.size)
        assertEquals(1.0, points[0].x, 1e-9)
        assertEquals(2.0, points[0].y, 1e-9)
        assertEquals(3.0, points[1].x, 1e-9)
        assertEquals(9.0, points[1].y, 1e-9)
    }

    @Test
    fun dataPointsSkipsRowsWithMissingColumns() {
        val table = TableParser.ParsedTable(
            headers = listOf("X"),
            rows = listOf(listOf(5.0), listOf(6.0, 12.0)),
            columnCount = 2,
            rowCount = 2,
            cells = emptyList()
        )

        val points = table.dataPoints
        assertEquals(1, points.size)
        assertEquals(6.0, points[0].x, 1e-9)
        assertEquals(12.0, points[0].y, 1e-9)
    }

    @Test
    fun normalizeNumberHandlesUnicodeDashesAndCommas() {
        assertEquals("-3.14", TableParser.normalizeNumber("−3,14"))
        assertEquals("-1.5", TableParser.normalizeNumber("–1.5"))
        assertEquals("-2.0", TableParser.normalizeNumber("—2,0"))
        assertEquals("-7", TableParser.normalizeNumber(" ~7 "))
    }

    @Test
    fun isNumericTokenAcceptsValidNumbersAndRejectsNoise() {
        assertTrue(TableParser.isNumericToken("42"))
        assertTrue(TableParser.isNumericToken("−3,5"))
        assertTrue(TableParser.isNumericToken("0.001"))
        assertFalse(TableParser.isNumericToken("Voltage"))
        assertFalse(TableParser.isNumericToken("12.3.4"))
        assertFalse(TableParser.isNumericToken(""))
    }

    @Test
    fun stabilizerEmitsOnlyAfterRequiredMatchingFrames() {
        val stabilizer = TableParser.Stabilizer(requiredFrames = 3)
        val t3x2 = TableParser.ParsedTable(
            headers = listOf("X", "Y"),
            rows = listOf(listOf(1.0, 2.0), listOf(2.0, 4.0), listOf(3.0, 6.0)),
            columnCount = 2,
            rowCount = 3,
            cells = emptyList()
        )
        val t2x2 = TableParser.ParsedTable(
            headers = listOf("X", "Y"),
            rows = listOf(listOf(1.0, 2.0), listOf(2.0, 4.0)),
            columnCount = 2,
            rowCount = 2,
            cells = emptyList()
        )

        assertNull(stabilizer.push(t3x2))
        assertNull(stabilizer.push(t3x2))
        assertNotNull(stabilizer.push(t3x2))

        // Shape change resets stability
        assertNull(stabilizer.push(t2x2))
        assertNull(stabilizer.push(null))
        assertNull(stabilizer.push(t3x2))
        assertNull(stabilizer.push(t3x2))
        val emitted = stabilizer.push(t3x2)
        assertNotNull(emitted)
        assertEquals("3 x 2", emitted?.gridSignature)

        stabilizer.reset()
        assertNull(stabilizer.push(t3x2))
    }

    @Test
    fun toEngineeringPayloadPreservesMultiColumnSeries() {
        val table = TableParser.ParsedTable(
            headers = listOf("I (A)", "V1", "V2", "V3"),
            rows = listOf(
                listOf(1.0, 2.0, 2.1, 1.9),
                listOf(Double.NaN, 3.0, 3.1, 2.9),
                listOf(2.0, 4.0, Double.NaN, 3.8)
            ),
            columnCount = 4,
            rowCount = 3,
            cells = emptyList()
        )
        val (xTitle, labels, points) = table.toEngineeringPayload()
        assertEquals("I (A)", xTitle)
        assertEquals(listOf("V1", "V2", "V3"), labels)
        assertEquals(2, points.size)
        assertEquals(listOf(2.0, 2.1, 1.9), points[0].yValues)
        assertEquals(listOf(4.0, 0.0, 3.8), points[1].yValues)
    }
}
