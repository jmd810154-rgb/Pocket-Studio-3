package com.pocketapk.studio.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.feature.apk.ApkOutputScreenRoute
import com.pocketapk.studio.feature.build.BuildScreen
import com.pocketapk.studio.feature.editor.FileExplorerScreen
import com.pocketapk.studio.feature.logcat.LogcatScreen
import com.pocketapk.studio.feature.run.RunScreen

/**
 * The IDE shell for an open project. Renders the top app bar with project
 * name + the bottom-nav across Files / Editor / Build / Run / Logcat / APK.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeScaffold(
    projectId: String,
    onOpenFile: (String) -> Unit,
    onBack: () -> Unit
) {
    val services = LocalServices.current
    var tab by remember { mutableStateOf(IdeTab.FILES) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            IdeDrawerContent(
                projectId = projectId,
                onNavigate = { tab = it }
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(projectNameOrPlaceholder(services, projectId)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { /* future: more menu */ }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More")
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    IdeTab.values().forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Icon(t.icon, contentDescription = t.label) },
                            label = { Text(t.label) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                when (tab) {
                    IdeTab.FILES -> FileExplorerScreen(
                        projectId = projectId,
                        onOpenFile = onOpenFile
                    )
                    IdeTab.EDITOR -> {
                        // Editor is normally file-scoped (selected from Files);
                        // show a hint when no file is selected yet.
                        com.pocketapk.studio.feature.editor.NoFileSelectedPlaceholder(
                            onOpenFilesTab = { tab = IdeTab.FILES }
                        )
                    }
                    IdeTab.BUILD -> BuildScreen(projectId = projectId)
                    IdeTab.RUN -> RunScreen(projectId = projectId)
                    IdeTab.LOGCAT -> LogcatScreen(projectId = projectId)
                    IdeTab.APK -> ApkOutputScreenRoute(projectId = projectId)
                }
            }
        }
    }
}

@Composable
private fun IdeDrawerContent(
    projectId: String,
    onNavigate: (IdeTab) -> Unit
) {
    Column {
        IdeTab.values().forEach { t ->
            NavigationDrawerItem(
                selected = false,
                onClick = { onNavigate(t) },
                icon = { Icon(t.icon, contentDescription = null) },
                label = { Text(t.label) }
            )
        }
    }
}

@Composable
private fun projectNameOrPlaceholder(
    services: com.pocketapk.studio.ServiceLocator,
    projectId: String
): String {
    val project = remember(projectId) {
        kotlinx.coroutines.runBlocking {
            services.projectRepository.getProject(projectId)
        }
    }
    return project?.name ?: "Pocket APK Studio"
}
