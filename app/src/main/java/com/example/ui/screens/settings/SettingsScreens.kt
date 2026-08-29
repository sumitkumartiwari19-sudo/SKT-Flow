@file:OptIn(ExperimentalMaterial3Api::class)
package com.example.ui.screens.settings

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SoftCoolGrey

enum class SettingsScreenType {
    Main,
    Account,
    LibraryContent,
    LocalMedia,
    Appearance,
    Interface,
    PlayerAudio,
    Equalizer,
    BackupRestore,
    Storage,
    Experimental,
    About
}

@Composable
fun SettingsContainerScreen(
    onBack: () -> Unit,
    initialScreen: SettingsScreenType = SettingsScreenType.Main,
    musicViewModel: com.example.ui.viewmodel.MusicViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    var currentScreenType by remember { mutableStateOf(initialScreen) }
    val screenStack = remember { mutableStateListOf(initialScreen) }

    fun navigateTo(type: SettingsScreenType) {
        screenStack.add(type)
        currentScreenType = type
    }

    fun navigateBack() {
        if (screenStack.size > 1) {
            screenStack.removeAt(screenStack.lastIndex)
            currentScreenType = screenStack.last()
        } else {
            onBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = currentScreenType,
            transitionSpec = {
                if (screenStack.size > 1) {
                    (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                        slideOutHorizontally { width -> -width } + fadeOut())
                } else {
                    (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                        slideOutHorizontally { width -> width } + fadeOut())
                }
            },
            label = "SettingsScreenTransition"
        ) { screen ->
            when (screen) {
                SettingsScreenType.Main -> SettingsMainScreen(
                    onBack = { onBack() },
                    onNavigateToSubscreen = { navigateTo(it) }
                )
                SettingsScreenType.Appearance -> {
                    val vm: AppearanceViewModel = viewModel()
                    AppearanceScreen(viewModel = vm, onBack = { navigateBack() })
                }
                SettingsScreenType.Interface -> {
                    val vm: InterfaceViewModel = viewModel()
                    InterfaceScreen(viewModel = vm, onBack = { navigateBack() })
                }
                SettingsScreenType.PlayerAudio -> {
                    val vm: PlayerAudioViewModel = viewModel()
                    PlayerAudioScreen(viewModel = vm, onBack = { navigateBack() })
                }
                SettingsScreenType.Equalizer -> {
                    val vm: EqualizerViewModel = viewModel()
                    EqualizerScreen(viewModel = vm, onBack = { navigateBack() })
                }
                SettingsScreenType.LibraryContent, SettingsScreenType.LocalMedia -> {
                    val vm: MusicManagementViewModel = viewModel()
                    MusicManagementScreen(viewModel = vm, onBack = { navigateBack() })
                }
                SettingsScreenType.Experimental -> {
                    val vm: ExperimentalViewModel = viewModel()
                    ExperimentalScreen(viewModel = vm, onBack = { navigateBack() })
                }
                SettingsScreenType.Account -> AccountAndSyncScreen(musicViewModel = musicViewModel, onBack = { navigateBack() })
                SettingsScreenType.BackupRestore -> BackupRestoreScreen(viewModel = musicViewModel, onBack = { navigateBack() })
                SettingsScreenType.Storage -> StorageScreen(onBack = { navigateBack() })
                SettingsScreenType.About -> AboutScreen(onBack = { navigateBack() })
            }
        }
    }
}

