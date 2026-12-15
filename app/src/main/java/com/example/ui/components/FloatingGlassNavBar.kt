package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.NavBarConfig
import com.example.domain.model.NavBarStyle
import com.example.domain.model.NavIndicatorStyle
import com.example.domain.model.NavTabIconStyle
import com.example.gestures.effectiveSwipeDistancePx
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.abs

enum class LuminaTab(
    val routeKey: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIBRARY("library", "Library", Icons.Filled.Home, Icons.Outlined.Home),
    VIDEOS("videos", "Videos", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    AUDIO("audio", "Audio", Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    PLAYLISTS("playlists", "Playlists", Icons.AutoMirrored.Filled.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings);

    companion object {
        fun fromRouteKey(key: String): LuminaTab? = entries.firstOrNull { it.routeKey == key }
    }
}

@Composable
fun FloatingGlassNavBar(
    selectedTab: LuminaTab,
    onSelectTab: (LuminaTab) -> Unit,
    navConfig: NavBarConfig,
    ambientPrimary: Color,
    ambientSecondary: Color,
    modifier: Modifier = Modifier,
    gesturesConfig: GesturePreferencesConfig = GesturePreferencesConfig()
) {
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current

    val visibleTabs = remember(navConfig.enabledTabs) {
        navConfig.resolvedTabKeys().mapNotNull { LuminaTab.fromRouteKey(it) }
            .ifEmpty { listOf(LuminaTab.LIBRARY) }
    }

    val horizontalPad = when (navConfig.style) {
        NavBarStyle.FLOATING_PILL -> 14.dp
        NavBarStyle.DOCKED_GLASS -> 0.dp
        NavBarStyle.COMPACT_CAPSULE -> 28.dp
    }
    val bottomPad = if (navConfig.style == NavBarStyle.DOCKED_GLASS) 0.dp else 10.dp
    val corner = if (navConfig.style == NavBarStyle.DOCKED_GLASS) 20.dp else navConfig.cornerRadiusDp.dp
    val shape = if (navConfig.style == NavBarStyle.DOCKED_GLASS) {
        RoundedCornerShape(topStart = corner, topEnd = corner)
    } else {
        RoundedCornerShape(corner)
    }

    val baseBg = Color(navConfig.backgroundArgb)
    val fillAlpha = (1f - navConfig.glassTransparency * 1.15f).coerceIn(0.45f, 0.92f)
    val surfaceColor = if (tokens.isLight) {
        Color.White.copy(alpha = (0.72f + navConfig.glassTransparency * 0.4f).coerceIn(0.55f, 0.94f))
    } else {
        baseBg.copy(alpha = fillAlpha)
    }

    val borderBrush = if (navConfig.ambientInfluence) {
        Brush.horizontalGradient(
            listOf(
                ambientPrimary.copy(alpha = 0.45f),
                tokens.borderGlass,
                ambientSecondary.copy(alpha = 0.45f)
            )
        )
    } else {
        Brush.horizontalGradient(listOf(tokens.borderGlass, tokens.borderGlass))
    }

    val targetBarHeight = navConfig.barHeightDp.coerceIn(52f, 84f).dp
    val itemSpacing = navConfig.itemSpacingDp.coerceIn(0f, 16f).dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = horizontalPad, vertical = bottomPad),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(min = targetBarHeight)
                .shadow(16.dp, shape, clip = false)
                .clip(shape)
                .pointerInput(selectedTab, visibleTabs, gesturesConfig) {
                    val rule = gesturesConfig.ruleFor(GestureId.NAV_BAR_SWIPE_TABS)
                    if (gesturesConfig.masterEnabled && rule.enabled &&
                        rule.action == GestureAction.SWITCH_NEXT_TAB && visibleTabs.size > 1
                    ) {
                        var totalDx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDx = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                totalDx += dragAmount
                            },
                            onDragEnd = {
                                if (abs(totalDx) >= rule.effectiveSwipeDistancePx(density.density)) {
                                    val idx = visibleTabs.indexOf(selectedTab).coerceAtLeast(0)
                                    val nextIdx = if (totalDx < 0f) {
                                        (idx + 1) % visibleTabs.size
                                    } else {
                                        (idx - 1 + visibleTabs.size) % visibleTabs.size
                                    }
                                    onSelectTab(visibleTabs[nextIdx])
                                }
                            }
                        )
                    }
                }
        ) {
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && navConfig.blurIntensity > 4f) {
                Modifier.blur((navConfig.blurIntensity * 0.4f).coerceIn(0f, 18f).dp)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurMod)
                    .background(surfaceColor)
                    .then(
                        if (navConfig.ambientInfluence) {
                            Modifier.background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ambientPrimary.copy(alpha = 0.14f),
                                        Color.Transparent,
                                        ambientSecondary.copy(alpha = 0.14f)
                                    )
                                )
                            )
                        } else Modifier
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = targetBarHeight)
                    .border(1.dp, borderBrush, shape)
                    .padding(horizontal = 8.dp, vertical = if (navConfig.style == NavBarStyle.COMPACT_CAPSULE) 4.dp else 6.dp),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleTabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    NavBarTabItem(
                        tab = tab,
                        selected = isSelected,
                        navConfig = navConfig,
                        accentColor = if (navConfig.ambientInfluence) ambientPrimary else tokens.primaryAccent,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavBarTabItem(
    tab: LuminaTab,
    selected: Boolean,
    navConfig: NavBarConfig,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val iconStyle = navConfig.iconStyleFor(tab.routeKey)
    val tint by animateColorAsState(
        targetValue = if (selected) accentColor else tokens.textSecondary,
        label = "navTint"
    )
    val extraBoldBoost = if (selected && iconStyle == NavTabIconStyle.BOLD) 3.5f else 0f
    val iconSize by animateDpAsState(
        targetValue = (navConfig.iconSizeDp + (if (selected) 2f else 0f) + extraBoldBoost).dp,
        animationSpec = spring(stiffness = 500f),
        label = "navIconSize"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val showLabel = navConfig.showLabels && navConfig.style != NavBarStyle.COMPACT_CAPSULE

    val iconVector = when (iconStyle) {
        NavTabIconStyle.FILLED -> tab.selectedIcon
        NavTabIconStyle.OUTLINED -> tab.unselectedIcon
        NavTabIconStyle.DEFAULT, NavTabIconStyle.BOLD, NavTabIconStyle.GLOW ->
            if (selected) tab.selectedIcon else tab.unselectedIcon
    }

    val pillBg = when {
        !selected -> Color.Transparent
        iconStyle == NavTabIconStyle.GLOW -> accentColor.copy(alpha = 0.28f)
        navConfig.indicatorStyle == NavIndicatorStyle.GLOW_PILL -> accentColor.copy(alpha = 0.22f)
        navConfig.indicatorStyle == NavIndicatorStyle.GLASS_CAPSULE -> Color.White.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val pillBorder = when {
        selected && navConfig.indicatorStyle == NavIndicatorStyle.BORDER_RING -> accentColor.copy(alpha = 0.78f)
        selected && iconStyle == NavTabIconStyle.GLOW -> accentColor.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .testTag("nav_tab_${tab.routeKey}")
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accentColor),
                onClick = onClick
            )
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(100.dp))
                .background(pillBg)
                .border(1.dp, pillBorder, RoundedCornerShape(100.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = tab.label,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                    fontSize = 11.sp
                ),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AnimatedVisibility(
            visible = selected && navConfig.indicatorStyle == NavIndicatorStyle.DOT_UNDER,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun GlassNavigationRail(
    selectedTab: LuminaTab,
    onSelectTab: (LuminaTab) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    navConfig: NavBarConfig = NavBarConfig()
) {
    val tokens = LocalGlassTokens.current
    val visibleTabs = remember(navConfig.enabledTabs) {
        navConfig.resolvedTabKeys().mapNotNull { LuminaTab.fromRouteKey(it) }
            .ifEmpty { listOf(LuminaTab.LIBRARY) }
    }
    NavigationRail(
        modifier = modifier
            .padding(vertical = 12.dp, horizontal = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, tokens.borderGlass, RoundedCornerShape(24.dp)),
        containerColor = tokens.surfaceGlassStrong
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        visibleTabs.forEach { tab ->
            val selected = tab == selectedTab
            val iconStyle = navConfig.iconStyleFor(tab.routeKey)
            val icon = when (iconStyle) {
                NavTabIconStyle.FILLED -> tab.selectedIcon
                NavTabIconStyle.OUTLINED -> tab.unselectedIcon
                else -> if (selected) tab.selectedIcon else tab.unselectedIcon
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) accentColor else tokens.textSecondary
                    )
                },
                label = if (navConfig.showLabels) {
                    { Text(tab.label, maxLines = 1) }
                } else null,
                modifier = Modifier.testTag("nav_rail_${tab.routeKey}")
            )
        }
    }
}
