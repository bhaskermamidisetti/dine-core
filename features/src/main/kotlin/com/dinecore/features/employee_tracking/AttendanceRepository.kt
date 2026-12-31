package com.dinecore.features.employee_tracking

import com.dinecore.features.config.QueryConfiguration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository
import java.sql.Timestamp
import java.time.Instant

@Repository
class AttendanceRepository(
    private val jdbc: JdbcTemplate,
    private val queries: QueryConfiguration
) {
    private val recordMapper = RowMapper<AttendanceRecord> { rs, _ ->
        AttendanceRecord(
            id = rs.getLong("id"),
            userId = rs.getString("user_id"),
            displayName = rs.getString("display_name"),
            checkedInAt = rs.getTimestamp("checked_in_at").toInstant(),
            checkedOutAt = rs.getTimestamp("checked_out_at")?.toInstant()
        )
    }

    fun checkIn(userDbId: Long): Int =
        jdbc.update(queries.attendance.checkIn, userDbId, userDbId)

    fun hasOpenRecord(userDbId: Long): Boolean =
        jdbc.queryForObject(queries.attendance.hasOpenRecord, Boolean::class.java, userDbId) ?: false

    fun checkOut(userDbId: Long): Int =
        jdbc.update(queries.attendance.checkOut, userDbId)

    fun findOwn(userDbId: Long): List<AttendanceRecord> =
        jdbc.query(queries.attendance.findOwn, recordMapper, userDbId)

    fun findAll(): List<AttendanceRecord> =
        jdbc.query(queries.attendance.findAll, recordMapper)

    fun findById(id: Long): AttendanceRecord? =
        jdbc.query(queries.attendance.findById, recordMapper, id).firstOrNull()

    fun hasOtherOpenRecord(userId: String, recordId: Long): Boolean =
        jdbc.queryForObject(
            queries.attendance.hasOtherOpenRecord,
            Boolean::class.java,
            userId,
            recordId
        ) ?: false

    fun update(id: Long, checkedInAt: Instant, checkedOutAt: Instant?): Int =
        jdbc.update(
            queries.attendance.update,
            Timestamp.from(checkedInAt),
            checkedOutAt?.let { Timestamp.from(it) },
            id
        )

    fun delete(id: Long): Int = jdbc.update(queries.attendance.delete, id)
}
