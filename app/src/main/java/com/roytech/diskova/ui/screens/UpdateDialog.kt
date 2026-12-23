package com.roytech.diskova.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roytech.diskova.services.UpdateInfo
import com.roytech.diskova.services.UpdateManager
import com.roytech.diskova.ui.theme.CardBlack
import com.roytech.diskova.ui.theme.DeepBlack
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun UpdateDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0) }
    var downloadedFile by remember { mutableStateOf<File?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        containerColor = DeepBlack,
        title = {
            Text(
                if (downloadedFile == null) "Update Available v${info.versionName}" else "Ready to Install",
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    UpdateManager.UPDATE_MESSAGE,
                    color = Color.White,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))

                if (downloading || progress > 0) {
                    CircularTubeProgress(progress = progress)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (progress < 100) "Downloading update... $progress%"
                        else "Download complete — ready to install",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }

                errorMsg?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = RoyTechRed, fontSize = 12.sp)
                }

                if (downloadedFile != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Install this update to restart DISKOVA with v${info.versionName}.\nAll your saved media, documents, vault PIN, schedules and KEPT data remain intact.",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            if (downloadedFile == null) {
                Button(
                    enabled = !downloading,
                    onClick = {
                        scope.launch {
                            downloading = true
                            errorMsg = null
                            progress = 0
                            if (!UpdateManager.canInstallPackages(ctx)) {
                                UpdateManager.openInstallPermissionSettings(ctx)
                                downloading = false
                                errorMsg = "Allow 'Install unknown apps' for DISKOVA, then tap download again."
                                return@launch
                            }
                            val file = UpdateManager.downloadApk(
                                context = ctx,
                                apkUrl = info.apkUrl,
                                versionName = info.versionName,
                                onProgress = { p -> progress = p }
                            )
                            downloading = false
                            if (file != null) {
                                progress = 100
                                downloadedFile = file
                            } else {
                                errorMsg = "Download failed. Check your connection and try again."
                            }
                        }
                    }
                ) {
                    Text("DOWNLOAD UPDATE")
                }
            } else {
                Button(
                    onClick = {
                        val file = downloadedFile
                        if (file != null) {
                            UpdateManager.installApk(ctx, file)
                            onDismiss()
                        }
                    }
                ) {
                    Text("INSTALL & RESTART")
                }
            }
        },
        dismissButton = {
            if (!downloading) {
                TextButton(onClick = onDismiss) {
                    Text("LATER", color = RoyTechRed)
                }
            }
        }
    )
}

@Composable
fun CircularTubeProgress(progress: Int) {
    Box(
        modifier = Modifier.size(110.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(110.dp)) {
            val stroke = 12f
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            // Background tube
            drawArc(
                color = CardBlack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Filled portion
            drawArc(
                color = RoyTechRed,
                startAngle = -90f,
                sweepAngle = 360f * (progress.coerceIn(0, 100) / 100f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$progress%",
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp
        )
    }
}