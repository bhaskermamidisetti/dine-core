package com.dinecore.features.login

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class LoginModelTest {
    private val mapper = ObjectMapper().findAndRegisterModules()

    @Test
    fun loginResponseSerializesOnlyPublicUserFields() {
        val response = LoginResponse("staff-1", "Sam Staff", UserRole.EMPLOYEE)
        val json = mapper.writeValueAsString(response)

        assertEquals(response, mapper.readValue(json, LoginResponse::class.java))
        assertFalse(json.contains("password"))
    }

    @Test
    fun attendanceUpdateModelSupportsAnOpenShift() {
        val request = mapper.readValue(
            """{"checkedInAt":"2026-12-16T08:00:00Z","checkedOutAt":null}""",
            AttendanceUpdateRequest::class.java
        )

        assertEquals(null, request.checkedOutAt)
    }
}
