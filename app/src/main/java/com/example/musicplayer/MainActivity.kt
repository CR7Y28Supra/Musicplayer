package com.example.musicplayer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.musicplayer.ui.library.LibraryScreen
import com.example.musicplayer.ui.playlists.PlaylistsScreen
import com.example.musicplayer.ui.player.PlayerScreen
import com.example.musicplayer.ui.settings.SettingsScreen
import com.example.musicplayer.ui.theme.Theme
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.rememberPermissionsRequired
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import com.example.musicplayer.domain.model.Track

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Theme {
                val context = LocalContext.current
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavHost()
                }
            }
        }
    }
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController, startDestination = "library") {
        composable("library") {
            LibraryScreen(
                onNavigateToPlaylists = { navController.navigate("playlists") },
                onPlayTrack = { track, allTracks, index ->
                    // Navigate to player with track data
                    navController.navigate("player")
                }
            )
        }
        composable("playlists") {
            PlaylistsScreen(onNavigateToLibrary = { navController.navigate("library") })
        }
        composable("player") {
            PlayerScreen()
        }
        composable("settings") {
            SettingsScreen()
        }
    }
}

@Composable
fun PermissionGate(content: @Composable () -> Unit) {
    val storagePermission = rememberPermissionState(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            Manifest.permission.READ_MEDIA_AUDIO
        else
            Manifest.permission.READ_EXTERNAL_STORAGE
    )
    val notificationPermission = rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    val permissionsRequired = rememberPermissionsRequired()

    val allGranted = storagePermission.status.isGranted &&
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || notificationPermission.status.isGranted)

    if (allGranted) {
        content()
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            androidx.compose.material3.Text("Permissions required")
            androidx.compose.material3.Button(
                onClick = {
                    val missing = mutableListOf<String>()
                    if (!storagePermission.status.isGranted) missing.add(storagePermission.permission)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPermission.status.isGranted) {
                        missing.add(notificationPermission.permission)
                    }
                    permissionsRequired.launch(missing.toTypedArray())
                }
            ) {
                androidx.compose.material3.Text("Grant Permissions")
            }
        }
    }
}
