package com.dinecore.apis.repository

import com.dinecore.apis.model.AttendanceRecord
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository
import java.sql.Timestamp
import java.time.Instant

@Repository
class AttendanceRepository(private val jdbc: JdbcTemplate) {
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
        jdbc.update("INSERT INTO attendance_records (user_id) VALUES (?)", userDbId)

    fun hasOpenRecord(userDbId: Long): Boolean =
        jdbc.queryForObject(
            "SELECT EXISTS(SELECT 1 FROM attendance_records WHERE user_id = ? AND checked_out_at IS NULL)",
            Boolean::class.java,
            userDbId
        ) ?: false

    fun checkOut(userDbId: Long): Int =
        jdbc.update(
            """
                UPDATE attendance_records
                SET checked_out_at = CURRENT_TIMESTAMP
                WHERE user_id = ? AND checked_out_at IS NULL
            """.trimIndent(),
            userDbId
        )

    fun findOwn(userDbId: Long): List<AttendanceRecord> =
        jdbc.query(
            """
                SELECT a.id, u.user_id, u.display_name, a.checked_in_at, a.checked_out_at
                FROM attendance_records a
                JOIN app_users u ON u.id = a.user_id
                WHERE a.user_id = ?
                ORDER BY a.checked_in_at DESC
            """.trimIndent(),
            recordMapper,
            userDbId
        )

    fun findAll(): List<AttendanceRecord> =
        jdbc.query(
            """
                SELECT a.id, u.user_id, u.display_name, a.checked_in_at, a.checked_out_at
                FROM attendance_records a
                JOIN app_users u ON u.id = a.user_id
                ORDER BY a.checked_in_at DESC
            """.trimIndent(),
            recordMapper
        )

    fun findById(id: Long): AttendanceRecord? =
        jdbc.query(
            """
                SELECT a.id, u.user_id, u.display_name, a.checked_in_at, a.checked_out_at
                FROM attendance_records a
                JOIN app_users u ON u.id = a.user_id
                WHERE a.id = ?
            """.trimIndent(),
            recordMapper,
            id
        ).firstOrNull()

    fun update(id: Long, checkedInAt: Instant, checkedOutAt: Instant?): Int =
        jdbc.update(
            """
                UPDATE attendance_records
                SET checked_in_at = ?, checked_out_at = ?
                WHERE id = ?
            """.trimIndent(),
            Timestamp.from(checkedInAt),
            checkedOutAt?.let { Timestamp.from(it) },
            id
        )

    fun delete(id: Long): Int = jdbc.update("DELETE FROM attendance_records WHERE id = ?", id)
}
