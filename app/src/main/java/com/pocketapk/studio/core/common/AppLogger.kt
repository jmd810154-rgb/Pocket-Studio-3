package com.pocketapk.studio.core.common

import com.pocketapk.studio.core.terminal.TerminalBus
import com.pocketapk.studio.core.terminal.TerminalEvent

/**
 * Thin wrapper around android.util.Log that also pipes structured events to
 * the [TerminalBus] so future diagnostics screens can show them.
 *
 * Every long-lived manager (BuildManager, InstallManager, etc.) MUST use
 * this — never raw println / Log — so we keep a single, filterable channel.
 */
class AppLogger(private val bus: TerminalBus) {

    fun d(source: TerminalEvent.Source, tag: String, message: String) {
        android.util.Log.d(tag, message)
        bus.tryEmit(TerminalEvent(source, TerminalEvent.Level.DEBUG, tag, message))
    }

    fun i(source: TerminalEvent.Source, tag: String, message: String) {
        android.util.Log.i(tag, message)
        bus.tryEmit(TerminalEvent(source, TerminalEvent.Level.INFO, tag, message))
    }

    fun w(source: TerminalEvent.Source, tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) android.util.Log.w(tag, message, throwable)
        else android.util.Log.w(tag, message)
        bus.tryEmit(TerminalEvent(source, TerminalEvent.Level.WARN, tag, message))
    }

    fun e(source: TerminalEvent.Source, tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) android.util.Log.e(tag, message, throwable)
        else android.util.Log.e(tag, message)
        bus.tryEmit(TerminalEvent(source, TerminalEvent.Level.ERROR, tag, message))
    }
}
