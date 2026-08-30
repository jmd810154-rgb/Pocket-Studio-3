package com.pocketapk.studio.core.common

/**
 * A small Result type used across all system operations. We deliberately
 * do NOT rely on kotlin.Result because it cannot carry domain-specific
 * failure metadata cleanly, and because feature modules need to render
 * structured error messages in the UI.
 *
 * Sealed, so when() statements are exhaustive — the compiler forces every
 * call-site to handle the failure case (this prevents the most common
 * bug of silently swallowing failures).
 */
sealed class AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>()

    /** A failure caused by the user / environment (e.g. missing SDK). */
    data class Failure(val error: AppError) : AppResult<Nothing>()

    /** The operation was cancelled before completing. */
    data object Cancelled : AppResult<Nothing>()

    inline fun <R> map(transform: (T) -> R): AppResult<R> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
        is Cancelled -> this
    }

    inline fun <R> flatMap(transform: (T) -> AppResult<R>): AppResult<R> = when (this) {
        is Success -> transform(value)
        is Failure -> this
        is Cancelled -> this
    }

    fun getOrNull(): T? = (this as? Success)?.value
    fun isSuccess(): Boolean = this is Success
    fun isFailure(): Boolean = this is Failure
    fun isCancelled(): Boolean = this is Cancelled
}

inline fun <T> appResult(block: () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: kotlin.coroutines.cancellation.CancellationException) {
    throw e
} catch (e: Throwable) {
    AppResult.Failure(AppError.fromThrowable(e))
}
