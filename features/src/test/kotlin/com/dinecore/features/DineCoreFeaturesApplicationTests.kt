package com.dinecore.features

import com.fasterxml.jackson.databind.ObjectMapper
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.mock.web.MockHttpSession
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DineCoreFeaturesApplicationTests {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun contextLoads() {
    }

    @Test
    fun employeeCanTrackTheirOwnAttendanceButCannotAccessAdminRoutes() {
        val adminSession = login("test-admin", "test-admin-password-12")
        val employeeId = "employee-${System.nanoTime()}"
        val createEmployee = post("/api/admin/users")
            .session(adminSession)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """{"userId":"$employeeId","displayName":"Test Employee","password":"employee-password-12","role":"EMPLOYEE"}"""
            )
        mockMvc.perform(createEmployee).andExpect(status().isOk)

        val employeeSession = login(employeeId, "employee-password-12")
        mockMvc.perform(
            get("/api/admin/users").session(employeeSession)
        ).andExpect(status().isForbidden)

        mockMvc.perform(
            post("/api/attendance/check-in").session(employeeSession)
        ).andExpect(status().isForbidden)

        mockMvc.perform(
            post("/api/attendance/check-in").session(employeeSession).with(csrf())
        ).andExpect(status().isOk)
        mockMvc.perform(
            post("/api/attendance/check-in").session(employeeSession).with(csrf())
        ).andExpect(status().isConflict)

        val ownAttendance = mockMvc.perform(
            get("/api/attendance").session(employeeSession)
        ).andExpect(status().isOk)
            .andExpect(content().string(containsString(employeeId)))
            .andReturn()

        mockMvc.perform(
            post("/api/attendance/check-out").session(employeeSession).with(csrf())
        ).andExpect(status().isOk)

        val records = ObjectMapper().readTree(ownAttendance.response.contentAsString)
        assertEquals(1, records.size())
    }

    private fun login(userId: String, password: String): MockHttpSession {
        val result: MvcResult = mockMvc.perform(
            post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"userId":"$userId","password":"$password"}""")
        ).andExpect(status().isOk)
            .andReturn()
        return requireNotNull(result.request.getSession(false)) as MockHttpSession
    }
}
