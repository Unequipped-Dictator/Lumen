package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.model.QuickAction
import com.example.ui.theme.LumenTextSecondary
import com.example.ui.theme.LumenWhite

/**
 * Glowing dark frosted squircle quick-action tiles matching 00:06–00:08 in the video,
 * wired to real music player destinations (Search, Library, Liked, Timer, EQ).
 */
@Composable
fun QuickModeDock(
    sleepTimerMinutes: Int?,
    onActionClick: (QuickAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QuickAction.entries.forEach { action ->
            val isHighlighted = action == QuickAction.TIMER && sleepTimerMinutes != null
            val icon: ImageVector = when (action) {
                QuickAction.SEARCH -> Icons.Rounded.Search
                QuickAction.LIBRARY -> Icons.Rounded.LibraryMusic
                QuickAction.LIKED -> Icons.Rounded.Favorite
                QuickAction.TIMER -> Icons.Rounded.Schedule
                QuickAction.EQ -> Icons.Rounded.Tune
            }
            val squircleShape = RoundedCornerShape(18.dp)

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(56.dp)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        action.accent.copy(alpha = if (isHighlighted) 0.56f else 0.28f),
                                        Color.Transparent
                                    ),
                                    radius = size.maxDimension * 0.95f
                                ),
                                radius = size.maxDimension * 0.95f
                            )
                        }
                        .clip(squircleShape)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    action.accent.copy(alpha = if (isHighlighted) 0.44f else 0.24f),
                                    Color(0xD910131D)
                                )
                            )
                        )
                        .border(
                            width = if (isHighlighted) 1.2.dp else 0.9.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isHighlighted) 0.48f else 0.22f),
                                    action.accent.copy(alpha = if (isHighlighted) 0.45f else 0.20f)
                                )
                            ),
                            shape = squircleShape
                        )
                        .testTag("quick_action_${action.name.lowercase()}")
                        .clickable { onActionClick(action) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(action.labelRes),
                        tint = if (isHighlighted) LumenWhite else LumenWhite.copy(alpha = 0.88f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (action == QuickAction.TIMER && sleepTimerMinutes != null) {
                        "${sleepTimerMinutes}m"
                    } else {
                        stringResource(action.labelRes)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isHighlighted) LumenWhite else LumenTextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
