package com.dinecore.features.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@ConfigurationProperties("dine.queries")
data class QueryConfiguration(
    val users: UserQueries,
    val attendance: AttendanceQueries
)

data class UserQueries(
    val findByUserId: String,
    val findById: String,
    val findAccountByUserId: String,
    val listAll: String,
    val insert: String,
    val updateRole: String,
    val updateActive: String,
    val updatePassword: String,
    val countActiveAdmins: String,
    val countAdmins: String
)

data class AttendanceQueries(
    val checkIn: String,
    val hasOpenRecord: String,
    val checkOut: String,
    val findOwn: String,
    val findAll: String,
    val findById: String,
    val hasOtherOpenRecord: String,
    val update: String,
    val delete: String
)

@Configuration
@EnableConfigurationProperties(QueryConfiguration::class)
class QueryConfigurationRegistration
