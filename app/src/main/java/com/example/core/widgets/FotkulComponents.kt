package com.example.core.widgets

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom Canvas logo: camera body with a refrigerator door silhouette inside the lens.
 */
@Composable
fun FotkulLogo(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    foregroundColor: Color = MaterialTheme.colorScheme.onPrimary,
    accentColor: Color = MaterialTheme.colorScheme.secondary
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Logo Fotkul" }
    ) {
        val w = this.size.width
        val h = this.size.height

        // Rounded badge background
        drawRoundRect(
            color = containerColor,
            topLeft = Offset.Zero,
            size = this.size,
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
        )

        // Camera top viewfinder hump
        val humpPath = Path().apply {
            moveTo(w * 0.34f, h * 0.28f)
            lineTo(w * 0.40f, h * 0.20f)
            lineTo(w * 0.60f, h * 0.20f)
            lineTo(w * 0.66f, h * 0.28f)
            close()
        }
        drawPath(humpPath, color = foregroundColor)

        // Shutter button on top right
        drawRoundRect(
            color = foregroundColor,
            topLeft = Offset(w * 0.68f, h * 0.22f),
            size = Size(w * 0.11f, h * 0.05f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )

        // Camera main body
        drawRoundRect(
            color = foregroundColor,
            topLeft = Offset(w * 0.15f, h * 0.27f),
            size = Size(w * 0.70f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.10f, h * 0.10f)
        )

        // Orange indicator dot
        drawCircle(
            color = accentColor,
            radius = w * 0.042f,
            center = Offset(w * 0.75f, h * 0.37f)
        )

        // Lens ring cutout
        drawCircle(
            color = containerColor,
            radius = w * 0.21f,
            center = Offset(w * 0.50f, h * 0.54f)
        )
        drawCircle(
            color = foregroundColor,
            radius = w * 0.175f,
            center = Offset(w * 0.50f, h * 0.54f),
            style = Stroke(width = w * 0.035f)
        )

        // Refrigerator silhouette inside the lens
        val fridgeLeft = w * 0.43f
        val fridgeTop = h * 0.415f
        val fridgeW = w * 0.14f
        val fridgeH = h * 0.25f
        drawRoundRect(
            color = foregroundColor,
            topLeft = Offset(fridgeLeft, fridgeTop),
            size = Size(fridgeW, fridgeH),
            cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
        )
        // Freezer divider line
        drawLine(
            color = containerColor,
            start = Offset(fridgeLeft, fridgeTop + fridgeH * 0.34f),
            end = Offset(fridgeLeft + fridgeW, fridgeTop + fridgeH * 0.34f),
            strokeWidth = w * 0.018f
        )
        // Fridge handles
        drawLine(
            color = containerColor,
            start = Offset(fridgeLeft + fridgeW * 0.78f, fridgeTop + fridgeH * 0.12f),
            end = Offset(fridgeLeft + fridgeW * 0.78f, fridgeTop + fridgeH * 0.26f),
            strokeWidth = w * 0.018f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = containerColor,
            start = Offset(fridgeLeft + fridgeW * 0.78f, fridgeTop + fridgeH * 0.44f),
            end = Offset(fridgeLeft + fridgeW * 0.78f, fridgeTop + fridgeH * 0.65f),
            strokeWidth = w * 0.018f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun QuotaChip(
    used: Int,
    limit: Int,
    isPremium: Boolean,
    modifier: Modifier = Modifier
) {
    val label = if (isPremium) {
        "Premium • Resep tanpa batas"
    } else {
        val remaining = (limit - used).coerceAtLeast(0)
        "$remaining dari $limit pencarian hari ini"
    }
    Surface(
        modifier = modifier.testTag("quota_chip"),
        shape = RoundedCornerShape(28.dp),
        color = if (isPremium) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (isPremium) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isPremium) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
    }
}

@Composable
fun FotkulEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun FotkulErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = "Terjadi kendala",
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("retry_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Coba lagi")
        }
    }
}

@Composable
fun ShimmerRecipeCardSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate - 300f, 0f),
        end = Offset(translate, 200f)
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(20.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(brush)
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(90.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(brush)
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(brush)
            )
        }
    }
}

/**
 * Non-intrusive ad banner displayed only for free-tier users.
 */
@Composable
fun FreeTierAdBanner(
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onUpgradeClick,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("free_tier_ad_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Iklan • Paket Hemat Bahan Dapur",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Upgrade Fotkul Premium untuk hilangkan iklan & buka Menu Mingguan!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = "Info",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
