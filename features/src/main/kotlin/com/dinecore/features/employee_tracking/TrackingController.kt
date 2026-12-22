package com.dinecore.features.employee_tracking

import com.dinecore.features.login.AppUser
import com.dinecore.features.login.UserService
import com.dinecore.features.login.UserRole
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.PathVariable

data class CreateUserRequest(
    @field:NotBlank @field:Size(max = 80) val userId: String,
    @field:NotBlank @field:Size(max = 160) val displayName: String,
    @field:Size(min = 12, max = 72) val password: String,
    val role: UserRole
)
data class RoleRequest(val role: UserRole)
data class ActiveRequest(val active: Boolean)
data class PasswordRequest(@field:Size(min = 12, max = 72) val password: String)
data class AttendanceUpdateRequest(val checkedInAt: java.time.Instant, val checkedOutAt: java.time.Instant?)
@RestController
@RequestMapping("/api")
class TrackingController(
    private val users: UserService,
    private val attendance: AttendanceService
) {
    @GetMapping("/attendance")
    fun ownAttendance(authentication: Authentication): List<AttendanceRecord> =
        attendance.listOwn(authentication.name)

    @PostMapping("/attendance/check-in")
    fun checkIn(authentication: Authentication): AttendanceRecord = attendance.checkIn(authentication.name)

    @PostMapping("/attendance/check-out")
    fun checkOut(authentication: Authentication): AttendanceRecord = attendance.checkOut(authentication.name)

    @GetMapping("/admin/users")
    fun listUsers(): List<AppUser> = users.listUsers()

    @PostMapping("/admin/users")
    fun createUser(@Valid @RequestBody request: CreateUserRequest): AppUser =
        users.createUser(request.userId, request.displayName, request.password, request.role)

    @PatchMapping("/admin/users/{id}/role")
    fun updateRole(@PathVariable id: Long, @RequestBody request: RoleRequest): Map<String, String> {
        users.updateRole(id, request.role)
        return mapOf("message" to "User role updated")
    }

    @PatchMapping("/admin/users/{id}/active")
    fun updateActive(@PathVariable id: Long, @RequestBody request: ActiveRequest): Map<String, String> {
        users.updateActive(id, request.active)
        return mapOf("message" to "User status updated")
    }

    @PutMapping("/admin/users/{id}/password")
    fun resetPassword(
        @PathVariable id: Long,
        @Valid @RequestBody request: PasswordRequest
    ): Map<String, String> {
        users.resetPassword(id, request.password)
        return mapOf("message" to "Password updated")
    }

    @GetMapping("/admin/attendance")
    fun listAllAttendance(): List<AttendanceRecord> = attendance.listAll()

    @PatchMapping("/admin/attendance/{id}")
    fun updateAttendance(
        @PathVariable id: Long,
        @Valid @RequestBody request: AttendanceUpdateRequest
    ): Map<String, String> {
        attendance.updateRecord(id, request.checkedInAt, request.checkedOutAt)
        return mapOf("message" to "Attendance updated")
    }

    @DeleteMapping("/admin/attendance/{id}")
    fun deleteAttendance(@PathVariable id: Long): ResponseEntity<Void> {
        attendance.deleteRecord(id)
        return ResponseEntity.noContent().build()
    }

}
