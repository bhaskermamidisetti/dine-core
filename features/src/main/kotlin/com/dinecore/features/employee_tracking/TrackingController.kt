package com.dinecore.features.employee_tracking

import com.dinecore.features.login.ActiveRequest
import com.dinecore.features.login.AttendanceUpdateRequest
import com.dinecore.features.login.CreateUserRequest
import com.dinecore.features.login.PasswordRequest
import com.dinecore.features.login.RoleRequest
import com.dinecore.features.login.UserService
import com.dinecore.features.util.map
import com.dinecore.features.util.toResponseEntity
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class TrackingController(
    private val users: UserService,
    private val attendance: AttendanceService
) {
    @GetMapping("/attendance")
    fun ownAttendance(authentication: Authentication): ResponseEntity<Any> =
        attendance.listOwn(authentication.name).toResponseEntity()

    @PostMapping("/attendance/check-in")
    fun checkIn(authentication: Authentication): ResponseEntity<Any> =
        attendance.checkIn(authentication.name).toResponseEntity()

    @PostMapping("/attendance/check-out")
    fun checkOut(authentication: Authentication): ResponseEntity<Any> =
        attendance.checkOut(authentication.name).toResponseEntity()

    @GetMapping("/admin/users")
    fun listUsers(): ResponseEntity<Any> = users.listUsers().toResponseEntity()

    @PostMapping("/admin/users")
    fun createUser(@Valid @RequestBody request: CreateUserRequest): ResponseEntity<Any> =
        users.createUser(request.userId, request.displayName, request.password, request.role).toResponseEntity()

    @PatchMapping("/admin/users/{id}/role")
    fun updateRole(@PathVariable id: Long, @RequestBody request: RoleRequest): ResponseEntity<Any> =
        users.updateRole(id, request.role)
            .map { mapOf("message" to "User role updated") }
            .toResponseEntity()

    @PatchMapping("/admin/users/{id}/active")
    fun updateActive(@PathVariable id: Long, @RequestBody request: ActiveRequest): ResponseEntity<Any> =
        users.updateActive(id, request.active)
            .map { mapOf("message" to "User status updated") }
            .toResponseEntity()

    @PutMapping("/admin/users/{id}/password")
    fun resetPassword(
        @PathVariable id: Long,
        @Valid @RequestBody request: PasswordRequest
    ): ResponseEntity<Any> =
        users.resetPassword(id, request.password)
            .map { mapOf("message" to "Password updated") }
            .toResponseEntity()

    @GetMapping("/admin/attendance")
    fun listAllAttendance(): ResponseEntity<Any> = attendance.listAll().toResponseEntity()

    @PatchMapping("/admin/attendance/{id}")
    fun updateAttendance(
        @PathVariable id: Long,
        @Valid @RequestBody request: AttendanceUpdateRequest
    ): ResponseEntity<Any> =
        attendance.updateRecord(id, request.checkedInAt, request.checkedOutAt)
            .map { mapOf("message" to "Attendance updated") }
            .toResponseEntity()

    @DeleteMapping("/admin/attendance/{id}")
    fun deleteAttendance(@PathVariable id: Long): ResponseEntity<Any> =
        attendance.deleteRecord(id).toResponseEntity()
}
