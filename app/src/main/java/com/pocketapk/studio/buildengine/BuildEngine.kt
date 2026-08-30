package com.pocketapk.studio.buildengine

import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.model.BuildConsoleLine
import com.pocketapk.studio.core.model.BuildError
import com.pocketapk.studio.core.model.BuildStatus
import kotlinx.coroutines.flow.Flow

/**
 * Build engine abstraction. The local Gradle engine is the V1
 * implementation; cloud builds may be added later by providing another
 * implementation of this interface.
 *
 * All operations are suspend so they can run on Dispatchers.IO, and they
 * stream build console lines via [observeBuildConsole] so the Build screen
 * can render real-time progress.
 */
interface BuildEngine {
    /** Validates that the project is buildable. */
    suspend fun validateProject(projectId: String): AppResult<Unit>

    /**
     * Starts a Debug build. Returns immediately; the actual progress is
     * observable via [observeBuildStatus] / [observeBuildConsole].
     */
    suspend fun buildDebug(projectId: String): AppResult<Unit>

    /** Cancels an active build. Best-effort. */
    suspend fun cancelBuild(projectId: String): AppResult<Unit>

    /** Stream of build status changes. */
    fun observeBuildStatus(projectId: String): Flow<BuildStatus>

    /** Stream of build console lines (stdout/stderr/progress). */
    fun observeBuildConsole(projectId: String): Flow<List<BuildConsoleLine>>

    /** Returns the path to the produced Debug APK, or null if none yet. */
    suspend fun locateDebugApk(projectId: String): java.io.File?
}
