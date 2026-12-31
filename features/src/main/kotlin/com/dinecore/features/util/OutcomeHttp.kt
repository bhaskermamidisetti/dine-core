package com.dinecore.features.util

import com.dinecore.features.login.ApiError
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

fun OutcomeErrorCode.toHttpStatus(): HttpStatus = when (this) {
    OutcomeErrorCode.BAD_REQUEST -> HttpStatus.BAD_REQUEST
    OutcomeErrorCode.UNAUTHORIZED -> HttpStatus.UNAUTHORIZED
    OutcomeErrorCode.NOT_FOUND -> HttpStatus.NOT_FOUND
    OutcomeErrorCode.CONFLICT -> HttpStatus.CONFLICT
    OutcomeErrorCode.INTERNAL_SERVER_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR
}

fun <T : Any> Outcome<T>.toResponseEntity(): ResponseEntity<Any> = when (this) {
    is Outcome.Success -> if (value is Unit) {
        ResponseEntity.noContent().build<Any>()
    } else {
        ResponseEntity.ok(value)
    }
    is Outcome.Failure -> ResponseEntity.status(error.code.toHttpStatus()).body(ApiError(error.message))
}
