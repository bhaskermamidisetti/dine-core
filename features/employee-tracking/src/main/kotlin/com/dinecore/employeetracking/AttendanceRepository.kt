package com.dinecore.employeetracking

import dinecore.data.postgresql.DineCoreDatabase
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Repository
class AttendanceRepository(
    private val database: DineCoreDatabase
) {
    fun checkIn(userDbId: Long): AttendanceRecord? {
        val recordId = database.attendanceQueries.checkIn(userDbId, userDbId).executeAsOneOrNull()
            ?: return null
        return database.attendanceQueries.findById(recordId).executeAsOneOrNull()?.toAttendanceRecord()
    }

    fun hasOpenRecord(userDbId: Long): Boolean =
        database.attendanceQueries.hasOpenRecord(userDbId).executeAsOne()

    fun checkOut(userDbId: Long): Int =
        database.attendanceQueries.checkOut(userDbId).executeAsList().size

    fun findOwn(userDbId: Long): List<AttendanceRecord> =
        database.attendanceQueries.findOwn(userDbId).executeAsList().map { it.toAttendanceRecord() }

    fun findAll(): List<AttendanceRecord> =
        database.attendanceQueries.findAll().executeAsList().map { it.toAttendanceRecord() }

    fun findById(id: Long): AttendanceRecord? =
        database.attendanceQueries.findById(id).executeAsOneOrNull()?.toAttendanceRecord()

    fun hasOtherOpenRecord(userId: String, recordId: Long): Boolean =
        database.attendanceQueries.hasOtherOpenRecord(userId, recordId).executeAsOne()

    fun update(id: Long, checkedInAt: Instant, checkedOutAt: Instant?): Int =
        database.attendanceQueries.update(
            OffsetDateTime.ofInstant(checkedInAt, ZoneOffset.UTC),
            checkedOutAt?.let { OffsetDateTime.ofInstant(it, ZoneOffset.UTC) },
            id
        ).executeAsList().size

    fun delete(id: Long): Int =
        database.attendanceQueries.delete(id).executeAsList().size

    private fun dinecore.data.postgresql.FindOwn.toAttendanceRecord() =
        AttendanceRecord(id, user_id, display_name, checked_in_at.toInstant(), checked_out_at?.toInstant())

    private fun dinecore.data.postgresql.FindAll.toAttendanceRecord() =
        AttendanceRecord(id, user_id, display_name, checked_in_at.toInstant(), checked_out_at?.toInstant())

    private fun dinecore.data.postgresql.attendance.FindById.toAttendanceRecord() =
        AttendanceRecord(id, user_id, display_name, checked_in_at.toInstant(), checked_out_at?.toInstant())
}
