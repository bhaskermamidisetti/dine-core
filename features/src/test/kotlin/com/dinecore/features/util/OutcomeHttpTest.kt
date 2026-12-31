package com.dinecore.features.util

import com.dinecore.features.login.ApiError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus

class OutcomeHttpTest {
    @Test
    fun mapsFailuresToHttpErrorsAndUnitSuccessToNoContent() {
        val notFound = failure<String>(OutcomeErrorCode.NOT_FOUND, "missing").toResponseEntity()
        val noContent = success(Unit).toResponseEntity()

        assertEquals(HttpStatus.NOT_FOUND, notFound.statusCode)
        assertEquals(ApiError("missing"), notFound.body)
        assertEquals(HttpStatus.NO_CONTENT, noContent.statusCode)
    }

    @Test
    fun mapsEveryOutcomeCodeToItsHttpStatus() {
        assertEquals(HttpStatus.BAD_REQUEST, OutcomeErrorCode.BAD_REQUEST.toHttpStatus())
        assertEquals(HttpStatus.UNAUTHORIZED, OutcomeErrorCode.UNAUTHORIZED.toHttpStatus())
        assertEquals(HttpStatus.NOT_FOUND, OutcomeErrorCode.NOT_FOUND.toHttpStatus())
        assertEquals(HttpStatus.CONFLICT, OutcomeErrorCode.CONFLICT.toHttpStatus())
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, OutcomeErrorCode.INTERNAL_SERVER_ERROR.toHttpStatus())
    }
}
