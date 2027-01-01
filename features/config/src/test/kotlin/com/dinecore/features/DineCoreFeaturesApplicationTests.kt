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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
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
    fun exposesRestaurantConfigurationAndCsrfToken() {
        mockMvc.perform(get("/api/config"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.restaurantName").value("Test Restaurant"))
        mockMvc.perform(get("/api/auth/csrf"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.token").isNotEmpty)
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

    @Test
    fun propagatesLoginErrorsAndLogsOutThroughLoginService() {
        mockMvc.perform(
            post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"userId":"test-admin","password":"wrong-password"}""")
        ).andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.message").value("Invalid user ID or password"))

        val session = login("test-admin", "test-admin-password-12")
        mockMvc.perform(
            post("/api/auth/logout")
                .session(session)
                .with(csrf())
        ).andExpect(status().isNoContent)

        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized)
    }

    @Test
    fun adminCanManageStaffAndAttendanceWithTypedServiceErrors() {
        val adminSession = login("test-admin", "test-admin-password-12")
        val employeeId = "admin-flow-${System.nanoTime()}"
        val createdUser = mockMvc.perform(
            post("/api/admin/users")
                .session(adminSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"userId":"$employeeId","displayName":"Admin Flow","password":"employee-password-12","role":"EMPLOYEE"}"""
                )
        ).andExpect(status().isOk).andReturn()
        val employeeDatabaseId = ObjectMapper().readTree(createdUser.response.contentAsString)["id"].asLong()

        mockMvc.perform(
            get("/api/admin/users").session(adminSession)
        ).andExpect(status().isOk).andExpect(content().string(containsString(employeeId)))

        mockMvc.perform(
            patch("/api/admin/users/{id}/role", employeeDatabaseId)
                .session(adminSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"role":"EMPLOYEE"}""")
        ).andExpect(status().isOk)

        val employeeSession = login(employeeId, "employee-password-12")
        mockMvc.perform(
            post("/api/attendance/check-in").session(employeeSession).with(csrf())
        ).andExpect(status().isOk)
        val records = mockMvc.perform(get("/api/admin/attendance").session(adminSession))
            .andExpect(status().isOk)
            .andReturn()
        val recordId = ObjectMapper().readTree(records.response.contentAsString)
            .first { it["userId"].asText() == employeeId }["id"].asLong()

        mockMvc.perform(
            patch("/api/admin/attendance/{id}", recordId)
                .session(adminSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"checkedInAt":"2026-12-16T08:00:00Z","checkedOutAt":"2026-12-16T16:00:00Z"}""")
        ).andExpect(status().isOk)
        mockMvc.perform(
            delete("/api/admin/attendance/{id}", recordId)
                .session(adminSession)
                .with(csrf())
        ).andExpect(status().isNoContent)

        mockMvc.perform(
            patch("/api/admin/users/{id}/active", employeeDatabaseId)
                .session(adminSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"active":false}""")
        ).andExpect(status().isOk)
        mockMvc.perform(
            post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"userId":"$employeeId","password":"employee-password-12"}""")
        ).andExpect(status().isUnauthorized)
        mockMvc.perform(
            patch("/api/admin/users/{id}/active", employeeDatabaseId)
                .session(adminSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"active":true}""")
        ).andExpect(status().isOk)
        mockMvc.perform(
            put("/api/admin/users/{id}/password", employeeDatabaseId)
                .session(adminSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"password":"replacement-password-1"}""")
        ).andExpect(status().isOk)
        login(employeeId, "replacement-password-1")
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
