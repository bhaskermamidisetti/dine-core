package com.dinecore.features.model

import com.dinecore.features.employee_tracking.AttendanceRecord
import com.dinecore.features.login.AppUser
import com.dinecore.features.login.RestaurantConfig
import com.dinecore.features.login.UserRole

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

class TrackingModelsTest {
    @Test
    fun representsAdminEmployeeAttendanceAndRestaurantConfiguration() {
        val createdAt = Instant.parse("2026-12-31T08:00:00Z")
        val employee = AppUser(1, "staff-1", "Sam Staff", UserRole.EMPLOYEE, true, createdAt)
        val attendance = AttendanceRecord(2, employee.userId, employee.displayName, createdAt, null)
        val config = RestaurantConfig("Cafe")

        assertEquals(UserRole.EMPLOYEE, employee.role)
        assertEquals(null, attendance.checkedOutAt)
        assertEquals("Cafe", config.restaurantName)
        assertEquals(UserRole.ADMIN, UserRole.valueOf("ADMIN"))
    }
}
