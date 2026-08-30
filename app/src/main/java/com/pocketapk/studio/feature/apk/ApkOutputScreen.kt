package com.pocketapk.studio.feature.apk

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketapk.studio.LocalServices
import java.text.DateFormat
import java.util.Date

@Composable
fun ApkOutputScreenRoute(projectId: String) {
    val services = LocalServices.current
    val vm: ApkOutputViewModel = viewModel(
        factory = ApkOutputViewModel.factory(
            services.apkOutputManager,
            services.apkInstaller,
            services.projectRepository,
            services.buildEngine,
            projectId
        )
    )
    val state by vm.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("APK Outputs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Button(onClick = vm::captureCurrent) { Text("Capture Latest") }
        }
        Spacer(Modifier.height(8.dp))

        if (state.apks.isEmpty()) {
            Text(
                "No captured APKs yet. Build a project, then press 'Capture Latest'.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.apks, key = { it.file.absolutePath }) { apk ->
                ApkRow(
                    apk = apk,
                    packageName = state.packageName,
                    onInstall = { vm.install(apk) },
                    onShare = { shareApk(apk) },
                    onDelete = { vm.delete(apk) }
                )
            }
        }
    }
}

@Composable
private fun ApkRow(
    apk: ApkInfo,
    packageName: String?,
    onInstall: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val ctx = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
            Text(apk.file.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "Size: ${apk.sizeBytes / 1024} KB",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Created: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(apk.createdAtMs))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (packageName != null) {
                Text(
                    "Package: $packageName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onInstall) { Icon(Icons.Filled.InstallMobile, "Install") }
                IconButton(onClick = onShare) { Icon(Icons.Filled.Share, "Share / Export") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete") }
            }
        }
    }
}

private fun shareApk(apk: ApkInfo) {
    // The actual share intent launch happens via the host Activity.
    // For simplicity in V1, we surface it via a static intent extra in a
    // shared holder; the calling Activity picks it up and starts the chooser.
    PendingShare.requestedShareApkPath = apk.file.absolutePath
}
