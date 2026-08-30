package com.pocketapk.studio

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.pocketapk.studio.buildengine.BuildEnvironmentDetector
import com.pocketapk.studio.buildengine.LocalGradleBuildEngine
import com.pocketapk.studio.buildengine.ProjectValidator
import com.pocketapk.studio.core.common.AppConstants
import com.pocketapk.studio.core.common.AppLogger
import com.pocketapk.studio.core.common.DefaultDispatcherProvider
import com.pocketapk.studio.core.common.DispatcherProvider
import com.pocketapk.studio.core.filesystem.LocalFileRepository
import com.pocketapk.studio.core.filesystem.LocalProjectRepository
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.preferences.DataStorePreferencesRepository
import com.pocketapk.studio.core.preferences.PreferencesRepository
import com.pocketapk.studio.core.process.LocalProcessRunner
import com.pocketapk.studio.core.process.ProcessRunner
import com.pocketapk.studio.core.terminal.TerminalBus
import com.pocketapk.studio.feature.apk.ApkInstaller
import com.pocketapk.studio.feature.apk.ApkOutputManager
import com.pocketapk.studio.feature.logcat.LogcatManager
import kotlinx.serialization.json.Json
import java.io.File

/**
 * The Application class acts as a lightweight manual DI graph.
 *
 * V1 deliberately does not pull in Hilt/Koin — keeping dependencies minimal
 * is a hard requirement from the master prompt, and the dependency graph at
 * V1 is small enough to wire by hand. Every long-lived singleton lives here,
 * and feature screens request what they need via the [ServiceLocator].
 */
class PocketApkStudioApp : Application() {

    private lateinit var _locator: ServiceLocator
    val locator: ServiceLocator get() = _locator

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()

        val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        val terminalBus = TerminalBus()
        val logger = AppLogger(terminalBus)
        val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider()

        val projectsDir = File(filesDir, AppConstants.PROJECTS_DIR).apply { mkdirs() }
        val apkOutputsDir = File(filesDir, AppConstants.APK_OUTPUTS_DIR).apply { mkdirs() }
        val buildCacheDir = File(filesDir, AppConstants.BUILD_CACHE_DIR).apply { mkdirs() }

        val projectRepository = LocalProjectRepository(filesDir, json).also {
            // hydrate in-memory project list on a background thread
            kotlinx.coroutines.runBlocking { it.load() }
        }
        val preferencesRepository = DataStorePreferencesRepository(this)
        val processRunner: ProcessRunner = LocalProcessRunner()

        val environmentDetector = BuildEnvironmentDetector(
            context = this,
            logger = logger,
            dispatcherProvider = dispatcherProvider
        )
        val projectValidator = ProjectValidator(projectRepository)
        val buildEngine = LocalGradleBuildEngine(
            context = this,
            projectRepository = projectRepository,
            processRunner = processRunner,
            environmentDetector = environmentDetector,
            projectValidator = projectValidator,
            logger = logger,
            dispatcherProvider = dispatcherProvider,
            buildCacheDir = buildCacheDir
        )

        val apkInstaller = ApkInstaller(this)
        val apkOutputManager = ApkOutputManager(apkOutputsDir, projectRepository)
        val logcatManager = LogcatManager(logger, dispatcherProvider)

        _locator = ServiceLocator(
            app = this,
            json = json,
            logger = logger,
            dispatcherProvider = dispatcherProvider,
            terminalBus = terminalBus,
            projectRepository = projectRepository,
            preferencesRepository = preferencesRepository,
            processRunner = processRunner,
            environmentDetector = environmentDetector,
            projectValidator = projectValidator,
            buildEngine = buildEngine,
            apkInstaller = apkInstaller,
            apkOutputManager = apkOutputManager,
            logcatManager = logcatManager,
            projectsDir = projectsDir,
            apkOutputsDir = apkOutputsDir,
            buildCacheDir = buildCacheDir
        )
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                AppConstants.BUILD_SERVICE_CHANNEL_ID,
                getString(R.string.build_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.build_service_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }
}

/**
 * Hand-rolled service locator. Singletons live here for the lifetime of the
 * process; ViewModels obtain references via `androidApplication()` from the
 * Compose local.
 */
data class ServiceLocator(
    val app: Application,
    val json: Json,
    val logger: AppLogger,
    val dispatcherProvider: DispatcherProvider,
    val terminalBus: TerminalBus,
    val projectRepository: ProjectRepository,
    val preferencesRepository: PreferencesRepository,
    val processRunner: ProcessRunner,
    val environmentDetector: BuildEnvironmentDetector,
    val projectValidator: ProjectValidator,
    val buildEngine: LocalGradleBuildEngine,
    val apkInstaller: ApkInstaller,
    val apkOutputManager: ApkOutputManager,
    val logcatManager: LogcatManager,
    val projectsDir: java.io.File,
    val apkOutputsDir: java.io.File,
    val buildCacheDir: java.io.File
)
