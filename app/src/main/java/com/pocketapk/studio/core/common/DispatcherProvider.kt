package com.pocketapk.studio.core.common

/**
 * Coroutine dispatcher abstraction so we can swap dispatchers in unit tests.
 * Heavy work MUST run on Dispatchers.IO — never on the main thread.
 */
interface DispatcherProvider {
    /** Main / UI thread. */
    val main: kotlin.coroutines.CoroutineContext
    /** Default for CPU-bound work (parsing, highlighting). */
    val default: kotlin.coroutines.CoroutineContext
    /** IO for disk / network / process work. */
    val io: kotlin.coroutines.CoroutineContext
    /** Unconfined — used only by tests. */
    val unconfined: kotlin.coroutines.CoroutineContext
}

class DefaultDispatcherProvider : DispatcherProvider {
    override val main = kotlinx.coroutines.Dispatchers.Main
    override val default = kotlinx.coroutines.Dispatchers.Default
    override val io = kotlinx.coroutines.Dispatchers.IO
    override val unconfined = kotlinx.coroutines.Dispatchers.Unconfined
}
