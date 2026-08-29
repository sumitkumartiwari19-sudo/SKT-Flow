package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ScreenTab
import com.example.ui.screens.settings.AppearanceViewModel

@Composable
fun GlassmorphicBottomBar(
    currentTab: ScreenTab,
    onTabSelected: (ScreenTab) -> Unit,
    modifier: Modifier = Modifier,
    appearanceViewModel: AppearanceViewModel = viewModel()
) {
    val navBarStyle by appearanceViewModel.navBarStyle.collectAsState()
    val slimNavbar by appearanceViewModel.slimNavbar.collectAsState()
    val navBarCornerRadius by appearanceViewModel.navBarCornerRadius.collectAsState()

    GlassmorphicBottomBar(
        currentTab = currentTab,
        onTabSelected = onTabSelected,
        navBarStyle = navBarStyle,
        slimNavbar = slimNavbar,
        navBarCornerRadius = navBarCornerRadius,
        modifier = modifier
    )
}

@Composable
fun GlassmorphicBottomBar(
    currentTab: ScreenTab,
    onTabSelected: (ScreenTab) -> Unit,
    navBarStyle: String,
    slimNavbar: Boolean,
    navBarCornerRadius: Float,
    modifier: Modifier = Modifier
) {
    if (navBarStyle.equals("Boxed", ignoreCase = true)) {
        BoxedBottomBar(
            currentTab = currentTab,
            onTabSelected = onTabSelected,
            slimNavbar = slimNavbar,
            navBarCornerRadius = navBarCornerRadius,
            modifier = modifier
        )
    } else {
        PillBottomBar(
            currentTab = currentTab,
            onTabSelected = onTabSelected,
            slimNavbar = slimNavbar,
            navBarCornerRadius = navBarCornerRadius,
            modifier = modifier
        )
    }
}

@Composable
fun rememberNavBarContainerShape(cornerRadius: Float): RoundedCornerShape {
    val animatedCornerRadius by animateFloatAsState(
        targetValue = cornerRadius,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "NavBarContainerCornerRadius"
    )
    return remember(animatedCornerRadius) {
        RoundedCornerShape(animatedCornerRadius.dp)
    }
}