@Composable
fun SettingsMainScreen(
    onBack: () -> Unit,
    onNavigateToSubscreen: (SettingsScreenType) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryHeader("General Settings")
            SettingsCategoryItem(
                title = "Account and Sync",
                description = "Google Account, cloud sync, backup preferences",
                icon = Icons.Default.AccountCircle,
                onClick = { onNavigateToSubscreen(SettingsScreenType.Account) }
            )

            CategoryHeader("Visual & Interaction")
            SettingsCategoryItem(
                title = "Appearance",
                description = "App themes, layout modes, player styling",
                icon = Icons.Default.Palette,
                onClick = { onNavigateToSubscreen(SettingsScreenType.Appearance) }
            )
            SettingsCategoryItem(
                title = "Interface",
                description = "Configure tabs, horizontal swiping gestures, and open behaviors",
                icon = Icons.Default.Smartphone,
                onClick = { onNavigateToSubscreen(SettingsScreenType.Interface) }
            )

            CategoryHeader("Audio Engine")
            SettingsCategoryItem(
                title = "Player and Audio",
                description = "Stream quality, codecs, volume leveling, crossfade",
                icon = Icons.Default.MusicNote,
                onClick = { onNavigateToSubscreen(SettingsScreenType.PlayerAudio) }
            )
            SettingsCategoryItem(
                title = "Equalizer",
                description = "Preset equalizer, frequency adjustments, bass boost, virtualizer",
                icon = Icons.Default.Tune,
                onClick = { onNavigateToSubscreen(SettingsScreenType.Equalizer) }
            )

            CategoryHeader("Data & System")
            SettingsCategoryItem(
                title = "Backup and Restore",
                description = "Import or export local application backup configurations",
                icon = Icons.Default.Backup,
                onClick = { onNavigateToSubscreen(SettingsScreenType.BackupRestore) }
            )
            SettingsCategoryItem(
                title = "Storage",
                description = "Manage local files cache, directories, offline sizes",
                icon = Icons.Default.Storage,
                onClick = { onNavigateToSubscreen(SettingsScreenType.Storage) }
            )
            SettingsCategoryItem(
                title = "Experimental",
                description = "Experimental features, daily mix re-gen, maintenance tools",
                icon = Icons.Default.Science,
                onClick = { onNavigateToSubscreen(SettingsScreenType.Experimental) }
            )
            SettingsCategoryItem(
                title = "Check for Updates",
                description = "Check GitHub releases for app updates (v${com.example.BuildConfig.VERSION_NAME})",
                icon = Icons.Default.SystemUpdate,
                onClick = { onNavigateToSubscreen(SettingsScreenType.About) }
            )
            SettingsCategoryItem(
                title = "About",
                description = "App version, licenses, and architecture credits",
                icon = Icons.Default.Info,
                onClick = { onNavigateToSubscreen(SettingsScreenType.About) }
            )
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
    viewModel: AppearanceViewModel,
    onBack: () -> Unit
) {
    val appTheme by viewModel.appTheme.collectAsState()
    val useSmoothCorners by viewModel.useSmoothCorners.collectAsState()
    val playerTheme by viewModel.playerTheme.collectAsState()
    val showPlayerFileInfo by viewModel.showPlayerFileInfo.collectAsState()
    val albumArtPaletteStyle by viewModel.albumArtPaletteStyle.collectAsState()
    val carouselStyle by viewModel.carouselStyle.collectAsState()
    val homeCollagePattern by viewModel.homeCollagePattern.collectAsState()
    val autoRotatePatterns by viewModel.autoRotatePatterns.collectAsState()
    val navBarStyle by viewModel.navBarStyle.collectAsState()
    val navBarCornerRadius by viewModel.navBarCornerRadius.collectAsState()
    val immersiveLyrics by viewModel.immersiveLyrics.collectAsState()
    val lyricsAutoHideDelay by viewModel.lyricsAutoHideDelay.collectAsState()
    val defaultTab by viewModel.defaultTab.collectAsState()
    val libraryNavStyle by viewModel.libraryNavStyle.collectAsState()
    val enableDynamicTheme by viewModel.enableDynamicTheme.collectAsState()
    val highContrastMode by viewModel.highContrastMode.collectAsState()
    val pureBlack by viewModel.pureBlack.collectAsState()
    val playerBackgroundStyle by viewModel.playerBackgroundStyle.collectAsState()
    val slimNavbar by viewModel.slimNavbar.collectAsState()

    var showThemeMenu by remember { mutableStateOf(false) }
    var showPlayerThemeMenu by remember { mutableStateOf(false) }
    var showPaletteStyleMenu by remember { mutableStateOf(false) }
    var showCarouselStyleMenu by remember { mutableStateOf(false) }
    var showCollageMenu by remember { mutableStateOf(false) }
    var showNavbarStyleMenu by remember { mutableStateOf(false) }
    var showDefaultTabMenu by remember { mutableStateOf(false) }
    var showLibNavStyleMenu by remember { mutableStateOf(false) }
    var showPlayerBgStyleMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Appearance Settings", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryHeader("Theme & Aesthetics")
            
            // App Theme Selector
            ExposedSelectorItem(
                title = "App Theme",
                subtitle = "Current: $appTheme",
                icon = Icons.Default.Palette,
                expanded = showThemeMenu,
                onExpandedChange = { showThemeMenu = it },
                options = listOf("Light", "Dark", "Follow System"),
                selectedOption = appTheme,
                onOptionSelect = { viewModel.setAppTheme(it) }
            )

            // Smooth Corners Toggle
            ToggleItem(
                title = "Use Smooth Corners",
                description = "Enable rich squircle corner shapes for album visuals",
                icon = Icons.Default.RoundedCorner,
                checked = useSmoothCorners,
                onCheckedChange = { viewModel.setUseSmoothCorners(it) }
            )

            // Dynamic Theme Toggle
            ToggleItem(
                title = "Enable Dynamic Theme",
                description = "Extract core accents from active album art",
                icon = Icons.Default.Brush,
                checked = enableDynamicTheme,
                onCheckedChange = { viewModel.setEnableDynamicTheme(it) }
            )

            // Pure Black Toggle
            ToggleItem(
                title = "Pure Black (AMOLED Dark)",
                description = "Enable solid high-contrast black on OLED displays",
                icon = Icons.Default.Brightness1,
                checked = pureBlack,
                onCheckedChange = { viewModel.setPureBlack(it) }
            )

            // High Contrast Compatibility
            ToggleItem(
                title = "High Contrast Mode",
                description = "Optimize display levels for readability accessibility",
                icon = Icons.Default.Contrast,
                checked = highContrastMode,
                onCheckedChange = { viewModel.setHighContrastMode(it) }
            )

            CategoryHeader("Player Styling")

            // Player Theme selector
            ExposedSelectorItem(
                title = "Player Theme Style",
                subtitle = "Floating player art: $playerTheme",
                icon = Icons.Default.LibraryMusic,
                expanded = showPlayerThemeMenu,
                onExpandedChange = { showPlayerThemeMenu = it },
                options = listOf("Default", "Album Art style", "Minimal Mini", "Compact Card"),
                selectedOption = playerTheme,
                onOptionSelect = { viewModel.setPlayerTheme(it) }
            )

            // Player Background Style selector
            ExposedSelectorItem(
                title = "Player Background Style",
                subtitle = "Style: $playerBackgroundStyle",
                icon = Icons.Default.Wallpaper,
                expanded = showPlayerBgStyleMenu,
                onExpandedChange = { showPlayerBgStyleMenu = it },
                options = listOf("Blur", "Gradient", "Solid Theme", "Matte Gray"),
                selectedOption = playerBackgroundStyle,
                onOptionSelect = { viewModel.setPlayerBackgroundStyle(it) }
            )

            // Show player file info toggle
            ToggleItem(
                title = "Show Player File Info",
                description = "Display media details (codec, bitrates, sample rate)",
                icon = Icons.Default.SettingsApplications,
                checked = showPlayerFileInfo,
                onCheckedChange = { viewModel.setShowPlayerFileInfo(it) }
            )

            // Album Art Palette Style selector with live preview simulation
            ExposedSelectorItem(
                title = "Album Art Palette Style",
                subtitle = "Extract style: $albumArtPaletteStyle",
                icon = Icons.Default.ColorLens,
                expanded = showPaletteStyleMenu,
                onExpandedChange = { showPaletteStyleMenu = it },
                options = listOf("Vibrant", "Muted", "Dominant", "Pastel Accent", "Monochrome"),
                selectedOption = albumArtPaletteStyle,
                onOptionSelect = { viewModel.setAlbumArtPaletteStyle(it) }
            )

            // Palette preview strip (dynamic visual cue)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0x11FFFFFF))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Palette Live Preview ($albumArtPaletteStyle)", color = SoftCoolGrey, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val extracted = com.example.util.PaletteExtractor.getColorsForStyle(albumArtPaletteStyle)
                        val colors = listOf(extracted.first, extracted.second, extracted.third)
                        colors.forEach { previewColor ->
                            Box(modifier = Modifier.size(height = 24.dp, width = 64.dp).clip(RoundedCornerShape(6.dp)).background(previewColor))
                        }
                    }
                }
            }

            // Carousel Style selector
            ExposedSelectorItem(
                title = "Carousel Style",
                subtitle = "Transition: $carouselStyle",
                icon = Icons.Default.ViewCarousel,
                expanded = showCarouselStyleMenu,
                onExpandedChange = { showCarouselStyleMenu = it },
                options = listOf("No Peek", "Standard Peek", "Zoom Center", "Scale Fade"),
                selectedOption = carouselStyle,
                onOptionSelect = { viewModel.setCarouselStyle(it) }
            )

            CategoryHeader("Home Configuration")

            // Home Collage selector
            ExposedSelectorItem(
                title = "Home Collage Pattern",
                subtitle = "Pattern: $homeCollagePattern",
                icon = Icons.Default.GridView,
                expanded = showCollageMenu,
                onExpandedChange = { showCollageMenu = it },
                options = listOf("Pattern A", "Pattern B", "Grid Uniform", "Asymmetric Block"),
                selectedOption = homeCollagePattern,
                onOptionSelect = { viewModel.setHomeCollagePattern(it) }
            )

            // Auto rotate collage patterns toggle
            ToggleItem(
                title = "Auto-Rotate Patterns",
                description = "Cycle collage layouts periodically on home screen",
                icon = Icons.Default.Autorenew,
                checked = autoRotatePatterns,
                onCheckedChange = { viewModel.setAutoRotatePatterns(it) }
            )

            CategoryHeader("Navigation and Bars")

            // Navbar style selector (Segmented UI: Pill vs Boxed)
            SegmentedNavBarStyleItem(
                selectedStyle = navBarStyle,
                onStyleSelected = { viewModel.setNavBarStyle(it) }
            )

            // Slim navbar toggle
            ToggleItem(
                title = "Slim NavBar",
                description = "Remove text labels from bottom bar for cleaner visuals",
                icon = Icons.Default.SpaceBar,
                checked = slimNavbar,
                onCheckedChange = { viewModel.setSlimNavbar(it) }
            )

            // Navbar Corner Radius slider
            SliderItem(
                title = "NavBar Corner Radius",
                value = navBarCornerRadius,
                range = 0f..28f,
                steps = 7,
                description = "${navBarCornerRadius.toInt()} dp",
                onValueChange = { viewModel.setNavBarCornerRadius(it) }
            )

            CategoryHeader("Lyrics and Navigation")

            // Immersive Lyrics toggle
            ToggleItem(
                title = "Immersive Lyrics",
                description = "Auto-hide control buttons when lyrics display is active",
                icon = Icons.Default.AutoAwesome,
                checked = immersiveLyrics,
                onCheckedChange = { viewModel.setImmersiveLyrics(it) }
            )

            // Auto-hide delay selector
            ExposedSelectorItem(
                title = "Auto-hide Delay",
                subtitle = "$lyricsAutoHideDelay seconds before fade",
                icon = Icons.Default.Timer,
                expanded = false, // simple selector handled in-line
                onExpandedChange = {},
                options = listOf(3, 5, 10, 15),
                selectedOption = lyricsAutoHideDelay,
                onOptionSelect = { viewModel.setLyricsAutoHideDelay(it) }
            )

            // Default Tab selector
            ExposedSelectorItem(
                title = "Default Tab",
                subtitle = "On launch: $defaultTab",
                icon = Icons.Default.Home,
                expanded = showDefaultTabMenu,
                onExpandedChange = { showDefaultTabMenu = it },
                options = listOf("Home", "Search", "Library", "More"),
                selectedOption = defaultTab,
                onOptionSelect = { viewModel.setDefaultTab(it) }
            )

            // Library navigation style
            ExposedSelectorItem(
                title = "Library Navigation Style",
                subtitle = "Display list as: $libraryNavStyle",
                icon = Icons.Default.ViewList,
                expanded = showLibNavStyleMenu,
                onExpandedChange = { showLibNavStyleMenu = it },
                options = listOf("Grid", "Linear List", "Tiled Album", "Card Swipe"),
                selectedOption = libraryNavStyle,
                onOptionSelect = { viewModel.setLibraryNavStyle(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterfaceScreen(
    viewModel: InterfaceViewModel,
    onBack: () -> Unit
) {
    val defaultOpenTab by viewModel.defaultOpenTab.collectAsState()
    val swipeToQueue by viewModel.swipeToQueue.collectAsState()
    val swipeChangeSong by viewModel.swipeChangeSong.collectAsState()

    var showOpenTabMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Interface Settings", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryHeader("Layout Ordering")

            // Arrange Tabs Visual Cue
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0x1AFFFFFF))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Arrange Nav Tabs (Drag-Reorder Mock)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Hold and slide to reorder bottom dashboard items", color = SoftCoolGrey, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    val tabs = listOf("Home", "Search", "Library", "More")
                    tabs.forEach { tabName ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(Color(0x0AFFFFFF), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DragHandle, "Drag", tint = SoftCoolGrey, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(tabName, color = Color.White, fontSize = 13.sp)
                            }
                            Icon(Icons.Default.Sort, "Reorder", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Arrange Filters Visual Cue
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0x1AFFFFFF))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Arrange Filter Chips", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Custom priority order for search feed filters", color = SoftCoolGrey, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    val filters = listOf("Songs", "Albums", "Artists", "Playlists")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filters.forEach { filterName ->
                            SuggestionChip(
                                onClick = {},
                                label = { Text(filterName, fontSize = 11.sp) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    labelColor = Color.White,
                                    containerColor = Color(0x14FFFFFF)
                                )
                            )
                        }
                    }
                }
            }

            CategoryHeader("Default Open Configurations")

            // Default open tab selector
            ExposedSelectorItem(
                title = "Default Open Tab",
                subtitle = "Opens first on launch: $defaultOpenTab",
                icon = Icons.Default.Launch,
                expanded = showOpenTabMenu,
                onExpandedChange = { showOpenTabMenu = it },
                options = listOf("Home", "Search", "Library", "More"),
                selectedOption = defaultOpenTab,
                onOptionSelect = { viewModel.setDefaultOpenTab(it) }
            )

            CategoryHeader("Player Gestures")

            // Swipe to queue toggle
            ToggleItem(
                title = "Swipe to Queue",
                description = "Swipe list songs horizontally to append next in queue",
                icon = Icons.Default.SwipeRight,
                checked = swipeToQueue,
                onCheckedChange = { viewModel.setSwipeToQueue(it) }
            )

            // Swipe horizontally to change song toggle
            ToggleItem(
                title = "Horizontal Player Swipes",
                description = "Swipe album cover inside player to trigger skip next/prev",
                icon = Icons.Default.Swipe,
                checked = swipeChangeSong,
                onCheckedChange = { viewModel.setSwipeChangeSong(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerAudioScreen(
    viewModel: PlayerAudioViewModel,
    onBack: () -> Unit
) {
    val autoLoadMore by viewModel.autoLoadMore.collectAsState()
    val seekIncrement by viewModel.seekIncrement.collectAsState()
    val audioQuality by viewModel.audioQuality.collectAsState()
    val audioNormalization by viewModel.audioNormalization.collectAsState()
    val skipSilence by viewModel.skipSilence.collectAsState()
    val minPlaybackDuration by viewModel.minPlaybackDuration.collectAsState()
    val skipOnError by viewModel.skipOnError.collectAsState()
    val stopOnTaskClear by viewModel.stopOnTaskClear.collectAsState()
    val persistentQueue by viewModel.persistentQueue.collectAsState()
    val audioDecoder by viewModel.audioDecoder.collectAsState()
    val preventSystemKilling by viewModel.preventSystemKilling.collectAsState()
    val keepPlayingClose by viewModel.keepPlayingClose.collectAsState()
    val enableReplayGain by viewModel.enableReplayGain.collectAsState()
    val gainMode by viewModel.gainMode.collectAsState()
    val castAutoPlay by viewModel.castAutoPlay.collectAsState()
    val resumeHeadphones by viewModel.resumeHeadphones.collectAsState()
    val crossfade by viewModel.crossfade.collectAsState()
    val persistentShuffle by viewModel.persistentShuffle.collectAsState()
    val showQueueHistory by viewModel.showQueueHistory.collectAsState()

    var showQualityMenu by remember { mutableStateOf(false) }
    var showDecoderMenu by remember { mutableStateOf(false) }
    var showGainModeMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Player & Audio Settings", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryHeader("General")

            // Auto load more songs
            ToggleItem(
                title = "Auto Load More Songs",
                description = "Automatically query similar recommendations",
                icon = Icons.Default.LibraryAdd,
                checked = autoLoadMore,
                onCheckedChange = { viewModel.setAutoLoadMore(it) }
            )

            // Seek Increment selector
            ExposedSelectorItem(
                title = "Seek Increment",
                subtitle = "$seekIncrement seconds",
                icon = Icons.Default.Forward10,
                expanded = false,
                onExpandedChange = {},
                options = listOf(5, 10, 15, 30),
                selectedOption = seekIncrement,
                onOptionSelect = { viewModel.setSeekIncrement(it) }
            )

            CategoryHeader("Audio Engine")

            // Audio Quality
            ExposedSelectorItem(
                title = "Audio Streaming Quality",
                subtitle = "Currently: $audioQuality quality",
                icon = Icons.Default.HighQuality,
                expanded = showQualityMenu,
                onExpandedChange = { showQualityMenu = it },
                options = listOf("Low", "Medium", "High", "Lossless Hi-Res"),
                selectedOption = audioQuality,
                onOptionSelect = { viewModel.setAudioQuality(it) }
            )

            // Audio Normalization
            ToggleItem(
                title = "Audio Normalization",
                description = "Maintains consistent volume thresholds across active tracks",
                icon = Icons.Default.GraphicEq,
                checked = audioNormalization,
                onCheckedChange = { viewModel.setAudioNormalization(it) }
            )

            // Skip Silence
            ToggleItem(
                title = "Skip Silence",
                description = "Eliminate silent leading/trailing segments",
                icon = Icons.Default.VolumeMute,
                checked = skipSilence,
                onCheckedChange = { viewModel.setSkipSilence(it) }
            )

            CategoryHeader("Playback Behavior")

            // Minimum Playback duration
            SliderItem(
                title = "Minimum Playback Duration",
                value = minPlaybackDuration.toFloat(),
                range = 0f..60f,
                steps = 6,
                description = "${minPlaybackDuration} seconds before stats count",
                onValueChange = { viewModel.setMinPlaybackDuration(it.toInt()) }
            )

            // Auto-skip to next on error
            ToggleItem(
                title = "Auto-Skip on Stream Error",
                description = "Instantly play next track if codec/network fails",
                icon = Icons.Default.SkipNext,
                checked = skipOnError,
                onCheckedChange = { viewModel.setSkipOnError(it) }
            )

            // Stop music on task clear
            ToggleItem(
                title = "Stop on Application Swipe Close",
                description = "Halt audio engine when app is cleared from recents list",
                icon = Icons.Default.PowerSettingsNew,
                checked = stopOnTaskClear,
                onCheckedChange = { viewModel.setStopOnTaskClear(it) }
            )

            CategoryHeader("Advanced Codecs & Services")

            // Persistent queue
            ToggleItem(
                title = "Persistent Playback Queue",
                description = "Reload active tracks and exact positions on startup",
                icon = Icons.Default.Save,
                checked = persistentQueue,
                onCheckedChange = { viewModel.setPersistentQueue(it) }
            )

            // Audio decoder
            ExposedSelectorItem(
                title = "Audio HW Decoder Priority",
                subtitle = "Selected: $audioDecoder",
                icon = Icons.Default.Memory,
                expanded = showDecoderMenu,
                onExpandedChange = { showDecoderMenu = it },
                options = listOf("System Default", "Software AAC", "OpenSL ES Engine", "AudioTrack Native"),
                selectedOption = audioDecoder,
                onOptionSelect = { viewModel.setAudioDecoder(it) }
            )

            // Prevent system killing app (foreground service)
            ToggleItem(
                title = "Persistent Foreground Service",
                description = "Keeps OS from killing engine during heavy resource use",
                icon = Icons.Default.Security,
                checked = preventSystemKilling,
                onCheckedChange = { viewModel.setPreventSystemKilling(it) }
            )

            CategoryHeader("Playback Sub-Screen Features")

            ToggleItem(
                title = "Keep Playing After App Closing",
                description = "Engine continues playing cleanly in task manager background",
                icon = Icons.Default.PlayCircle,
                checked = keepPlayingClose,
                onCheckedChange = { viewModel.setKeepPlayingClose(it) }
            )

            ToggleItem(
                title = "Enable ReplayGain",
                description = "Adjust level gain metadata based on target level",
                icon = Icons.Default.Equalizer,
                checked = enableReplayGain,
                onCheckedChange = { viewModel.setEnableReplayGain(it) }
            )

            if (enableReplayGain) {
                ExposedSelectorItem(
                    title = "ReplayGain Mode",
                    subtitle = "Mode: $gainMode",
                    icon = Icons.Default.Settings,
                    expanded = showGainModeMenu,
                    onExpandedChange = { showGainModeMenu = it },
                    options = listOf("Track", "Album", "Smart Dynamic"),
                    selectedOption = gainMode,
                    onOptionSelect = { viewModel.setGainMode(it) }
                )
            }

            ToggleItem(
                title = "Cast Auto-Play",
                description = "Auto start stream on casting screen detection",
                icon = Icons.Default.Cast,
                checked = castAutoPlay,
                onCheckedChange = { viewModel.setCastAutoPlay(it) }
            )

            ToggleItem(
                title = "Headphone Reconnect Playback Resume",
                description = "Resume automatically when jack or Bluetooth re-syncs",
                icon = Icons.Default.Headset,
                checked = resumeHeadphones,
                onCheckedChange = { viewModel.setResumeHeadphones(it) }
            )

            ToggleItem(
                title = "Audio Track Crossfade",
                description = "Subtle volume fade merge between overlapping songs",
                icon = Icons.Default.CompareArrows,
                checked = crossfade,
                onCheckedChange = { viewModel.setCrossfade(it) }
            )

            ToggleItem(
                title = "Persistent Shuffle Mode",
                description = "Lock track shuffling state permanently",
                icon = Icons.Default.Shuffle,
                checked = persistentShuffle,
                onCheckedChange = { viewModel.setPersistentShuffle(it) }
            )

            ToggleItem(
                title = "Show Queue History",
                description = "Enable swipe access to historic playback lists",
                icon = Icons.Default.History,
                checked = showQueueHistory,
                onCheckedChange = { viewModel.setShowQueueHistory(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    viewModel: EqualizerViewModel,
    onBack: () -> Unit
) {
    val preset by viewModel.preset.collectAsState()
    val bassBoost by viewModel.bassBoost.collectAsState()
    val bassBoostEnabled by viewModel.bassBoostEnabled.collectAsState()
    val virtualizer by viewModel.virtualizer.collectAsState()
    val virtualizerEnabled by viewModel.virtualizerEnabled.collectAsState()
    val volume by viewModel.volume.collectAsState()

    val band31 by viewModel.band31.collectAsState()
    val band62 by viewModel.band62.collectAsState()
    val band125 by viewModel.band125.collectAsState()
    val band250 by viewModel.band250.collectAsState()
    val band500 by viewModel.band500.collectAsState()

    val presets = listOf("Flat", "Rock", "Pop", "Hip Hop", "Classical", "Custom Bass")

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("App Equalizer", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                actions = {
                    TextButton(onClick = {
                        viewModel.setBand31(0)
                        viewModel.setBand62(0)
                        viewModel.setBand125(0)
                        viewModel.setBand250(0)
                        viewModel.setBand500(0)
                        viewModel.setPreset("Flat")
                        viewModel.setBassBoost(50)
                        viewModel.setVirtualizer(30)
                    }) {
                        Text("RESET", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Preset Scrollable Row
            Text("Presets", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                presets.forEach { presetName ->
                    val isSelected = preset == presetName
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color(0x14FFFFFF))
                            .clickable { viewModel.setPreset(presetName) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(presetName, color = if (isSelected) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Divider(color = Color(0x10FFFFFF))

            // 5 Band Decibel Adjusters
            Text("Frequency Bands Adjustment", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EqBandSlider(label = "31 Hz", value = band31, onValueChange = { viewModel.setBand31(it) })
                    EqBandSlider(label = "62 Hz", value = band62, onValueChange = { viewModel.setBand62(it) })
                    EqBandSlider(label = "125 Hz", value = band125, onValueChange = { viewModel.setBand125(it) })
                    EqBandSlider(label = "250 Hz", value = band250, onValueChange = { viewModel.setBand250(it) })
                    EqBandSlider(label = "500 Hz", value = band500, onValueChange = { viewModel.setBand500(it) })
                }
            }

            Divider(color = Color(0x10FFFFFF))

            // Bass Boost knob/slider
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Waves, "Bass", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Bass Boost", fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Enhance low end resonance", color = SoftCoolGrey, fontSize = 11.sp)
                            }
                        }
                        Switch(
                            checked = bassBoostEnabled,
                            onCheckedChange = { viewModel.setBassBoostEnabled(it) },
                            colors = sktSwitchColors()
                        )
                    }
                    if (bassBoostEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Slider(
                            value = bassBoost.toFloat(),
                            onValueChange = { viewModel.setBassBoost(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Text("$bassBoost%", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.End))
                    }
                }
            }

            // Virtualizer Knob/Slider
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SpatialAudio, "Virtualizer", tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Virtualizer (3D Audio)", fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Simulate spatial 3D surround soundstage", color = SoftCoolGrey, fontSize = 11.sp)
                            }
                        }
                        Switch(
                            checked = virtualizerEnabled,
                            onCheckedChange = { viewModel.setVirtualizerEnabled(it) },
                            colors = sktSwitchColors()
                        )
                    }
                    if (virtualizerEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Slider(
                            value = virtualizer.toFloat(),
                            onValueChange = { viewModel.setVirtualizer(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                        Text("$virtualizer%", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.End))
                    }
                }
            }

            // Volume slider
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, "Volume", tint = Color.White)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Main Pre-Amp Volume Gain", fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Gain: $volume%", color = SoftCoolGrey, fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = volume.toFloat(),
                        onValueChange = { viewModel.setVolume(it.toInt()) },
                        valueRange = 0f..100f
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun EqBandSlider(label: String, value: Int, onValueChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.width(52.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = -12f..12f,
            steps = 24,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (value >= 0) "+$value dB" else "$value dB",
            color = if (value == 0) SoftCoolGrey else MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(64.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicManagementScreen(
    viewModel: MusicManagementViewModel,
    onBack: () -> Unit
) {
    val excludedDirs by viewModel.excludedDirs.collectAsState()
    val artistParsing by viewModel.artistParsing.collectAsState()
    val minSongDuration by viewModel.minSongDuration.collectAsState()
    val autoScanLrc by viewModel.autoScanLrc.collectAsState()
    val lyricsSourcePriority by viewModel.lyricsSourcePriority.collectAsState()

    var showArtistParsingMenu by remember { mutableStateOf(false) }
    var showLyricsPriorityMenu by remember { mutableStateOf(false) }

    var showRebuildDialog by remember { mutableStateOf(false) }
    var showResetLyricsDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Content Filtering", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryHeader("Content Duration")

            // Minimum Song Duration slider
            SliderItem(
                title = "Minimum Song Duration Limit",
                value = minSongDuration.toFloat(),
                range = 0f..120f,
                steps = 12,
                description = "${minSongDuration} seconds (filter ringtones/notifications)",
                onValueChange = { viewModel.setMinSongDuration(it.toInt()) }
            )

            CategoryHeader("Lyrics Options")

            // Lyrics Source Priority
            ExposedSelectorItem(
                title = "Lyrics Retrieval Priority",
                subtitle = "Default source: $lyricsSourcePriority",
                icon = Icons.Default.Description,
                expanded = showLyricsPriorityMenu,
                onExpandedChange = { showLyricsPriorityMenu = it },
                options = listOf("Online First", "Local First", "Local Only", "Online Only"),
                selectedOption = lyricsSourcePriority,
                onOptionSelect = { viewModel.setLyricsSourcePriority(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Confirmation dialogs
    if (showRebuildDialog) {
        AlertDialog(
            onDismissRequest = { showRebuildDialog = false },
            title = { Text("Rebuild Song Database?", fontWeight = FontWeight.Bold, color = Color.White) },
            text = { Text("This will completely clear your cached song records, playlists references, and history, force scanning all local folders from scratch. This action cannot be undone.", color = SoftCoolGrey) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    onClick = {
                        showRebuildDialog = false
                        Toast.makeText(context, "Database cleared! Re-indexing files...", Toast.LENGTH_LONG).show()
                    }
                ) {
                    Text("Rebuild", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRebuildDialog = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = Color(0xFF161F30)
        )
    }

    if (showResetLyricsDialog) {
        AlertDialog(
            onDismissRequest = { showResetLyricsDialog = false },
            title = { Text("Reset Cached Lyrics?", fontWeight = FontWeight.Bold, color = Color.White) },
            text = { Text("This will permanently delete all metadata associations and custom-downloaded synced lyrics, requiring manual re-linking or online parsing.", color = SoftCoolGrey) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                    onClick = {
                        showResetLyricsDialog = false
                        Toast.makeText(context, "Lyrics database purged successfully!", Toast.LENGTH_LONG).show()
                    }
                ) {
                    Text("Reset", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetLyricsDialog = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = Color(0xFF161F30)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperimentalScreen(
    viewModel: ExperimentalViewModel,
    onBack: () -> Unit
) {
    val expPlayerUiLoading by viewModel.expPlayerUiLoading.collectAsState()
    var showCrashDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Experimental Options", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryHeader("Experiments")

            ToggleItem(
                title = "Experimental Player UI Loading",
                description = "Loads audio components asynchronously using pre-cached threads",
                icon = Icons.Default.FlashOn,
                checked = expPlayerUiLoading,
                onCheckedChange = { viewModel.setExpPlayerUiLoading(it) }
            )

            Button(
                onClick = {
                    Toast.makeText(context, "Launching test onboarding sequence...", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0x14FFFFFF), contentColor = Color.White)
            ) {
                Icon(Icons.Default.PlayArrow, "Onboarding")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test Setup Flow (Launch Onboarding)", fontWeight = FontWeight.Bold)
            }

            CategoryHeader("Maintenance")

            Button(
                onClick = {
                    Toast.makeText(context, "Regenerating Custom Daily Mix recommendations...", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0x14FFFFFF), contentColor = Color.White)
            ) {
                Icon(Icons.Default.QueueMusic, "Regen Mix")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Force Daily Mix Regeneration", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    Toast.makeText(context, "Regenerating User Analytics dashboard statistics...", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0x14FFFFFF), contentColor = Color.White)
            ) {
                Icon(Icons.Default.TrendingUp, "Regen Stats")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Force Stats Regeneration", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    Toast.makeText(context, "Regenerating dynamic palette extracts on song indices...", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0x14FFFFFF), contentColor = Color.White)
            ) {
                Icon(Icons.Default.Palette, "Regen Palette")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Force Album Palette Regeneration", fontWeight = FontWeight.Bold)
            }

            CategoryHeader("Diagnostics")

            Button(
                onClick = { showCrashDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.2f), contentColor = Color(0xFFEF4444)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.BugReport, "Crash")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Trigger Test Crash (Diagnostics)", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCrashDialog) {
        AlertDialog(
            onDismissRequest = { showCrashDialog = false },
            title = { Text("Trigger Test Crash?", fontWeight = FontWeight.Bold, color = Color.White) },
            text = { Text("This will simulate a synthetic RuntimeException to verify crash handling services. The app will immediately close.", color = SoftCoolGrey) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    onClick = {
                        showCrashDialog = false
                        throw RuntimeException("Diagnostics synthetic crash triggered by SKT Flow User Settings!")
                    }
                ) {
                    Text("Trigger Crash", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCrashDialog = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = Color(0xFF161F30)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val updateRepository = remember { com.example.data.update.UpdateCheckerRepository() }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfoToShow by remember { mutableStateOf<com.example.data.update.AppUpdateInfo?>(null) }

    updateInfoToShow?.let { updateInfo ->
        com.example.ui.components.UpdateAvailableDialog(
            updateInfo = updateInfo,
            onDismiss = { updateInfoToShow = null }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("About SKT Flow", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .border(2.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "SKT Flow App Icon",
                    tint = Color.Black,
                    modifier = Modifier.size(52.dp)
                )
            }

            Text("SKT Flow", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("Version ${com.example.BuildConfig.VERSION_NAME} (Build ${com.example.BuildConfig.VERSION_CODE})", fontSize = 13.sp, color = SoftCoolGrey)

            Spacer(modifier = Modifier.height(4.dp))

            // Manual Check for Updates Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                border = BorderStroke(1.dp, Color(0x2022D3EE))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("Software Updates", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("GitHub Release Channel", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x2022D3EE)
                        ) {
                            Text(
                                text = "v${com.example.BuildConfig.VERSION_NAME}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF22D3EE),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Repository: ${com.example.data.update.UpdateConstants.GITHUB_OWNER}/${com.example.data.update.UpdateConstants.GITHUB_REPO}",
                        color = SoftCoolGrey,
                        fontSize = 12.sp
                    )

                    Button(
                        onClick = {
                            if (!isCheckingUpdate) {
                                isCheckingUpdate = true
                                coroutineScope.launch {
                                    Toast.makeText(context, "Checking GitHub for updates...", Toast.LENGTH_SHORT).show()
                                    when (val result = updateRepository.checkForUpdates()) {
                                        is com.example.data.update.UpdateCheckResult.UpdateAvailable -> {
                                            isCheckingUpdate = false
                                            updateInfoToShow = result.updateInfo
                                        }
                                        is com.example.data.update.UpdateCheckResult.UpToDate -> {
                                            isCheckingUpdate = false
                                            Toast.makeText(
                                                context,
                                                "You are on the latest version (v${result.currentVersion})",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                        is com.example.data.update.UpdateCheckResult.Error -> {
                                            isCheckingUpdate = false
                                            val errorMsg = if (result.isNotFound404) {
                                                "No releases found on GitHub repository (${com.example.data.update.UpdateConstants.GITHUB_OWNER}/${com.example.data.update.UpdateConstants.GITHUB_REPO})."
                                            } else {
                                                "Update check failed: ${result.message}"
                                            }
                                            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF22D3EE),
                            contentColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFF0F172A),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking GitHub...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Check for Updates", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Developer", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Sumit Kumar Tiwari", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Architected as an offline-first and premium audio streaming hub for Android devices.", color = SoftCoolGrey, fontSize = 12.sp)

                    Divider(color = Color(0x10FFFFFF), modifier = Modifier.padding(vertical = 8.dp))

                    Text("Credits & Libraries", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("• Kotlin Coroutines & Flow\n• Jetpack Compose & M3\n• Jetpack DataStore Preferences\n• Media3 Exoplayer Audio Engine\n• NewPipe Extractor parsing core", color = Color.White, fontSize = 12.sp, lineHeight = 20.sp)
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Text("made with ❤️ with Sumit Kumar Tiwari", color = SoftCoolGrey.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountAndSyncScreen(
    authViewModel: com.example.ui.viewmodel.AuthViewModel = viewModel(),
    musicViewModel: com.example.ui.viewmodel.MusicViewModel = viewModel(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by authViewModel.currentUser.collectAsState()
    val isSyncing by musicViewModel.isSyncing.collectAsState()
    val isRestoring by musicViewModel.isRestoring.collectAsState()
    val lastSyncTime by musicViewModel.lastSyncTime.collectAsState()
    val scope = rememberCoroutineScope()

    val formattedSyncTime = remember(lastSyncTime) {
        if (lastSyncTime != null && lastSyncTime!! > 0) {
            val sdf = java.text.SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", java.util.Locale.getDefault())
            sdf.format(java.util.Date(lastSyncTime!!))
        } else {
            "Never"
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Account and Sync", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // User Profile Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF00E5FF), Color(0xFF6366F1))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentUser?.displayName?.take(1)?.uppercase()
                                    ?: currentUser?.email?.take(1)?.uppercase()
                                    ?: "G",
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            val displayNameText = currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "SKT Listener"
                            Text(
                                text = displayNameText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currentUser?.email ?: "",
                                color = SoftCoolGrey,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Google Account Active",
                                    color = Color(0xFF10B981),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (currentUser != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = {
                                authViewModel.logout()
                                Toast.makeText(context, "Signed out successfully", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444))
                        ) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Sign Out", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Cloud Sync Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Cloud Synchronization", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        }
                        if (isSyncing || isRestoring) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Synced", tint = Color(0xFF10B981), modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when {
                            isSyncing -> "Status: Syncing local changes to cloud..."
                            isRestoring -> "Status: Restoring library from cloud..."
                            else -> "Status: Up to date"
                        },
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Last synced: $formattedSyncTime",
                        color = SoftCoolGrey,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                musicViewModel.forceBackupNow { success, msg ->
                                    scope.launch {
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isSyncing && !isRestoring,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Now", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                musicViewModel.restoreFromCloud { success, msg ->
                                    scope.launch {
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isSyncing && !isRestoring,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isClearing by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Storage", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Application Cache & Data", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Temporary artwork thumbnails, search responses, and stream cache are stored locally for fast offline access.", fontSize = 13.sp, color = SoftCoolGrey)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            isClearing = true
                            try {
                                context.cacheDir.deleteRecursively()
                                Toast.makeText(context, "Application cache cleared successfully!", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Cache clear failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            } finally {
                                isClearing = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Cache Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryHeader(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
    )
}

@Composable
fun SettingsCategoryItem(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ChevronRight, "Navigate", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun sktSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = Color(0xFF00E5FF),
    checkedBorderColor = Color.Transparent,
    checkedIconColor = Color(0xFF090C11),
    uncheckedThumbColor = Color(0xFF909BB0),
    uncheckedTrackColor = Color(0xFF1E2638),
    uncheckedBorderColor = Color(0xFF3B475D)
)

@Composable
fun ToggleItem(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, title, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = sktSwitchColors()
            )
        }
    }
}

@Composable
fun <T> ExposedSelectorItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    options: List<T>,
    selectedOption: T,
    onOptionSelect: (T) -> Unit
) {
    var inExpanded by remember { mutableStateOf(expanded) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { inExpanded = !inExpanded }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, title, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Default.ArrowDropDown, "Select", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            DropdownMenu(
                expanded = inExpanded,
                onDismissRequest = { inExpanded = false },
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.toString(), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp) },
                        onClick = {
                            onOptionSelect(option)
                            inExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SliderItem(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    description: String,
    onValueChange: (Float) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Text(description, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                steps = steps,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    viewModel: com.example.ui.viewmodel.MusicViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isRestoring by viewModel.isRestoring.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Backup and Restore", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF0E131F))
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Intro text card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F30)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Cloud Backup & Restore",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Securely backup your playlists, favorite songs, and recently played list using Firebase Cloud Firestore. Access your music library anywhere on any device by logging into your account.",
                            fontSize = 14.sp,
                            color = SoftCoolGrey
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Backup Section
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F30)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Save to Cloud",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Instantly back up your local favorites, playlists, and history to Firestore. If you are offline, updates are queued and will sync automatically when you reconnect.",
                            fontSize = 13.sp,
                            color = SoftCoolGrey
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                viewModel.forceBackupNow { success, message ->
                                    scope.launch {
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isSyncing && !isRestoring,
                            modifier = Modifier.fillMaxWidth().testTag("backup_now_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Backing up...")
                            } else {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Backup Now")
                            }
                        }
                    }
                }

                // Restore Section
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F30)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Restore from Cloud",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Download and merge your cloud-saved libraries with your local Room database. Restores your liked songs, playlists, and recently played tracks safely without creating duplicates.",
                            fontSize = 13.sp,
                            color = SoftCoolGrey
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                viewModel.restoreFromCloud { success, message ->
                                    scope.launch {
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isRestoring && !isSyncing,
                            modifier = Modifier.fillMaxWidth().testTag("restore_from_cloud_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            if (isRestoring) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Restoring...")
                            } else {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Restore from Cloud")
                            }
                        }
                    }
                }
            }

            // Universal Restoring / Syncing Loading Overlay
            if (isRestoring || isSyncing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.7f))
                        .clickable(enabled = false) {}, // absorb clicks
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161F30)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isRestoring) "Restoring your data..." else "Backing up your data...",
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentedNavBarStyleItem(
    selectedStyle: String,
    onStyleSelected: (String) -> Unit
) {
    val isCurrentBoxed = selectedStyle.equals("Boxed", ignoreCase = true)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = "Navigation Bar Style",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Navigation Bar Style",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isCurrentBoxed) "Boxed (Individual Floating Buttons)" else "Pill (Connected Single Bar)",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val options = listOf("Pill", "Boxed")

                options.forEach { option ->
                    val isSelected = if (option == "Boxed") isCurrentBoxed else !isCurrentBoxed

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                            .clickable {
                                onStyleSelected(option)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = if (option == "Pill") "Pill" else "Boxed",
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}
