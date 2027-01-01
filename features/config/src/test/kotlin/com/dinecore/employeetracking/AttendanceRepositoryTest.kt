package com.dinecore.employeetracking

import com.dinecore.features.DineCoreFeaturesApplication
import com.dinecore.login.UserRepository
import com.dinecore.login.UserRole
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles
import java.time.Instant

@SpringBootTest(classes = [DineCoreFeaturesApplication::class])
@ActiveProfiles("test")
class AttendanceRepositoryTest {
    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var attendance: AttendanceRepository

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Test
    fun supportsCheckInCheckOutReadUpdateAndDeleteQueries() {
        val userId = "attendance-repository-${System.nanoTime()}"
        val user = requireNotNull(users.create(userId, "Attendance Test", passwordEncoder.encode("password"), UserRole.EMPLOYEE))

        val firstInserted = requireNotNull(attendance.checkIn(user.id))
        assertTrue(attendance.hasOpenRecord(user.id))
        val firstRecord = requireNotNull(attendance.findOwn(user.id).firstOrNull())
        assertEquals(firstRecord, firstInserted)
        assertEquals(firstRecord, attendance.findById(firstRecord.id))
        assertTrue(attendance.findAll().any { it.id == firstRecord.id })

        assertEquals(1, attendance.checkOut(user.id))
        assertFalse(attendance.hasOpenRecord(user.id))
        val secondRecord = requireNotNull(attendance.checkIn(user.id))
        assertEquals(secondRecord, attendance.findOwn(user.id).first())
        assertTrue(attendance.hasOtherOpenRecord(userId, firstRecord.id))

        assertEquals(
            1,
            attendance.update(firstRecord.id, Instant.parse("2026-12-16T08:00:00Z"), Instant.parse("2026-12-16T16:00:00Z"))
        )
        assertNotNull(attendance.findById(firstRecord.id)?.checkedOutAt)
        assertEquals(1, attendance.delete(secondRecord.id))
        assertEquals(1, attendance.delete(firstRecord.id))
        assertTrue(attendance.findOwn(user.id).isEmpty())
    }
}
