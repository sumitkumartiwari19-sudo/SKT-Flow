package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.example.SktFlowApplication
import com.example.data.local.PreferencesManager
import com.example.ui.components.MiniPlayer
import com.example.ui.components.GlassmorphicBottomBar
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.data.model.Song
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SoftCoolGrey
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

enum class ScreenTab {
    Home, Search, Library, More
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val app = context.applicationContext as SktFlowApplication
            val pref = app.preferencesManager
            
            val appThemeSetting by pref.getPreference(PreferencesManager.APP_THEME_KEY, "Follow System").collectAsState(initial = "Follow System")
            val pureBlackSetting by pref.getPreference(PreferencesManager.PURE_BLACK_KEY, false).collectAsState(initial = false)
            val navBarStyleSetting by pref.getPreference(PreferencesManager.NAVBAR_STYLE_KEY, "Pill").collectAsState(initial = "Pill")
            val slimNavbarSetting by pref.getPreference(PreferencesManager.SLIM_NAVBAR_KEY, false).collectAsState(initial = false)
            val navBarCornerRadiusSetting by pref.getPreference(PreferencesManager.NAVBAR_CORNER_RADIUS_KEY, 16f).collectAsState(initial = 16f)
            
            val systemInDark = isSystemInDarkTheme()
            val isDarkTheme = when (appThemeSetting) {
                "Light" -> false
                "Dark" -> true
                else -> systemInDark
            }
            
