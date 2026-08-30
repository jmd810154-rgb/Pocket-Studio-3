package com.pocketapk.studio.core.model

import kotlinx.serialization.Serializable

/**
 * A detected build tool and whether it is available on-device.
 *
 * The Build Environment screen renders this as:
 *   JDK               ✓ Available
 *   Android SDK       ✗ Missing
 */
@Serializable
data class BuildTool(
    val name: String,
    val available: Boolean,
    val version: String? = null,
    val path: String? = null,
    val missingReason: String? = null
)

/**
 * Snapshot of the entire local build environment.
 */
@Serializable
data class BuildEnvironment(
    val tools: List<BuildTool>,
    val deviceAbi: String,
    val androidApiLevel: Int,
    val availableStorageBytes: Long,
    val recommendedStorageBytes: Long,
    val isSuitable: Boolean
) {
    val isReady: Boolean get() = tools.all { it.available }

    /** Lookup helper used by the Build Environment screen. */
    fun tool(name: String): BuildTool? = tools.firstOrNull { it.name == name }
}
