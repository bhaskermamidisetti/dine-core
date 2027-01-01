package com.dinecore.features.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class OutcomeTest {
    @Test
    fun mapsAndFlatMapsSuccessValues() {
        val result = success(4)
            .map { it * 2 }
            .flatMap { success("value=$it") }

        assertEquals(Outcome.Success("value=8"), result)
    }

    @Test
    fun preservesFailureThroughMapAndFlatMap() {
        val error = OutcomeError(OutcomeErrorCode.NOT_FOUND, "missing")
        val result: Outcome<String> = Outcome.Failure(error)

        assertSame(error, result.map { it.length }.flatMap { success(it.toString()) }.let {
            (it as Outcome.Failure).error
        })
    }

    @Test
    fun foldSelectsFailureBranch() {
        val result = Outcome.Failure(OutcomeError(OutcomeErrorCode.CONFLICT, "duplicate"))

        assertEquals("CONFLICT: duplicate", result.fold({ "success" }) { "${it.code}: ${it.message}" })
    }
}
