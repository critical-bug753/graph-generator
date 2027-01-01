package com.yourcollege.graphgenerator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLevelsTest {

    @Test
    fun allLevelEquationsParseAndSampleCleanly() {
        assertEquals(15, GameViewModel.LEVELS.size)
        val ids = GameViewModel.LEVELS.map { it.id }
        assertEquals(ids.size, ids.toSet().size)

        GameViewModel.LEVELS.forEach { spec ->
            val res = MathEngine.trySample(spec.targetEquation, spec.xMin, spec.xMax, spec.sampleCount)
            assertTrue("Level ${spec.id} (${spec.name}) failed: ${res.error}", res.valid)
            assertTrue("Level ${spec.id} has too few points", res.points.size >= spec.sampleCount / 2)
            assertTrue(
                "Level ${spec.id} produced non-finite y values",
                res.points.all { it.y.isFinite() }
            )
        }
    }

    @Test
    fun everyLevelPackContainsAtLeastFourLevels() {
        LevelPack.entries.forEach { pack ->
            val count = GameViewModel.LEVELS.count { it.pack == pack }
            assertTrue("Pack $pack has only $count levels", count >= 4)
        }
    }
}
