package com.dinecore.features.employee_tracking

import com.dinecore.features.login.AppUser
import com.dinecore.features.login.UserRepository
import com.dinecore.features.util.Outcome
import com.dinecore.features.util.OutcomeErrorCode
import com.dinecore.features.util.failure
import com.dinecore.features.util.success
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class AttendanceService(
    private val attendance: AttendanceRepository,
    private val users: UserRepository
) {
    fun listOwn(userId: String): Outcome<List<AttendanceRecord>> =
        findUser(userId)?.let { success(attendance.findOwn(it.id)) }
            ?: failure(OutcomeErrorCode.NOT_FOUND, "User not found")

    @Transactional
    fun checkIn(userId: String): Outcome<AttendanceRecord> {
        val user = findUser(userId)
            ?: return failure(OutcomeErrorCode.NOT_FOUND, "User not found")
        if (attendance.hasOpenRecord(user.id)) {
            return failure(OutcomeErrorCode.CONFLICT, "You are already checked in")
        }
        if (attendance.checkIn(user.id) == 0) {
            return failure(OutcomeErrorCode.CONFLICT, "You are already checked in")
        }
        return attendance.findOwn(user.id).firstOrNull()
            ?.let(::success)
            ?: failure(OutcomeErrorCode.INTERNAL_SERVER_ERROR, "Check-in was recorded but could not be loaded")
    }

    @Transactional
    fun checkOut(userId: String): Outcome<AttendanceRecord> {
        val user = findUser(userId)
            ?: return failure(OutcomeErrorCode.NOT_FOUND, "User not found")
        if (attendance.checkOut(user.id) == 0) {
            return failure(OutcomeErrorCode.CONFLICT, "There is no active check-in")
        }
        return attendance.findOwn(user.id).firstOrNull()
            ?.let(::success)
            ?: failure(OutcomeErrorCode.INTERNAL_SERVER_ERROR, "Check-out was recorded but could not be loaded")
    }

    fun listAll(): Outcome<List<AttendanceRecord>> = success(attendance.findAll())

    @Transactional
    fun updateRecord(id: Long, checkedInAt: Instant, checkedOutAt: Instant?): Outcome<Unit> {
        if (checkedOutAt != null && checkedOutAt.isBefore(checkedInAt)) {
            return failure(OutcomeErrorCode.BAD_REQUEST, "Check-out must not be before check-in")
        }
        val existing = attendance.findById(id)
            ?: return failure(OutcomeErrorCode.NOT_FOUND, "Attendance record not found")
        if (checkedOutAt == null && attendance.hasOtherOpenRecord(existing.userId, id)) {
            return failure(OutcomeErrorCode.CONFLICT, "The user already has an open attendance record")
        }
        return if (attendance.update(id, checkedInAt, checkedOutAt) == 0) {
            failure(OutcomeErrorCode.NOT_FOUND, "Attendance record not found")
        } else {
            success(Unit)
        }
    }

    @Transactional
    fun deleteRecord(id: Long): Outcome<Unit> =
        if (attendance.delete(id) == 0) {
            failure(OutcomeErrorCode.NOT_FOUND, "Attendance record not found")
        } else {
            success(Unit)
        }

    private fun findUser(userId: String): AppUser? = users.findByUserId(userId)
}
