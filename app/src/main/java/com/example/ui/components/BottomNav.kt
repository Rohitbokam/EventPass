package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialBlack
import com.example.ui.theme.EditorialGray100
import com.example.ui.theme.EditorialGray400
import com.example.ui.theme.EditorialGray50
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.AppScreen

@Composable
fun AppBottomNav(
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit
) {
    val isEventsActive = currentScreen is AppScreen.EventsList ||
            currentScreen is AppScreen.EventDetails ||
            currentScreen is AppScreen.CreateEvent ||
            currentScreen is AppScreen.PassView
    val isVerifyActive = currentScreen is AppScreen.VerifyScanner
    val isSettingsActive = currentScreen is AppScreen.Settings

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(PureWhite)
            .border(width = 1.dp, color = EditorialGray100)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Events Tab
            EditorialNavItem(
                title = "EVENTS",
                iconSelected = Icons.Filled.EventNote,
                iconUnselected = Icons.Outlined.EventNote,
                isSelected = isEventsActive,
                onClick = { onNavigate(AppScreen.EventsList) },
                testTag = "nav_events_tab",
                modifier = Modifier.weight(1f)
            )

            // Verify Center Scanner Tab (Elevated pill / badge styling)
            EditorialCenterNavItem(
                title = "VERIFY",
                icon = Icons.Filled.QrCodeScanner,
                isSelected = isVerifyActive,
                onClick = { onNavigate(AppScreen.VerifyScanner) },
                testTag = "nav_verify_tab",
                modifier = Modifier.weight(1f)
            )

            // Settings Tab
            EditorialNavItem(
                title = "SETTINGS",
                iconSelected = Icons.Filled.Settings,
                iconUnselected = Icons.Outlined.Settings,
                isSelected = isSettingsActive,
                onClick = { onNavigate(AppScreen.Settings) },
                testTag = "nav_settings_tab",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EditorialNavItem(
    title: String,
    iconSelected: ImageVector,
    iconUnselected: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "NavItemScale"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) EditorialBlack else EditorialGray400,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "NavContentColor"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .springPress(scaleDown = 0.90f, onClick = onClick)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 28.dp),
                onClick = onClick
            )
            .padding(vertical = 6.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isSelected) iconSelected else iconUnselected,
            contentDescription = title,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.8.sp,
            color = contentColor
        )
    }
}

@Composable
private fun EditorialCenterNavItem(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "CenterNavScale"
    )

    val containerBg by animateColorAsState(
        targetValue = if (isSelected) EditorialBlack else EditorialGray50,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "CenterNavBg"
    )

    val iconColor by animateColorAsState(
        targetValue = if (isSelected) PureWhite else EditorialBlack,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "CenterNavIconColor"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .springPress(scaleDown = 0.90f, onClick = onClick)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 28.dp),
                onClick = onClick
            )
            .padding(vertical = 4.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(containerBg)
                .border(1.dp, if (isSelected) EditorialBlack else EditorialGray100, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = if (isSelected) EditorialBlack else EditorialGray400
        )
    }
}
