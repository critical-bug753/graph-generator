package com.yourcollege.graphgenerator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DatasetStoreTest {

    @Test
    fun backupJsonRoundTripPreservesDatasetsTagsAndScores() {
        val records = listOf(
            DatasetStore.DatasetRecord(
                name = "Ohm Law",
                csv = "I,V\n1,2\n2,4\n",
                updatedAt = 1700000000000L,
                tag = "Physics"
            ),
            DatasetStore.DatasetRecord(
                name = "RC Decay",
                csv = "t,V\n0,5\n1,1.84\n",
                updatedAt = 1700000001000L,
                tag = "Electronics"
            )
        )
        val scores = mapOf(1 to 100, 4 to 92)
        val json = DatasetStore.encodeBackupJson(records, scores)
        val decoded = DatasetStore.decodeBackupJson(json)
        assertNotNull(decoded)
        assertEquals(2, decoded!!.records.size)
        assertEquals("Ohm Law", decoded.records[0].name)
        assertEquals("Physics", decoded.records[0].tag)
        assertEquals(1700000000000L, decoded.records[0].updatedAt)
        assertEquals(100, decoded.highScores[1])
        assertEquals(92, decoded.highScores[4])
    }

    @Test
    fun decodeBackupJsonReturnsNullOnInvalidJson() {
        assertNull(DatasetStore.decodeBackupJson("{not valid json"))
    }
}
