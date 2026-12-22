package com.roytech.diskova.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.rememberAsyncImagePainter
import com.roytech.diskova.storage.VaultFileCrypto
import java.io.File

@Composable
fun MediaPlayerScreen(
    filePath: String,
    isVideo: Boolean,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val rawFile = remember(filePath) { File(filePath) }

    val playableFile: File? = remember(filePath) {
        if (!rawFile.exists()) return@remember null
        if (rawFile.name.endsWith(".enc")) {
            val cleanName = rawFile.name.removeSuffix(".enc")
            VaultFileCrypto.decryptToCache(ctx, rawFile, cleanName)
        } else {
            rawFile
        }
    }

    DisposableEffect(filePath) {
        onDispose {
            VaultFileCrypto.wipeDecryptedCache(ctx)
        }
    }

    if (playableFile == null || !playableFile.exists()) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Unable to open file", color = Color.White)
                TextButton(onClick = onBack) { Text("Back", color = Color.White) }
            }
        }
        return
    }

    if (isVideo) {
        val player = remember(playableFile) {
            ExoPlayer.Builder(ctx).build().apply {
                setMediaItem(ExoMediaItem.fromUri(Uri.fromFile(playableFile)))
                prepare()
                playWhenReady = true
            }
        }
        DisposableEffect(playableFile) {
            onDispose { player.release() }
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        this.player = player
                        useController = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            TextButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) { Text("Back", color = Color.White) }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            Image(
                painter = rememberAsyncImagePainter(playableFile),
                contentDescription = "Image",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            TextButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) { Text("Back", color = Color.White) }
        }
    }
}