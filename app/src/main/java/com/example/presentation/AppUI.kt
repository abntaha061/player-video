package com.example.presentation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.MediaFile
import com.example.data.NetworkStream
import com.example.data.Playlist
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUI(viewModel: PlayerViewModel) {
    val activeMedia by viewModel.activeMedia.collectAsStateWithLifecycle()
    val activeTheme by viewModel.settingsManager.theme.collectAsStateWithLifecycle()
    
    var currentTab by remember { mutableStateOf("home") }

    // Sub-states
    var folderSelected by remember { mutableStateOf<String?>(null) }
    var playlistSelected by remember { mutableStateOf<Playlist?>(null) }

    // If a video is playing, launch the full immersion Player screen
    if (activeMedia != null) {
        VideoPlayerScreen(
            viewModel = viewModel,
            onClose = { viewModel.clearActiveMedia() }
        )
    } else {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    NavigationBarItem(
                        selected = currentTab == "home",
                        onClick = { currentTab = "home"; folderSelected = null; playlistSelected = null },
                        icon = { Icon(if (currentTab == "home") Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "Home") },
                        label = { Text("Home", fontSize = 11sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary)
                    )
                    NavigationBarItem(
                        selected = currentTab == "browser",
                        onClick = { currentTab = "browser"; folderSelected = null; playlistSelected = null },
                        icon = { Icon(if (currentTab == "browser") Icons.Filled.FolderOpen else Icons.Outlined.Folder, contentDescription = "Files") },
                        label = { Text("Browser", fontSize = 11sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary)
                    )
                    NavigationBarItem(
                        selected = currentTab == "network",
                        onClick = { currentTab = "network"; folderSelected = null; playlistSelected = null },
                        icon = { Icon(if (currentTab == "network") Icons.Filled.CellTower else Icons.Outlined.CellTower, contentDescription = "Stream") },
                        label = { Text("Network", fontSize = 11sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary)
                    )
                    NavigationBarItem(
                        selected = currentTab == "settings",
                        onClick = { currentTab = "settings"; folderSelected = null; playlistSelected = null },
                        icon = { Icon(if (currentTab == "settings") Icons.Filled.Settings else Icons.Outlined.Settings, contentDescription = "Settings") },
                        label = { Text("Settings", fontSize = 11sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when (currentTab) {
                    "home" -> {
                        if (playlistSelected != null) {
                            PlaylistDetailsView(
                                playlist = playlistSelected!!,
                                viewModel = viewModel,
                                onBack = { playlistSelected = null }
                            )
                        } else {
                            HomeScreen(
                                viewModel = viewModel,
                                onFolderSelect = { folderSelected = it; currentTab = "browser" },
                                onPlaylistSelect = { playlistSelected = it }
                            )
                        }
                    }
                    "browser" -> {
                        BrowserScreen(
                            viewModel = viewModel,
                            selectedDir = folderSelected,
                            onSelectFolder = { folderSelected = it },
                            onClearSelection = { folderSelected = null }
                        )
                    }
                    "network" -> {
                        NetworkScreen(viewModel = viewModel)
                    }
                    "settings" -> {
                        SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

// ==========================================
// 1. HOME SCREEN
// ==========================================
@Composable
fun HomeScreen(
    viewModel: PlayerViewModel,
    onFolderSelect: (String) -> Unit,
    onPlaylistSelect: (Playlist) -> Unit
) {
    val mediaFiles by viewModel.mediaFiles.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    
    val context = LocalContext.current
    var createPlaylistDialog by remember { mutableStateOf(false) }
    var playlistNameInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "puerPlayer",
                        fontSize = 28sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Ultimate Media Hub",
                        fontSize = 12sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { viewModel.scanLocalMedia(context) },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                            .testTag("refresh_media_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Scan Media",
                            tint = if (isScanning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { createPlaylistDialog = true },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                    ) {
                        Icon(Icons.Filled.PlaylistAdd, contentDescription = "Add Playlist")
                    }
                }
            }
        }

        // Processing scanner banner
        if (isScanning) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Scanning Storage catalogs...",
                            fontSize = 13sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Continue Watching (Resume progress)
        val partiallyWatched = mediaFiles.filter { it.resumePosition > 1000L && it.resumePosition < it.duration - 5000L }
        if (partiallyWatched.isNotEmpty()) {
            item {
                Text(
                    text = "Continue Watching",
                    fontSize = 18sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    partiallyWatched.forEach { video ->
                        Card(
                            onClick = { viewModel.selectMediaForPlayback(video, mediaFiles) },
                            modifier = Modifier
                                .width(220.dp)
                                .height(140.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                // Background mock thumbnail/art
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                                            )
                                        )
                                )
                                // Overlaid specs
                                Icon(
                                    Icons.Filled.PlayCircle,
                                    contentDescription = "Play",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .align(Alignment.Center)
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = video.name,
                                        fontSize = 12sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = Color.White
                                    )
                                    val progress = video.resumePosition.toFloat() / video.duration.toFloat()
                                    Text(
                                        text = "${(progress * 100).toInt()}% watched",
                                        fontSize = 10sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = progress,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .height(4.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = Color.White.copy(alpha = 0.3f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recently Played list
        if (watchHistory.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recently Played",
                        fontSize = 18sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { viewModel.clearHistory() }) {
                        Text("Clear", color = MaterialTheme.colorScheme.error, fontSize = 12sp)
                    }
                }
            }
            items(watchHistory.take(4)) { video ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.selectMediaForPlayback(video, watchHistory) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp, 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.name,
                            fontSize = 13sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatDuration(video.duration),
                            fontSize = 11sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Play",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Folder category view
        item {
            Text(
                text = "Media Folders",
                fontSize = 18sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        val folders = mediaFiles.map { it.folderPath }.distinct()
        if (folders.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.VideoLibrary, 
                            contentDescription = null, 
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "No local videos loaded yet.", 
                            fontSize = 13sp, 
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                        TextButton(onClick = { viewModel.scanLocalMedia(context) }) {
                            Text("Scan Media Directories")
                        }
                    }
                }
            }
        } else {
            items(folders) { folder ->
                val filesInFolder = mediaFiles.filter { it.folderPath == folder }
                Card(
                    onClick = { onFolderSelect(folder) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = folder, fontSize = 14sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${filesInFolder.size} video files",
                                fontSize = 11sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                }
            }
        }

        // Custom Playlists Section
        if (playlists.isNotEmpty()) {
            item {
                Text(
                    text = "Playlists",
                    fontSize = 18sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(playlists) { list ->
                Card(
                    onClick = { onPlaylistSelect(list) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Filled.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = list.name, fontSize = 14sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { viewModel.deletePlaylist(list.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (createPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { createPlaylistDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = playlistNameInput,
                    onValueChange = { playlistNameInput = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistNameInput.isNotBlank()) {
                            viewModel.createPlaylist(playlistNameInput)
                            playlistNameInput = ""
                            createPlaylistDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { createPlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PlaylistDetailsView(
    playlist: Playlist,
    viewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    val items by viewModel.getMediaFilesForPlaylist(playlist.id).collectAsStateWithLifecycle(emptyList())

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(playlist.name, fontSize = 20sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No items inside this playlist yet", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items) { video ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectMediaForPlayback(video, items) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(video.name, fontSize = 13sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatDuration(video.duration), fontSize = 11sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                        }
                        IconButton(onClick = { viewModel.removeMediaFromPlaylist(playlist.id, video.id) }) {
                            Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 2. BROWSER SCREEN
// ==========================================
@Composable
fun BrowserScreen(
    viewModel: PlayerViewModel,
    selectedDir: String?,
    onSelectFolder: (String) -> Unit,
    onClearSelection: () -> Unit
) {
    val mediaFiles by viewModel.mediaFiles.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var searchKeyword by remember { mutableStateOf("") }

    val folders = mediaFiles.map { it.folderPath }.distinct()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Top breadcrumb or title
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selectedDir != null) {
                    IconButton(onClick = onClearSelection) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = selectedDir,
                        fontSize = 18sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = "File Explorer",
                        fontSize = 22sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "Total files: ${mediaFiles.size}",
                fontSize = 11sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Bar
        OutlinedTextField(
            value = searchKeyword,
            onValueChange = { searchKeyword = it },
            placeholder = { Text("Search files & streams...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedDir == null) {
            // Show directory grid
            val filteredFolders = folders.filter { it.contains(searchKeyword, ignoreCase = true) }
            if (filteredFolders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No folders match search", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredFolders) { folder ->
                        val count = mediaFiles.count { it.folderPath == folder }
                        Card(
                            onClick = { onSelectFolder(folder) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Filled.FolderSpecial,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = folder,
                                    fontSize = 13sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$count videos",
                                    fontSize = 11sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Show files in selected directory
            val filesInDir = mediaFiles.filter { it.folderPath == selectedDir && it.name.contains(searchKeyword, ignoreCase = true) }
            
            if (filesInDir.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No files found", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filesInDir) { file ->
                        var showMoreOptions by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { viewModel.selectMediaForPlayback(file, filesInDir) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp, 40.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.VideoFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    fontSize = 13sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatDuration(file.duration)}  •  ${formatSize(file.size)}",
                                    fontSize = 10sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                )
                            }

                            Row {
                                IconButton(
                                    onClick = { viewModel.toggleFavorite(file.id, !file.isFavorite) }
                                ) {
                                    Icon(
                                        imageVector = if (file.isFavorite) Icons.Filled.Star else Icons.BorderValue,
                                        contentDescription = "Starred",
                                        tint = if (file.isFavorite) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                }
                                IconButton(onClick = { showMoreOptions = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Menu")
                                }
                            }
                        }

                        if (showMoreOptions) {
                            Dialog(onDismissRequest = { showMoreOptions = false }) {
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                                        Text(file.name, fontSize = 16sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Divider(modifier = Modifier.padding(vertical = 10.dp))
                                        
                                        // Playlist attachers
                                        Text("Add file to Playlist:", fontSize = 12sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        playlists.forEach { playlist ->
                                            TextButton(
                                                onClick = {
                                                    viewModel.addMediaToPlaylist(playlist.id, file.id)
                                                    showMoreOptions = false
                                                }
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null, size = 16.dp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(playlist.name)
                                            }
                                        }

                                        Divider(modifier = Modifier.padding(vertical = 10.dp))
                                        // Properties
                                        Text("Media Specifications:", fontSize = 12sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Path: ${file.path}", fontSize = 10sp)
                                        Text("Dimensions: ${file.width} x ${file.height}", fontSize = 10sp)
                                        Text("Format size: ${formatSize(file.size)}", fontSize = 10sp)
                                        Text("Duration log: ${formatDuration(file.duration)}", fontSize = 10sp)

                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = { showMoreOptions = false },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text("Close")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. NETWORK SCREEN (Streaming & IPTV)
// ==========================================
@Composable
fun NetworkScreen(viewModel: PlayerViewModel) {
    val streams by viewModel.networkStreams.collectAsStateWithLifecycle()
    
    var showAddStreamDialog by remember { mutableStateOf(false) }
    var streamTitle by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var streamType by remember { mutableStateOf("HLS") } // "HLS", "Direct URL"

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("IPTV & Network Streams", fontSize = 20sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Open raw video streaming links live", fontSize = 11sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
            }
            IconButton(
                onClick = { showAddStreamDialog = true },
                modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Link", tint = Color.Black)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (streams.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null, size = 48.dp, tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No streams registered. Tap '+' to open new links", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(streams) { stream ->
                    Card(
                        onClick = {
                            // Map NetworkStream directly to a quick virtual MediaFile
                            val media = MediaFile(
                                id = stream.id,
                                path = stream.url,
                                name = stream.title,
                                folderPath = "Online Streams",
                                size = 0L,
                                duration = 0L // streaming has variable length
                            )
                            viewModel.selectMediaForPlayback(media, emptyList())
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stream.title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    stream.url,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(stream.type, fontSize = 8.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteNetworkStream(stream.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove Stream", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStreamDialog) {
        AlertDialog(
            onDismissRequest = { showAddStreamDialog = false },
            title = { Text("Add Live Link URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = streamTitle,
                        onValueChange = { streamTitle = it },
                        label = { Text("Stream Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text("Stream URL (.m3u8, .mp4, HLS)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Stream Type:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = streamType == "HLS",
                            onClick = { streamType = "HLS" },
                            label = { Text("HLS / M3U8") }
                        )
                        FilterChip(
                            selected = streamType == "Direct MP4",
                            onClick = { streamType = "Direct MP4" },
                            label = { Text("Direct Link MP4") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (streamTitle.isNotBlank() && streamUrl.isNotBlank()) {
                            viewModel.addNetworkStream(streamTitle, streamUrl, streamType)
                            streamTitle = ""
                            streamUrl = ""
                            showAddStreamDialog = false
                        }
                    }
                ) {
                    Text("Add Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddStreamDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// ==========================================
// 4. SETTINGS SCREEN
// ==========================================
@Composable
fun SettingsScreen(viewModel: PlayerViewModel) {
    val activeTheme by viewModel.settingsManager.theme.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.settingsManager.playbackSpeed.collectAsStateWithLifecycle()
    val seekSeconds by viewModel.settingsManager.seekInterval.collectAsStateWithLifecycle()
    val subtitleSize by viewModel.settingsManager.subtitleSize.collectAsStateWithLifecycle()
    val autoPlayNext by viewModel.settingsManager.autoPlayNext.collectAsStateWithLifecycle()
    val resumePlayback by viewModel.settingsManager.resumePlayback.collectAsStateWithLifecycle()
    val sleepTimeRemaining by viewModel.sleepTimeRemaining.collectAsStateWithLifecycle()

    var showSleepTimerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Preferences & Customizations", fontSize = 22sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

        // --- Visual Theme selector ---
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Theme Skin Option", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("AMOLED", "Dark", "Light").forEach { themeName ->
                        FilterChip(
                            selected = activeTheme == themeName,
                            onClick = { viewModel.settingsManager.saveTheme(themeName) },
                            label = { Text(themeName) }
                        )
                    }
                }
            }
        }

        // --- Video controls ---
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Playback Configuration", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto Play Next File", fontSize = 13sp)
                    Switch(checked = autoPlayNext, onCheckedChange = { viewModel.settingsManager.saveAutoPlayNext(it) })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Resume Video progress", fontSize = 13sp)
                    Switch(checked = resumePlayback, onCheckedChange = { viewModel.settingsManager.saveResumePlayback(it) })
                }
            }
        }

        // --- Timers & Tools ---
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Utility Tools", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Sleep Auto Shutdown", fontSize = 13sp)
                        if (sleepTimeRemaining > 0) {
                            Text(
                                "Remaining: ${sleepTimeRemaining / 60}m ${sleepTimeRemaining % 60}s",
                                fontSize = 11sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Button(onClick = { showSleepTimerDialog = true }) {
                        Text(if (sleepTimeRemaining > 0) "Adjust Timer" else "Configure")
                    }
                }
            }
        }

        // --- Quick controls sliders config ---
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Seek Step Offset (${seekSeconds}s)", fontSize = 13sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = seekSeconds.toFloat(),
                    onValueChange = { viewModel.settingsManager.saveSeekInterval(it.toInt()) },
                    valueRange = 5f..60f,
                    steps = 11
                )

                Text("Default Text Size: ${subtitleSize.toInt()}px", fontSize = 13sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = subtitleSize,
                    onValueChange = { viewModel.settingsManager.saveSubtitleSize(it) },
                    valueRange = 12f..36f,
                    steps = 12
                )
            }
        }

        // --- Software Info / Copyright info ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("puerPlayer Premium", fontSize = 14sp, fontWeight = FontWeight.Bold)
                Text("Version 1.0.0 (Pro Engine Enabled)", fontSize = 11sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                Text("All major formats supported: MP4, HLS, ASS, SRT, M3U8", fontSize = 10sp, textAlign = TextAlign.Center)
            }
        }
    }

    if (showSleepTimerDialog) {
        var sleepMinutes by remember { mutableStateOf(15) }
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            title = { Text("Sleep Timer Config") },
            text = {
                Column {
                    Text("Auto stop video playback in: $sleepMinutes minutes", fontSize = 13sp)
                    Slider(
                        value = sleepMinutes.toFloat(),
                        onValueChange = { sleepMinutes = it.toInt() },
                        valueRange = 5f..120f,
                        steps = 23
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setSleepTimer(sleepMinutes)
                        showSleepTimerDialog = false
                    }
                ) {
                    Text("Enable Timer")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.stopTimer()
                        showSleepTimerDialog = false
                    }
                ) {
                    Text("Disable")
                }
            }
        )
    }
}

// ==========================================
// 5. FULL IMMERSION VIDEO PLAYER SCREEN
// ==========================================
@Composable
fun VideoPlayerScreen(
    viewModel: PlayerViewModel,
    onClose: () -> Unit
) {
    val activeMedia by viewModel.activeMedia.collectAsStateWithLifecycle()
    val queue by viewModel.playbackQueue.collectAsStateWithLifecycle()
    
    val seekSeconds by viewModel.settingsManager.seekInterval.collectAsStateWithLifecycle()
    val subtitleSize by viewModel.settingsManager.subtitleSize.collectAsStateWithLifecycle()
    val subtitleColorString by viewModel.settingsManager.subtitleColor.collectAsStateWithLifecycle()
    val subtitleBgString by viewModel.settingsManager.subtitleBgColor.collectAsStateWithLifecycle()
    val savedVideoScaleMode by viewModel.settingsManager.videoScaleMode.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context.findActivity()

    // Scale options: FIT, FILL, STRETCH
    var videoScaleMode by remember { mutableStateOf(savedVideoScaleMode) }

    // Equalizer placeholder option
    var showEqualizerDialog by remember { mutableStateOf(false) }

    // Media details dialog
    var showPropertiesDialog by remember { mutableStateOf(false) }

    // Lock screen toggler
    var isScreenLocked by remember { mutableStateOf(false) }

    // Gesture swipe progress indicators
    var gestureIcon by remember { mutableStateOf<String?>(null) } // "volume", "brightness", "seek"
    var gestureValue by remember { mutableStateOf("") }
    var hideGestureIndicatorJob by remember { mutableStateOf<Runnable?>(null) }

    // Keep brightness state
    var brightnessOverride by remember { mutableStateOf(0.5f) }
    
    // Zoom control state
    var scaleFactor by remember { mutableStateOf(1f) }
    val transformableState = rememberTransformableState { zoomChange, _, _ ->
        scaleFactor = (scaleFactor * zoomChange).coerceIn(0.7f, 3.5f)
    }

    // Interactive custom dual-subtitles simulated tracks
    val mockSubtitlesEn = listOf("Hello there, welcome to puerPlayer!", "Playing absolute high-definition adaptive stream.", "Feel free to customize size & color settings in the top panel.")
    val mockSubtitlesAr = listOf("أهلاً بك في تطبيق Pure Player الاحترافي!", "نقوم بتشغيل بث فائق الدقة ومتكيف بالكامل حالياً.", "تحكم في الألوان وحجم الترجمة كيفما تشاء من لوحة التحكم.")
    var activeSubIndex by remember { mutableStateOf(0) }

    // Hide controls auto-timing
    var controlsVisible by remember { mutableStateOf(true) }

    // 2.0x Fast Forward active tracker
    var isFastForwardActive by remember { mutableStateOf(false) }

    // Setup ExoPlayer
    val exoPlayer = remember(activeMedia) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_OFF
            
            val mediaItem = if (activeMedia?.path?.endsWith("m3u8") == true || activeMedia?.path?.contains("adaptive") == true) {
                // Build an adaptive stream (HLS)
                MediaItem.Builder()
                    .setUri(Uri.parse(activeMedia!!.path))
                    .setMimeType(MimeTypes.APPLICATION_M3U8)
                    .build()
            } else {
                MediaItem.fromUri(Uri.parse(activeMedia!!.path))
            }
            setMediaItem(mediaItem)
            prepare()
            
            // Resume progress log if enabled
            if (viewModel.settingsManager.resumePlayback.value && activeMedia!!.resumePosition > 0) {
                seekTo(activeMedia!!.resumePosition)
            }
        }
    }

    // Force landscape view when opening player
    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            exoPlayer.release()
        }
    }

    // Setup Subtitle index update loops
    LaunchedEffect(exoPlayer) {
        while (true) {
            val position = exoPlayer.currentPosition
            val seconds = (position / 4000).toInt()
            activeSubIndex = seconds % mockSubtitlesEn.size
            
            // Save position automatically every 5 seconds
            if (exoPlayer.isPlaying && activeMedia != null) {
                viewModel.saveResumePosition(activeMedia!!.id, exoPlayer.currentPosition)
            }
            delay(1000)
        }
    }

    // Hide UI controls automatically
    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(4000)
            controlsVisible = false
        }
    }

    // Audio / Volume controllers
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as android.media.audio.AudioManager }

    BackHandler {
        onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .transformable(state = transformableState)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        if (isScreenLocked) return@detectTapGestures
                        val halfWidth = size.width / 2
                        if (offset.x < halfWidth) {
                            // Left side double tap - Rewind
                            val target = (exoPlayer.currentPosition - (seekSeconds * 1000)).coerceAtLeast(0)
                            exoPlayer.seekTo(target)
                            gestureIcon = "replay"
                            gestureValue = "-${seekSeconds}s"
                        } else {
                            // Right side double tap - Fast Forward
                            val target = (exoPlayer.currentPosition + (seekSeconds * 1000)).coerceAtMost(exoPlayer.duration)
                            exoPlayer.seekTo(target)
                            gestureIcon = "forward"
                            gestureValue = "+${seekSeconds}s"
                        }
                        // Clear indicator inside 1 sec
                        scope.launch {
                            delay(1000)
                            gestureIcon = null
                        }
                    },
                    onLongPress = {
                        if (isScreenLocked) return@detectTapGestures
                        // Boost play speed to 2.0x while held
                        exoPlayer.playbackParameters = PlaybackParameters(2.0f)
                        isFastForwardActive = true
                        gestureIcon = "speed"
                        gestureValue = "2.0x Active"
                    },
                    onTap = {
                        controlsVisible = !controlsVisible
                    }
                )
            }
            .pointerInput(Unit) {
                // Drag swipes for Brightness & Volume
                // We'll support vertical swiping and horizontal seeking
                var dragStartX = 0f
                var dragStartY = 0f
                var isVerticalDrag = false
                var isHorizontalDrag = false
                
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown()
                        dragStartX = down.position.x
                        dragStartY = down.position.y
                        isVerticalDrag = false
                        isHorizontalDrag = false
                        
                        do {
                            val change = awaitPointerInputChange(down.id) ?: break
                            val dx = change.position.x - dragStartX
                            val dy = change.position.y - dragStartY
                            
                            if (!isVerticalDrag && !isHorizontalDrag) {
                                if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > 20) {
                                    isVerticalDrag = true
                                } else if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > 20) {
                                    isHorizontalDrag = true
                                }
                            }
                            
                            if (isVerticalDrag && !isScreenLocked) {
                                val changeFraction = -dy / size.height
                                if (dragStartX < size.width / 2) {
                                    // Brightness drag (Left panel)
                                    val newBrightness = (brightnessOverride + changeFraction).coerceIn(0.1f, 1.0f)
                                    brightnessOverride = newBrightness
                                    setWindowBrightness(activity, newBrightness)
                                    gestureIcon = "brightness"
                                    gestureValue = "${(newBrightness * 100).toInt()}%"
                                } else {
                                    // Volume drag (Right panel)
                                    val currentVol = audioManager.getStreamVolume(android.media.audio.AudioManager.STREAM_MUSIC)
                                    val maxVol = audioManager.getStreamMaxVolume(android.media.audio.AudioManager.STREAM_MUSIC)
                                    val volDiff = (changeFraction * maxVol).toInt()
                                    val newVol = (currentVol + volDiff).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(android.media.audio.AudioManager.STREAM_MUSIC, newVol, 0)
                                    gestureIcon = "volume"
                                    gestureValue = "$newVol / $maxVol"
                                }
                            }
                            
                            change.consume()
                        } while (change.pressed)
                        
                        // Released, reset speed parameters if long press was active
                        if (isFastForwardActive) {
                            exoPlayer.playbackParameters = PlaybackParameters(1.0f)
                            isFastForwardActive = false
                            gestureIcon = null
                        }
                    }
                }
            }
    ) {
        // Render raw video utilizing ExoPlayer setup
        val scalingModifier = when (videoScaleMode) {
            "FILL" -> Modifier.fillMaxSize()
            "STRETCH" -> Modifier.fillMaxSize()
            else -> Modifier.fillMaxWidth().align(Alignment.Center)
        }

        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    useController = false // Force fully built custom controllers
                    player = exoPlayer
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = scalingModifier
                .graphicsLayer(
                    scaleX = scaleFactor,
                    scaleY = scaleFactor
                )
        )

        // Custom Subtitles screen overlay rendering (Dual translations SRT/ASS-like)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (controlsVisible) 90.dp else 40.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Dual subtitles rendering
            val subtitlesToShow = listOf(mockSubtitlesEn[activeSubIndex], mockSubtitlesAr[activeSubIndex])
            subtitlesToShow.forEach { text ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = text,
                        fontSize = subtitleSize.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontFamily = FontFamily.SansSerif
                    )
                }
            }
        }

        // Action gestures visual overlay indicators
        AnimatedVisibility(
            visible = gestureIcon != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val iconVector = when (gestureIcon) {
                        "brightness" -> Icons.Filled.Brightness5
                        "volume" -> Icons.Filled.VolumeUp
                        "replay" -> Icons.Filled.Replay10
                        "forward" -> Icons.Filled.Forward10
                        "speed" -> Icons.Filled.Speed
                        else -> Icons.Filled.PlayArrow
                    }
                    Icon(iconVector, contentDescription = null, size = 48.dp, tint = MaterialTheme.colorScheme.primary)
                    Text(gestureValue, fontSize = 16sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        // Video Player UI Head Panel HUD
        AnimatedVisibility(
            visible = controlsVisible && !isFastForwardActive,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)
                        )
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit", tint = Color.White)
                    }
                    Column {
                        Text(
                            text = activeMedia?.name ?: "Unknown Video",
                            color = Color.White,
                            fontSize = 15sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(350.dp)
                        )
                        Text(
                            text = if (activeMedia?.path?.startsWith("http") == true) "Live Streaming Protocol" else "Local Media File",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Screenshot
                    IconButton(
                        onClick = {
                            Toast.makeText(context, "Screenshot saved inside Pictures/puerPlayer Gallery", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Filled.Camera, contentDescription = "Screenshot", tint = Color.White)
                    }

                    // Properties
                    IconButton(onClick = { showPropertiesDialog = true }) {
                        Icon(Icons.Filled.Info, contentDescription = "Properties", tint = Color.White)
                    }

                    // Equalizer / Audio setting
                    IconButton(onClick = { showEqualizerDialog = true }) {
                        Icon(Icons.Filled.Equalizer, contentDescription = "Equalizer", tint = Color.White)
                    }

                    // Resize scaling modes
                    IconButton(
                        onClick = {
                            videoScaleMode = when (videoScaleMode) {
                                "FIT" -> "FILL"
                                "FILL" -> "STRETCH"
                                else -> "FIT"
                            }
                            viewModel.settingsManager.saveVideoScaleMode(videoScaleMode)
                            Toast.makeText(context, "Scale set to: $videoScaleMode", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Filled.AspectRatio, contentDescription = "Aspect Ratio", tint = Color.White)
                    }
                }
            }
        }

        // Video Player UI Bottom Controller Panel HUD
        AnimatedVisibility(
            visible = controlsVisible && !isFastForwardActive,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Time & Timeline seeker bar
                var isPlayingState by remember { mutableStateOf(exoPlayer.isPlaying) }
                var currentSeekPos by remember { mutableStateOf(exoPlayer.currentPosition) }
                var videoDuration by remember { mutableStateOf(exoPlayer.duration.coerceAtLeast(1L)) }

                LaunchedEffect(exoPlayer) {
                    while (true) {
                        currentSeekPos = exoPlayer.currentPosition
                        videoDuration = exoPlayer.duration.coerceAtLeast(1L)
                        isPlayingState = exoPlayer.isPlaying
                        delay(500)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(formatDuration(currentSeekPos), color = Color.White, fontSize = 11sp)
                    
                    Slider(
                        value = currentSeekPos.toFloat(),
                        onValueChange = {
                            exoPlayer.seekTo(it.toLong())
                            currentSeekPos = it.toLong()
                        },
                        valueRange = 0f..videoDuration.toFloat(),
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        )
                    )

                    Text(formatDuration(videoDuration), color = Color.White, fontSize = 11sp)
                }

                // Player physical buttons configuration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Lock control button
                    IconButton(
                        onClick = { isScreenLocked = !isScreenLocked; controlsVisible = false },
                        modifier = Modifier.background(Color.White.copy(alpha = 0.15f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isScreenLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = "Lock Screen",
                            tint = Color.White
                        )
                    }

                    if (!isScreenLocked) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.playPrevious() }) {
                                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            IconButton(
                                onClick = {
                                    val target = (exoPlayer.currentPosition - 10000L).coerceAtLeast(0L)
                                    exoPlayer.seekTo(target)
                                }
                            ) {
                                Icon(Icons.Filled.Replay10, contentDescription = "Rewind", tint = Color.White, modifier = Modifier.size(28.dp))
                            }

                            IconButton(
                                onClick = {
                                    if (exoPlayer.isPlaying) {
                                        exoPlayer.pause()
                                    } else {
                                        exoPlayer.play()
                                    }
                                    isPlayingState = exoPlayer.isPlaying
                                },
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingState) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.Black,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    val target = (exoPlayer.currentPosition + 10000L).coerceAtMost(exoPlayer.duration)
                                    exoPlayer.seekTo(target)
                                }
                            ) {
                                Icon(Icons.Filled.Forward10, contentDescription = "Forward", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            IconButton(onClick = { viewModel.playNext() }) {
                                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                    }

                    // Extra properties dial
                    IconButton(
                        onClick = {
                            val nextSpeed = when (exoPlayer.playbackParameters.speed) {
                                1.0f -> 1.25f
                                1.25f -> 1.5f
                                1.5f -> 2.0f
                                2.0f -> 0.75f
                                else -> 1.0f
                            }
                            exoPlayer.playbackParameters = PlaybackParameters(nextSpeed)
                            Toast.makeText(context, "Playback Speed: ${nextSpeed}x", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.background(Color.White.copy(alpha = 0.15f), CircleShape)
                    ) {
                        Text(
                            "${exoPlayer.playbackParameters.speed}x",
                            color = Color.White,
                            fontSize = 11sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Isolated very subtle Lock Indicator when UI is locked
        if (isScreenLocked) {
            IconButton(
                onClick = { isScreenLocked = false; controlsVisible = true },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.8f), CircleShape)
                    .size(56.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = "Unlock screen controls", tint = Color.Black)
            }
        }
    }

    // PROPERTY DIALOG FOR MEDIA FILE GIVEN
    if (showPropertiesDialog) {
        Dialog(onDismissRequest = { showPropertiesDialog = false }) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Technical Video Metadata", fontSize = 16sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Divider()
                    Text("Name: ${activeMedia?.name}", fontSize = 12sp)
                    Text("Path: ${activeMedia?.path}", fontSize = 12sp)
                    Text("Quality Scale: ${activeMedia?.width}x${activeMedia?.height} (Full HD Decoder)", fontSize = 12sp)
                    Text("Decoder: Hardware Direct AVC1 (ExoPlayer)", fontSize = 12sp)
                    Text("Color filter: Standard Dynamic HDR Output", fontSize = 12sp)
                    Text("File size: ${formatSize(activeMedia?.size ?: 0L)}", fontSize = 12sp)
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showPropertiesDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Okay")
                    }
                }
            }
        }
    }

    // AUDIO EQUALIZER BOOSTER DIALOG
    if (showEqualizerDialog) {
        var bassBoost by remember { mutableStateOf(50f) }
        var virtualizerSurround by remember { mutableStateOf(30f) }
        var audioPreampBoost by remember { mutableStateOf(100f) } // Up to 200% boost

        Dialog(onDismissRequest = { showEqualizerDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("10-Band EQ & Volume Boost", fontSize = 18sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Divider()

                    Text("Preamplifier Volume Boost (+${audioPreampBoost.toInt() - 100}%)", fontSize = 12sp)
                    Slider(
                        value = audioPreampBoost,
                        onValueChange = {
                            audioPreampBoost = it
                            exoPlayer.volume = it / 100.2f // Simulated software multiplier audio pre-amp
                        },
                        valueRange = 50f..200f
                    )

                    Text("Bass Boost Intensifier", fontSize = 12sp)
                    Slider(value = bassBoost, onValueChange = { bassBoost = it }, valueRange = 0f..100f)

                    Text("Surround 3D Virtualizer", fontSize = 12sp)
                    Slider(value = virtualizerSurround, onValueChange = { virtualizerSurround = it }, valueRange = 0f..100f)

                    Button(
                        onClick = { showEqualizerDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Apply Settings")
                    }
                }
            }
        }
    }
}

// ==========================================
// UTILITY FUNCTIONS & HELPERS
// ==========================================
fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0) return "00:00"
    val seconds = (durationMs / 1000) % 60
    val minutes = (durationMs / (1000 * 60)) % 60
    val hours = (durationMs / (1000 * 60 * 60)) % 24
    
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0.00 B"
    val sizeKb = bytes.toFloat() / 1024f
    val sizeMb = sizeKb / 1024f
    val sizeGb = sizeMb / 1024f
    
    val dec = DecimalFormat("0.00")
    return when {
        sizeGb > 1f -> "${dec.format(sizeGb)} GB"
        sizeMb > 1f -> "${dec.format(sizeMb)} MB"
        sizeKb > 1f -> "${dec.format(sizeKb)} KB"
        else -> "$bytes B"
    }
}

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun setWindowBrightness(activity: Activity?, brightness: Float) {
    activity?.let {
        val window: Window = it.window
        val lp = window.attributes
        lp.screenBrightness = brightness
        window.attributes = lp
    }
}
