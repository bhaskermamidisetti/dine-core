package com.dinecore.employeetracking

import java.time.Instant

data class AttendanceRecord(
    val id: Long,
    val userId: String,
    val displayName: String,
    val checkedInAt: Instant,
    val checkedOutAt: Instant?
)