            MyApplicationTheme(
                darkTheme = isDarkTheme,
                pureBlack = pureBlackSetting
            ) {
                val musicViewModel: MusicViewModel = viewModel()
                val playerViewModel: PlayerViewModel = viewModel()
                val authViewModel: com.example.ui.viewmodel.AuthViewModel = viewModel()
                
                val currentUser by authViewModel.currentUser.collectAsState()
                val currentSong by playerViewModel.currentSong.collectAsState()

                var currentTab by remember { mutableStateOf(ScreenTab.Home) }
                val playerExpandFraction = remember { Animatable(0f) }
                var activeSettingsScreen by remember { mutableStateOf<com.example.ui.screens.settings.SettingsScreenType?>(null) }
                var activeCategoryDetail by remember { mutableStateOf<Pair<String, String>?>(null) }
                var activePlaylistDetail by remember { mutableStateOf<ActivePlaylistDetailState?>(null) }

                // In-App Update Checker background check on startup
                var pendingUpdateInfo by remember { mutableStateOf<com.example.data.update.AppUpdateInfo?>(null) }
                val updateCheckerRepo = remember { com.example.data.update.UpdateCheckerRepository() }

                LaunchedEffect(Unit) {
                    val result = updateCheckerRepo.checkForUpdates()
                    if (result is com.example.data.update.UpdateCheckResult.UpdateAvailable) {
                        pendingUpdateInfo = result.updateInfo
                    }
                }

                // Show Update Dialog when an update is available
                pendingUpdateInfo?.let { updateInfo ->
                    com.example.ui.components.UpdateAvailableDialog(
                        updateInfo = updateInfo,
                        onDismiss = { pendingUpdateInfo = null }
                    )
                }

                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val coroutineScope = rememberCoroutineScope()
                var showUserInfoDialog by remember { mutableStateOf(false) }

                // Enable BackHandler when PlaylistDetail, CategoryDetail, Settings, Now Playing screen is visible, drawer is open, or current tab is not Home
                val isBackHandlerEnabled = activePlaylistDetail != null || activeCategoryDetail != null || activeSettingsScreen != null || playerExpandFraction.value > 0f || drawerState.isOpen || currentTab != ScreenTab.Home

                BackHandler(enabled = isBackHandlerEnabled) {
                    if (activePlaylistDetail != null) {
                        activePlaylistDetail = null
                    } else if (activeCategoryDetail != null) {
                        activeCategoryDetail = null
                    } else if (activeSettingsScreen != null) {
                        activeSettingsScreen = null
                    } else if (playerExpandFraction.value > 0f) {
                        coroutineScope.launch {
                            playerExpandFraction.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                        }
                    } else if (drawerState.isOpen) {
                        coroutineScope.launch { drawerState.close() }
                    } else if (currentTab != ScreenTab.Home) {
                        currentTab = ScreenTab.Home
                    }
                }

                // Request Notification Permission on Android 13+ to show media controls
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { _ -> }
                    LaunchedEffect(Unit) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                // Track deep link for passwordless email link sign-in
                LaunchedEffect(Unit) {
                    val intent = intent
                    val helper = com.example.data.auth.EmailLinkAuthHelper()
                    if (helper.isSignInWithEmailLink(intent)) {
                        val email = helper.extractEmailFromLink(intent)
                        val link = intent?.data?.toString()
                        if (email != null && link != null) {
                            authViewModel.signInWithEmailLink(email, link)
                        }
                    }
                }

                // Dialog for showing detailed user information when tapped in navigation drawer
                if (showUserInfoDialog) {
                    AlertDialog(
                        onDismissRequest = { showUserInfoDialog = false },
                        title = {
                            Text(
                                text = "Account Profile",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        text = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .align(Alignment.CenterHorizontally)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val photoUrl = currentUser?.photoUrl?.toString()
                                    if (!photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = photoUrl,
                                            contentDescription = "User Photo",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(
                                            text = getInitials(currentUser?.displayName ?: "SKT Listener"),
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = "Name",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftCoolGrey
                                )
                                Text(
                                    text = currentUser?.displayName ?: "SKT Listener",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "Email",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftCoolGrey
                                )
                                Text(
                                    text = currentUser?.email ?: "No email",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "Account Type",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftCoolGrey
                                )
                                Text(
                                    text = "Google Account (Verified)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showUserInfoDialog = false }) {
                                Text("Dismiss", color = MaterialTheme.colorScheme.primary)
                            }
                        },
                        containerColor = SlateSurface,
                        shape = RoundedCornerShape(24.dp)
                    )
                }

                // Root Box containing the stunning immersive ambient radial gradient background
                val backgroundColor = MaterialTheme.colorScheme.background
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            // Draw dynamic background
                            drawRect(backgroundColor)
                            
                            if (isDarkTheme) {
                                // Top-left soft ElectricCyan glow
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x1800E5FF), Color.Transparent),
                                        center = androidx.compose.ui.geometry.Offset(0f, 0f),
                                        radius = size.width * 1.3f
                                    ),
                                    radius = size.width * 1.3f,
                                    center = androidx.compose.ui.geometry.Offset(0f, 0f)
                                )
                                
