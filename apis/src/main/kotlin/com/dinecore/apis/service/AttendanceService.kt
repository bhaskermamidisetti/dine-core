package com.dinecore.apis.service

import com.dinecore.apis.model.AppUser
import com.dinecore.apis.model.AttendanceRecord
import com.dinecore.apis.repository.AttendanceRepository
import com.dinecore.apis.repository.UserRepository
import org.springframework.dao.DuplicateKeyException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

@Service
class AttendanceService(
    private val attendance: AttendanceRepository,
    private val users: UserRepository
) {
    fun listOwn(userId: String): List<AttendanceRecord> = attendance.findOwn(findUser(userId).id)

    @Transactional
    fun checkIn(userId: String): AttendanceRecord {
        val user = findUser(userId)
        if (attendance.hasOpenRecord(user.id)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "You are already checked in")
        }
        try {
            attendance.checkIn(user.id)
        } catch (exception: DuplicateKeyException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "You are already checked in", exception)
        }
        return attendance.findOwn(user.id).first()
    }

    @Transactional
    fun checkOut(userId: String): AttendanceRecord {
        val user = findUser(userId)
        if (attendance.checkOut(user.id) == 0) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "There is no active check-in")
        }
        return attendance.findOwn(user.id).first()
    }

    fun listAll(): List<AttendanceRecord> = attendance.findAll()

    @Transactional
    fun updateRecord(id: Long, checkedInAt: Instant, checkedOutAt: Instant?) {
        if (checkedOutAt != null && checkedOutAt.isBefore(checkedInAt)) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Check-out must not be before check-in")
        }
        if (attendance.findById(id) == null) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Attendance record not found")
        }
        try {
            attendance.update(id, checkedInAt, checkedOutAt)
        } catch (exception: DuplicateKeyException) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "The user already has an open attendance record",
                exception
            )
        }
    }

    @Transactional
    fun deleteRecord(id: Long) {
        if (attendance.delete(id) == 0) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Attendance record not found")
        }
    }

    private fun findUser(userId: String): AppUser =
        users.findByUserId(userId) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")
}
