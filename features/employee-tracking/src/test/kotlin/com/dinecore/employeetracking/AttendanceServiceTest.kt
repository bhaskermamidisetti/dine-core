package com.dinecore.employeetracking

import com.dinecore.login.AppUser
import com.dinecore.login.UserRepository
import com.dinecore.login.UserRole
import com.dinecore.features.util.Outcome
import com.dinecore.features.util.OutcomeErrorCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import java.time.Instant

class AttendanceServiceTest {
    private val attendance = Mockito.mock(AttendanceRepository::class.java)
    private val users = Mockito.mock(UserRepository::class.java)
    private val service = AttendanceService(attendance, users)
    private val user = AppUser(5, "staff-5", "Staff Five", UserRole.EMPLOYEE, true, Instant.EPOCH)
    private val record = AttendanceRecord(9, user.userId, user.displayName, Instant.EPOCH, null)

    @Test
    fun mapsCheckInAndCheckOutResultsToOutcomes() {
        Mockito.`when`(users.findByUserId(user.userId)).thenReturn(user)
        Mockito.`when`(attendance.hasOpenRecord(user.id)).thenReturn(false)
        Mockito.`when`(attendance.checkIn(user.id)).thenReturn(record)
        val checkedIn = service.checkIn(user.userId)

        Mockito.`when`(attendance.checkOut(user.id)).thenReturn(1)
        val checkedOutRecord = record.copy(checkedOutAt = Instant.EPOCH.plusSeconds(3600))
        Mockito.`when`(attendance.findOwn(user.id)).thenReturn(listOf(checkedOutRecord))
        val checkedOut = service.checkOut(user.userId)
        Mockito.`when`(attendance.findAll()).thenReturn(listOf(checkedOutRecord))

        assertEquals(Outcome.Success(record), checkedIn)
        assertEquals(Outcome.Success(checkedOutRecord), checkedOut)
        assertEquals(Outcome.Success(listOf(checkedOutRecord)), service.listAll())
    }

    @Test
    fun returnsTypedErrorsForMissingUsersOpenShiftsAndInvalidEdits() {
        Mockito.`when`(users.findByUserId("unknown")).thenReturn(null)
        val missing = service.listOwn("unknown")
        Mockito.`when`(users.findByUserId(user.userId)).thenReturn(user)
        Mockito.`when`(attendance.hasOpenRecord(user.id)).thenReturn(true)
        val duplicate = service.checkIn(user.userId)
        val invalidEdit = service.updateRecord(1, Instant.EPOCH, Instant.EPOCH.minusSeconds(1))

        assertEquals(OutcomeErrorCode.NOT_FOUND, (missing as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.CONFLICT, (duplicate as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.BAD_REQUEST, (invalidEdit as Outcome.Failure).error.code)
    }

    @Test
    fun reportsConflictWhenConcurrentCheckInWasNotInserted() {
        Mockito.`when`(users.findByUserId(user.userId)).thenReturn(user)
        Mockito.`when`(attendance.hasOpenRecord(user.id)).thenReturn(false)
        Mockito.`when`(attendance.checkIn(user.id)).thenReturn(null)

        val result = service.checkIn(user.userId)

        assertEquals(OutcomeErrorCode.CONFLICT, (result as Outcome.Failure).error.code)
    }

    @Test
    fun preventsOpeningAnotherRecordAndHandlesMissingRecordDeletion() {
        Mockito.`when`(attendance.findById(record.id)).thenReturn(record)
        Mockito.`when`(attendance.hasOtherOpenRecord(user.userId, record.id)).thenReturn(true)
        val duplicateOpenRecord = service.updateRecord(record.id, Instant.EPOCH, null)
        Mockito.`when`(attendance.delete(record.id)).thenReturn(0)
        val missingDelete = service.deleteRecord(record.id)

        assertEquals(OutcomeErrorCode.CONFLICT, (duplicateOpenRecord as Outcome.Failure).error.code)
        assertEquals(OutcomeErrorCode.NOT_FOUND, (missingDelete as Outcome.Failure).error.code)
    }
}
