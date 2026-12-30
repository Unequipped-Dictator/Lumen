package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.LumenTab
import com.example.ui.theme.LumenCobaltBright
import com.example.ui.theme.LumenTextSecondary
import com.example.ui.theme.LumenWhite
import kotlin.math.hypot

/**
 * Floating translucent frosted glass pill navigation dock matching 00:00–00:02 in the video,
 * featuring the signature halftone dotted ambient spotlight sliding behind the active icon.
 */
@Composable
fun GlassPillDock(
    activeTab: LumenTab,
    onSelectTab: (LumenTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = LumenTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val pillShape = RoundedCornerShape(36.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(68.dp)
                .clip(pillShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB8212638),
                            Color(0xA6131622)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.09f),
                            Color.White.copy(alpha = 0.22f)
                        )
                    ),
                    shape = pillShape
                )
        ) {
            val slotWidth = maxWidth / tabs.size
            val spotlightCenterX by animateDpAsState(
                targetValue = slotWidth * selectedIndex + slotWidth / 2,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dock_spotlight_x"
            )

            // Signature halftone dot matrix + ambient glow spotlight behind active icon
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerPx = spotlightCenterX.toPx()
                val centerY = size.height / 2f
                val glowRadius = size.height * 0.92f

                // Soft glowing halo wash
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LumenCobaltBright.copy(alpha = 0.62f),
                            Color(0xFF3E7BFF).copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(centerPx, centerY),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(centerPx, centerY)
                )

                // Halftone dot grid clipped by radial intensity around active slot
                val spacing = 8.dp.toPx()
                val maxDotRadius = 2.0.dp.toPx()
                val affectRadius = slotWidth.toPx() * 0.78f
                val startX = (centerPx - affectRadius).coerceAtLeast(6.dp.toPx())
                val endX = (centerPx + affectRadius).coerceAtMost(size.width - 6.dp.toPx())

                var x = (startX / spacing).toInt() * spacing
                while (x <= endX) {
                    var y = spacing * 0.6f
                    while (y < size.height - spacing * 0.4f) {
                        val dist = hypot(x - centerPx, y - centerY)
                        if (dist < affectRadius) {
                            val strength = (1f - dist / affectRadius)
                            val dotR = maxDotRadius * (0.28f + 0.72f * strength)
                            drawCircle(
                                color = Color(0xFFDCE7FF).copy(alpha = strength * strength * 0.85f),
                                radius = dotR,
                                center = Offset(x, y)
                            )
                        }
                        y += spacing
                    }
                    x += spacing
                }

                // Crisp top inner specular highlight line
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.14f, 1.5f),
                    end = Offset(size.width * 0.86f, 1.5f),
                    strokeWidth = 1.5f
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == activeTab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) LumenWhite else LumenTextSecondary.copy(alpha = 0.88f),
                        label = "dock_icon_tint"
                    )
                    val icon: ImageVector = when (tab) {
                        LumenTab.HOME -> Icons.Rounded.Home
                        LumenTab.SEARCH -> Icons.Rounded.Search
                        LumenTab.LIBRARY -> Icons.Rounded.GridView
                        LumenTab.STUDIO -> Icons.Rounded.Tune
                    }
                    val interaction = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .semantics { selected = isSelected }
                            .testTag("dock_tab_${tab.name.lowercase()}")
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = false, radius = 30.dp, color = Color.White),
                                role = Role.Tab,
                                onClick = { onSelectTab(tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = tint,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
            }
        }
    }
}
