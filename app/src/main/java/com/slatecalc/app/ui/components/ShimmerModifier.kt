package com.slatecalc.app.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SquircleFabShape

/**
 * Custom smooth shimmer loading modifier using [Brush.linearGradient] with reduced-motion awareness.
 * Replaces generic circular spinners across cards, filter refreshes, media discovery, and validation.
 */
fun Modifier.slateShimmer(enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this

    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        } catch (_: Exception) {
            true
        }
    }

    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightColor = MaterialTheme.colorScheme.surfaceContainerLowest

    if (!animationsEnabled) {
        return@composed this.background(baseColor)
    }

    val transition = rememberInfiniteTransition(label = "slate_shimmer")
    val translateX by transition.animateFloat(
        initialValue = -320f,
        targetValue = 960f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "slate_shimmer_offset",
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(translateX, 0f),
        end = Offset(translateX + 360f, 120f),
    )

    this.background(brush = brush)
}

/**
 * Reusable skeleton card matching [CardContainerShape] and WorkspaceListRow spacing.
 */
@Composable
fun ShimmerListSkeletonCard(modifier: Modifier = Modifier) {
    Surface(
        shape = CardContainerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(SquircleFabShape)
                    .slateShimmer(),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(14.dp)
                        .clip(PillShape)
                        .slateShimmer(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(10.dp)
                        .clip(PillShape)
                        .slateShimmer(),
                )
            }
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .slateShimmer(),
            )
        }
    }
}
