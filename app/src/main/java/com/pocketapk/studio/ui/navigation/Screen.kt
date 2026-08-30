package com.pocketapk.studio.ui.navigation

/**
 * Strongly-typed navigation destinations.
 *
 * We deliberately keep routes as data classes — type-safe nav is cleaner
 * than stringly-typed routes when arguments (projectId, filePath) are involved.
 *
 * Routes are encoded to strings in [route] for use with NavHost.
 */
sealed class Screen(val route: String) {
    data object Home : Screen("home")

    data object NewProject : Screen("projects/new")

    data object OpenProject : Screen("projects/open")

    data object Settings : Screen("settings")

    data object BuildEnvironment : Screen("build_environment")

    /**
     * IDE route for an open project. The bottom-nav children share the
     * projectId arg.
     */
    data class Ide(val projectId: String) : Screen("ide/{$PROJECT_ID_ARG}") {
        companion object {
            const val PROJECT_ID_ARG = "projectId"
            fun routeFor(projectId: String) = "ide/$projectId"
        }
    }

    /**
     * A specific open file in a project's editor.
     */
    data class Editor(val projectId: String, val fileRelativePath: String) :
        Screen("ide/{${Ide.PROJECT_ID_ARG}}/editor?file={$FILE_ARG}") {
        companion object {
            const val FILE_ARG = "file"
            fun routeFor(projectId: String, fileRelativePath: String) =
                "ide/$projectId/editor?file=${java.net.URLEncoder.encode(fileRelativePath, "UTF-8")}"
        }
    }
}
