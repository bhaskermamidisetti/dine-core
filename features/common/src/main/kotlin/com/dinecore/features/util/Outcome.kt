package com.dinecore.features.util

enum class OutcomeErrorCode {
    BAD_REQUEST,
    UNAUTHORIZED,
    NOT_FOUND,
    CONFLICT,
    INTERNAL_SERVER_ERROR
}

data class OutcomeError(val code: OutcomeErrorCode, val message: String)

data class ApiError(val message: String)

sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val error: OutcomeError) : Outcome<Nothing>
}

fun <T> success(value: T): Outcome<T> = Outcome.Success(value)

fun <T> failure(code: OutcomeErrorCode, message: String): Outcome<T> =
    Outcome.Failure(OutcomeError(code, message))

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> =
    when (this) {
        is Outcome.Success -> Outcome.Success(transform(value))
        is Outcome.Failure -> this
    }

inline fun <T, R> Outcome<T>.flatMap(transform: (T) -> Outcome<R>): Outcome<R> =
    when (this) {
        is Outcome.Success -> transform(value)
        is Outcome.Failure -> this
    }

inline fun <T, R> Outcome<T>.fold(
    onSuccess: (T) -> R,
    onFailure: (OutcomeError) -> R
): R = when (this) {
    is Outcome.Success -> onSuccess(value)
    is Outcome.Failure -> onFailure(error)
}