                                // Bottom-right soft BrightMagenta glow
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x14FF007F), Color.Transparent),
                                        center = androidx.compose.ui.geometry.Offset(size.width, size.height),
                                        radius = size.width * 1.3f
                                    ),
                                    radius = size.width * 1.3f,
                                    center = androidx.compose.ui.geometry.Offset(size.width, size.height)
                                )
                            } else {
                                // Light mode subtle glows
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x0E00B0FF), Color.Transparent),
                                        center = androidx.compose.ui.geometry.Offset(0f, 0f),
                                        radius = size.width * 1.3f
                                    ),
                                    radius = size.width * 1.3f,
                                    center = androidx.compose.ui.geometry.Offset(0f, 0f)
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x0AE040FB), Color.Transparent),
                                        center = androidx.compose.ui.geometry.Offset(size.width, size.height),
                                        radius = size.width * 1.3f
                                    ),
                                    radius = size.width * 1.3f,
                                    center = androidx.compose.ui.geometry.Offset(size.width, size.height)
                                )
                            }
                        }
                ) {
                    if (currentUser == null) {
                        val activityContext = LocalContext.current
                        androidx.activity.compose.BackHandler {
                            (activityContext as? android.app.Activity)?.finish()
                        }
                        com.example.ui.screens.auth.AuthFlowContainer(
                            authViewModel = authViewModel,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            gesturesEnabled = playerExpandFraction.value == 0f,
                            drawerContent = {
                                val uriHandler = LocalUriHandler.current
                                val nameText = currentUser?.displayName ?: "SKT Listener"
                                val emailText = currentUser?.email ?: "No email"
                                val initials = getInitials(nameText)
                                    
                                    ModalDrawerSheet(
                                        drawerContainerColor = if (isDarkTheme) Color(0xFF0E131F) else MaterialTheme.colorScheme.surface,
                                        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                                        modifier = Modifier
                                            .width(310.dp)
                                            .fillMaxHeight()
                                            .border(
                                                width = 1.dp,
                                                brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)),
                                                shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
                                            )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(20.dp)
                                        ) {
                                            Spacer(modifier = Modifier.height(24.dp))
                                            
                                            // User Section
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { showUserInfoDialog = true }
                                                    .testTag("drawer_user_card"),
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(containerColor = Color(0x11FFFFFF)),
                                                border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0x14FFFFFF))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(52.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                                            .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        val photoUrl = currentUser?.photoUrl?.toString()
                                                        if (!photoUrl.isNullOrBlank()) {
                                                            AsyncImage(
                                                                model = photoUrl,
                                                                contentDescription = "User Avatar",
                                                                modifier = Modifier.fillMaxSize(),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        } else {
                                                            Text(
                                                                text = initials,
                                                                style = MaterialTheme.typography.titleMedium.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            )
                                                        }
                                                    }
                                                    
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = nameText,
                                                            color = Color.White,
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = emailText,
                                                            color = Color.White.copy(alpha = 0.5f),
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            
                                            Spacer(modifier = Modifier.height(24.dp))
                                            
                                            // Section Header
                                            Text(
                                                text = "DEVELOPER INFO",
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 1.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            )
                                            
                                            Spacer(modifier = Modifier.height(10.dp))
                                            
                                            // Developer Card
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { uriHandler.openUri("https://sumitkumartiwari.netlify.app/") }
                                                    .testTag("drawer_dev_card"),
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(containerColor = Color(0x0AFFFFFF)),
                                                border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0x10FFFFFF))
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(16.dp)
                                                ) {
                                                    Text(
                                                        text = "Sumit Kumar Tiwari",
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = Color.White
                                                        )
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Lead Android Architect",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            color = SoftCoolGrey
                                                        )
                                                    )
                                                    
                                                    Spacer(modifier = Modifier.height(12.dp))
                                                    
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(Color(0x10FFFFFF), RoundedCornerShape(8.dp))
                                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Public,
                                                            contentDescription = "Website",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = "sumitkumartiwari.netlify.app",
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                            }
                                            
                                            Spacer(modifier = Modifier.weight(1f))
                                            
                                            // Logout Option
                                            Button(
                                                onClick = {
                                                    coroutineScope.launch { drawerState.close() }
                                                    authViewModel.logout()
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("drawer_logout_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFFEF4444).copy(alpha = 0.15f),
                                                    contentColor = Color(0xFFEF4444)
                                                ),
                                                border = androidx.compose.foundation.BorderStroke(
                                                    width = 1.dp,
                                                    color = Color(0xFFEF4444).copy(alpha = 0.3f)
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Logout,
                                                    contentDescription = "Log Out",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Log Out",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                            
                                            Spacer(modifier = Modifier.height(16.dp))
                                            
                                            // Custom required footer text: "made with ❤️ with Sumit Kumar Tiwari"
                                            Text(
                                                text = "made with ❤️ with Sumit Kumar Tiwari",
                                                color = SoftCoolGrey.copy(alpha = 0.7f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.align(Alignment.CenterHorizontally)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                            }
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val screenHeight = maxHeight
                                val screenWidth = maxWidth
                                val density = LocalDensity.current
                                val navBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                val bottomBarHeight = 58.dp + navBarsPadding
                                val bottomBarHeightPx = with(density) { bottomBarHeight.toPx() }
                                val fraction = playerExpandFraction.value

                                // 1. Main Full-Screen Scrolling Content Layer
                                Box(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    // Resolve photo URL correctly (with Google provider fallback)
                                    val photoUrl = remember(currentUser) {
                                        val user = currentUser
                                        var url = user?.photoUrl?.toString()
                                        if (url == null && user != null) {
                                            for (profile in user.providerData) {
                                                val provUrl = profile.photoUrl?.toString()
                                                if (provUrl != null) {
                                                    url = provUrl
                                                    break
                                                }
                                            }
                                        }
                                        url
                                    }
                                    val onOpenDrawerAction: () -> Unit = { coroutineScope.launch { drawerState.open() } }

                                    when (currentTab) {
                                        ScreenTab.Home -> HomeScreen(
                                            onOpenSettings = { activeSettingsScreen = com.example.ui.screens.settings.SettingsScreenType.Main },
                                            onSignOut = { authViewModel.logout() },
                                            musicViewModel = musicViewModel,
                                            playerViewModel = playerViewModel,
                                            photoUrl = photoUrl,
                                            onOpenDrawer = onOpenDrawerAction,
                                            onOpenCategoryDetail = { title, query -> activeCategoryDetail = title to query },
                                            onOpenPlaylistDetail = { title, artist, thumb, desc, songs, query ->
                                                activePlaylistDetail = ActivePlaylistDetailState(title, artist, thumb, desc, songs, query)
                                            },
                                            onQuickSearchClick = { currentTab = ScreenTab.Search }
                                        )
                                        ScreenTab.Search -> SearchScreen(
                                            onOpenSettings = { activeSettingsScreen = com.example.ui.screens.settings.SettingsScreenType.Main },
                                            musicViewModel = musicViewModel,
                                            playerViewModel = playerViewModel,
                                            photoUrl = photoUrl,
                                            onOpenDrawer = onOpenDrawerAction
                                        )
                                        ScreenTab.Library -> LibraryScreen(
                                            onOpenSettings = { activeSettingsScreen = com.example.ui.screens.settings.SettingsScreenType.Main },
                                            musicViewModel = musicViewModel,
                                            playerViewModel = playerViewModel,
                                            photoUrl = photoUrl,
                                            onOpenDrawer = onOpenDrawerAction
                                        )
                                        ScreenTab.More -> MoreScreen(
                                            onNavigateToSettings = { screenType ->
                                                activeSettingsScreen = screenType
                                            },
                                            authViewModel = authViewModel,
                                            photoUrl = photoUrl,
                                            onOpenDrawer = onOpenDrawerAction
                                        )
                                    }

                                    if (activeSettingsScreen != null) {
                                        com.example.ui.screens.settings.SettingsContainerScreen(
                                            initialScreen = activeSettingsScreen!!,
                                            musicViewModel = musicViewModel,
                                            onBack = { activeSettingsScreen = null }
                                        )
                                    }

                                    if (activeCategoryDetail != null) {
                                        CategoryDetailScreen(
                                            title = activeCategoryDetail!!.first,
                                            query = activeCategoryDetail!!.second,
                                            musicViewModel = musicViewModel,
                                            playerViewModel = playerViewModel,
                                            onBack = { activeCategoryDetail = null }
                                        )
                                    }

                                    val currentPlaylistDetail = activePlaylistDetail
                                    if (currentPlaylistDetail != null) {
                                        PlaylistDetailScreen(
                                            playlistTitle = currentPlaylistDetail.title,
                                            playlistArtist = currentPlaylistDetail.artist,
                                            playlistThumbnail = currentPlaylistDetail.thumbnailUrl,
                                            playlistDescription = currentPlaylistDetail.description,
                                            preloadedSongs = currentPlaylistDetail.songs,
                                            searchQuery = currentPlaylistDetail.searchQuery,
                                            musicViewModel = musicViewModel,
                                            playerViewModel = playerViewModel,
                                            onBack = { activePlaylistDetail = null }
                                        )
                                    }
                                }

                                // 2. Persistent Bottom Container (holding Mini Player & Bottom Navigation)
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            alpha = (1f - fraction * 2.5f).coerceIn(0f, 1f)
                                            translationY = fraction * (bottomBarHeightPx + with(density) { 72.dp.toPx() })
                                        }
                                ) {
                                    // 1. Docked Mini Player
                                    AnimatedVisibility(
                                        visible = currentSong != null,
                                        enter = slideInVertically(
                                            initialOffsetY = { it },
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        ) + fadeIn(),
                                        exit = slideOutVertically(
                                            targetOffsetY = { it },
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        ) + fadeOut()
                                    ) {
                                        val screenHeightPx = with(density) { screenHeight.toPx() }
                                        val miniDraggableState = rememberDraggableState { deltaPx ->
                                            if (screenHeightPx > 0f) {
                                                val delta = -deltaPx / screenHeightPx
                                                coroutineScope.launch {
                                                    playerExpandFraction.snapTo((playerExpandFraction.value + delta).coerceIn(0f, 1f))
                                                }
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .draggable(
                                                    state = miniDraggableState,
                                                    orientation = Orientation.Vertical,
                                                    onDragStopped = { velocity ->
                                                        val target = if (velocity < -500f || playerExpandFraction.value > 0.3f) 1f else 0f
                                                        coroutineScope.launch {
                                                            playerExpandFraction.animateTo(
                                                                targetValue = target,
                                                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                                            )
                                                        }
                                                    }
                                                )
                                        ) {
                                            MiniPlayer(
                                                playerViewModel = playerViewModel,
                                                onClick = {
                                                    coroutineScope.launch {
                                                        playerExpandFraction.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
                                                    }
                                                },
                                                useCardStyle = true,
                                                expandFraction = fraction
                                            )
                                        }
                                    }

                                    // 2. Bottom Navigation Bar
                                    GlassmorphicBottomBar(
                                        currentTab = currentTab,
                                        onTabSelected = { currentTab = it }
                                    )
                                }

                                // 3. Expanded Player Overlay
                                if (fraction > 0.001f) {
                                    val screenHeightPx = with(density) { screenHeight.toPx() }
                                    val expandedDraggableState = rememberDraggableState { deltaPx ->
                                        if (deltaPx > 0 || playerExpandFraction.value < 1f) {
                                            if (screenHeightPx > 0f) {
                                                val delta = -deltaPx / screenHeightPx
                                                coroutineScope.launch {
                                                    playerExpandFraction.snapTo((playerExpandFraction.value + delta).coerceIn(0f, 1f))
                                                }
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .offset {
                                                IntOffset(0, ((1f - fraction) * screenHeightPx).toInt().coerceAtLeast(0))
                                            }
                                            .graphicsLayer {
                                                alpha = fraction.coerceIn(0f, 1f)
                                            }
                                            .draggable(
                                                state = expandedDraggableState,
                                                orientation = Orientation.Vertical,
                                                onDragStopped = { velocity ->
                                                    val target = if (velocity > 500f || playerExpandFraction.value < 0.7f) 0f else 1f
                                                    coroutineScope.launch {
                                                        playerExpandFraction.animateTo(
                                                            targetValue = target,
                                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                                        )
                                                    }
                                                }
                                            )
                                    ) {
                                        NowPlayingScreen(
                                            playerViewModel = playerViewModel,
                                            musicViewModel = musicViewModel,
                                            onBack = {
                                                coroutineScope.launch {
                                                    playerExpandFraction.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                }
                                            },
                                            expandFraction = fraction
                                        )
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

private fun getInitials(name: String?): String {
    if (name.isNullOrBlank()) return "U"
    val parts = name.trim().split("\\s+".toRegex())
    val initials = parts.map { it.take(1).uppercase() }
    return initials.joinToString("")
}

data class ActivePlaylistDetailState(
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val description: String,
    val songs: List<Song>?,
    val searchQuery: String?
)
