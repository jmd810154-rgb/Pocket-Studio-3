package com.pocketapk.studio.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.feature.apk.ApkOutputScreenRoute
import com.pocketapk.studio.feature.build.BuildScreen
import com.pocketapk.studio.feature.editor.CodeEditorScreen
import com.pocketapk.studio.feature.editor.FileExplorerScreen
import com.pocketapk.studio.feature.home.HomeScreen
import com.pocketapk.studio.feature.logcat.LogcatScreen
import com.pocketapk.studio.feature.projects.NewProjectScreen
import com.pocketapk.studio.feature.run.RunScreen
import com.pocketapk.studio.feature.settings.BuildEnvironmentScreen
import com.pocketapk.studio.feature.settings.SettingsScreen

@Composable
fun PocketApkStudioNavHost() {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = Screen.Home.route) {

        composable(Screen.Home.route) {
            HomeScreen(
                onNewProject = { nav.navigate(Screen.NewProject.route) },
                onOpenProject = { nav.navigate(Screen.OpenProject.route) },
                onOpenRecent = { id -> nav.navigate(Screen.Ide.routeFor(id)) },
                onOpenSettings = { nav.navigate(Screen.Settings.route) },
                onOpenBuildEnvironment = { nav.navigate(Screen.BuildEnvironment.route) }
            )
        }

        composable(Screen.NewProject.route) {
            NewProjectScreen(
                onCancel = { nav.popBackStack() },
                onCreated = { id -> nav.navigate(Screen.Ide.routeFor(id)) {
                    popUpTo(Screen.Home.route)
                } }
            )
        }

        composable(Screen.OpenProject.route) {
            // V1: reuses Home's "recent projects" UI as the opener. Re-routing
            // through here keeps the nav graph honest and lets us later plug in
            // a SAF/ZIP import without touching HomeScreen.
            HomeScreen(
                onNewProject = { nav.navigate(Screen.NewProject.route) },
                onOpenProject = { nav.popBackStack() },
                onOpenRecent = { id -> nav.navigate(Screen.Ide.routeFor(id)) },
                onOpenSettings = { nav.navigate(Screen.Settings.route) },
                onOpenBuildEnvironment = { nav.navigate(Screen.BuildEnvironment.route) }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { nav.popBackStack() })
        }

        composable(Screen.BuildEnvironment.route) {
            BuildEnvironmentScreen(onBack = { nav.popBackStack() })
        }

        composable(
            route = "ide/{${Screen.Ide.PROJECT_ID_ARG}}",
            arguments = listOf(navArgument(Screen.Ide.PROJECT_ID_ARG) { type = NavType.StringType })
        ) { backStack ->
            val projectId = backStack.arguments?.getString(Screen.Ide.PROJECT_ID_ARG).orEmpty()
            IdeScaffold(
                projectId = projectId,
                onOpenFile = { rel -> nav.navigate(Screen.Editor.routeFor(projectId, rel)) },
                onBack = { nav.popBackStack() }
            )
        }

        composable(
            route = "ide/{${Screen.Ide.PROJECT_ID_ARG}}/editor?file={${Screen.Editor.FILE_ARG}}",
            arguments = listOf(
                navArgument(Screen.Ide.PROJECT_ID_ARG) { type = NavType.StringType },
                navArgument(Screen.Editor.FILE_ARG) { type = NavType.StringType }
            )
        ) { backStack ->
            val projectId = backStack.arguments?.getString(Screen.Ide.PROJECT_ID_ARG).orEmpty()
            val file = java.net.URLDecoder.decode(
                backStack.arguments?.getString(Screen.Editor.FILE_ARG).orEmpty(), "UTF-8"
            )
            CodeEditorScreen(
                projectId = projectId,
                initialFileRelativePath = file,
                onBack = { nav.popBackStack() }
            )
        }
    }
}