@Composable
private fun PillBottomBar(
    currentTab: ScreenTab,
    onTabSelected: (ScreenTab) -> Unit,
    slimNavbar: Boolean,
    navBarCornerRadius: Float,
    modifier: Modifier = Modifier
) {
    // Dynamic Theme Detection
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val cornerShape = rememberNavBarContainerShape(navBarCornerRadius)

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .shadow(
                elevation = if (isDark) 16.dp else 24.dp,
                shape = cornerShape,
                clip = false,
                ambientColor = if (isDark) Color(0xFF6366F1).copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.12f),
                spotColor = if (isDark) Color(0xFFEC4899).copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.22f)
            )
            // Glassmorphism base container background
            .background(
                brush = if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xB311141B),
                            Color(0xCC090B0F)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xC8FFFFFF),
                            Color(0xDCF1F5F9)
                        )
                    )
                },
                shape = cornerShape
            )
            // Gradient tint for glass depth
            .background(
                brush = if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF4F46E5).copy(alpha = 0.08f),
                            Color(0xFF9333EA).copy(alpha = 0.08f),
                            Color(0xFFEC4899).copy(alpha = 0.05f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFE0E7FF).copy(alpha = 0.25f),
                            Color(0xFFFCE7F3).copy(alpha = 0.25f)
                        )
                    )
                },
                shape = cornerShape
            )
            // Fine 1px gradient glass border
            .border(
                width = 1.dp,
                brush = if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.03f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.8f),
                            Color.Black.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.45f)
                        )
                    )
                },
                shape = cornerShape
            )
            .clip(cornerShape)
    ) {
        // Underlying blur layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .blur(24.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                NavigationItem(ScreenTab.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
                NavigationItem(ScreenTab.Search, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
                NavigationItem(ScreenTab.Library, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
                NavigationItem(ScreenTab.More, "More", Icons.Filled.Person, Icons.Outlined.Person, "nav_more")
            )

            tabs.forEach { item ->
                val isSelected = currentTab == item.tab

                // On-tap scale bounce animation
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val iconScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.82f else if (isSelected) 1.1f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "BottomBarIconScale_${item.label}"
                )

                // Render tab item container
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null, // Disable default ripple for sleek glass feeling
                            onClick = { onTabSelected(item.tab) }
                        )
                        .padding(vertical = 4.dp)
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    // Active Tab Pill with Gradient + Glow
                    if (isSelected) {
                        // Soft active icon backglow
                        Box(
                            modifier = Modifier
                                .size(width = 80.dp, height = 36.dp)
                                .blur(8.dp)
                                .background(
                                    brush = if (isDark) {
                                        Brush.radialGradient(
                                            colors = listOf(Color(0xFF8B5CF6).copy(alpha = 0.35f), Color.Transparent)
                                        )
                                    } else {
                                        Brush.radialGradient(
                                            colors = listOf(Color(0xFFF97316).copy(alpha = 0.3f), Color.Transparent)
                                        )
                                    }
                                )
                        )

                        // Pill background gradient with spring-like appearance
                        Box(
                            modifier = Modifier
                                .height(38.dp)
                                .fillMaxWidth(0.92f)
                                .background(
                                    brush = if (isDark) {
                                        Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)))
                                    } else {
                                        Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFEC4899)))
                                    },
                                    shape = RoundedCornerShape(20.dp)
                                )
                        )
                    }

                    // Content layout (Icon & Text side-by-side)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .scale(iconScale)
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.filledIcon else item.outlinedIcon,
                            contentDescription = item.label,
                            tint = if (isSelected) {
                                Color.White
                            } else {
                                if (isDark) Color.White.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.size(22.dp)
                        )

                        // Smooth transition for showing label only for active tab
                        if (!slimNavbar) {
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessHigh)),
                                exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessHigh))
                            ) {
                                Row {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        ),
                                        maxLines = 1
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

@Composable
private fun BoxedBottomBar(
    currentTab: ScreenTab,
    onTabSelected: (ScreenTab) -> Unit,
    slimNavbar: Boolean,
    navBarCornerRadius: Float,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val boxShape = rememberNavBarContainerShape(navBarCornerRadius)

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tabs = listOf(
            NavigationItem(ScreenTab.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            NavigationItem(ScreenTab.Search, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
            NavigationItem(ScreenTab.Library, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
            NavigationItem(ScreenTab.More, "More", Icons.Filled.Person, Icons.Outlined.Person, "nav_more")
        )

        tabs.forEach { item ->
            val isSelected = currentTab == item.tab

            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.88f else if (isSelected) 1.04f else 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "BoxScale_${item.label}"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (slimNavbar) 48.dp else 56.dp)
                    .scale(scale)
                    .shadow(
                        elevation = if (isSelected) (if (isDark) 12.dp else 16.dp) else 4.dp,
                        shape = boxShape,
                        clip = false,
                        ambientColor = if (isSelected) Color(0xFF6366F1).copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.08f),
                        spotColor = if (isSelected) Color(0xFFEC4899).copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.12f)
                    )
                    .background(
                        brush = if (isSelected) {
                            if (isDark) {
                                Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFEC4899)))
                            }
                        } else {
                            if (isDark) {
                                Brush.linearGradient(
                                    listOf(
                                        Color(0x991E2330),
                                        Color(0xB3131722)
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xC8FFFFFF),
                                        Color(0xDCF1F5F9)
                                    )
                                )
                            }
                        },
                        shape = boxShape
                    )
                    .border(
                        width = 1.dp,
                        brush = if (isSelected) {
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.4f),
                                    Color.White.copy(alpha = 0.1f)
                                )
                            )
                        } else {
                            if (isDark) {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.15f),
                                        Color.White.copy(alpha = 0.03f)
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.9f),
                                        Color.Black.copy(alpha = 0.08f)
                                    )
                                )
                            }
                        },
                        shape = boxShape
                    )
                    .clip(boxShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onTabSelected(item.tab) }
                    )
                    .testTag(item.testTag),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isSelected) item.filledIcon else item.outlinedIcon,
                        contentDescription = item.label,
                        tint = if (isSelected) {
                            Color.White
                        } else {
                            if (isDark) Color.White.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.size(20.dp)
                    )

                    if (!slimNavbar) {
                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) {
                                    Color.White
                                } else {
                                    if (isDark) Color.White.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                }
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private data class NavigationItem(
    val tab: ScreenTab,
    val label: String,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector,
    val testTag: String
)
