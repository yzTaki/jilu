package com.yztaki.jilu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.IconPreset
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.domain.SubscriptionCalculator
import java.time.LocalDate

@Composable
fun MinimalCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    showBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .let {
                if (onClick != null) {
                    it.springClickable(
                        pressedScale = 0.975f,
                        showIndication = true,
                        onClick = onClick
                    )
                } else {
                    it
                }
            },
        shape = shape,
        color = containerColor,
        border = if (showBorder) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Circular subscription avatar supporting:
 * 1) Custom photo/logo picked from phone gallery (encoded in Base64)
 * 2) Built-in crisp presets (e.g. white circle + sky-blue gradient cloud for iCloud, music, game, AI, etc.)
 * 3) Solid brand-colored circle with clean white monogram letter (e.g. "V" for VPN)
 */
@Composable
fun SubscriptionAvatar(
    subscription: Subscription,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    dimmed: Boolean = false,
    ringBorderColor: Color? = null
) {
    val decodedBitmap = remember(subscription.customIconBase64) {
        IconImageCodec.decodeBase64ToImageBitmap(subscription.customIconBase64)
    }

    val baseModifier = modifier
        .size(size)
        .let {
            if (ringBorderColor != null) {
                it.border(2.dp, ringBorderColor, CircleShape)
            } else it
        }
        .clip(CircleShape)
        .let { if (dimmed) it.alpha(0.5f) else it }

    if (decodedBitmap != null) {
        Image(
            bitmap = decodedBitmap,
            contentDescription = subscription.name,
            contentScale = ContentScale.Crop,
            modifier = baseModifier
                .border(0.5.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
        )
        return
    }

    PresetOrMonogramAvatar(
        label = subscription.badgeLabel,
        colorHex = subscription.brandColorHex,
        preset = subscription.iconPreset,
        size = size,
        modifier = baseModifier
    )
}

@Composable
fun PresetOrMonogramAvatar(
    label: String,
    colorHex: Long,
    preset: IconPreset,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val brandColor = Color(colorHex)

    if (preset == IconPreset.ICLOUD) {
        // White circular container with soft 3D-like sky-blue gradient cloud matching reference screenshot
        Box(
            modifier = modifier
                .background(Color.White, CircleShape)
                .border(0.5.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size * 0.68f)) {
                val w = this.size.width
                val h = this.size.height
                val cloudBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF8CD5FF),
                        Color(0xFF429BFF)
                    )
                )
                val path = Path().apply {
                    val bottom = h * 0.78f
                    val left = w * 0.10f
                    val right = w * 0.92f
                    moveTo(w * 0.25f, bottom)
                    lineTo(w * 0.76f, bottom)
                    cubicTo(right, bottom, right, h * 0.46f, w * 0.77f, h * 0.45f)
                    cubicTo(w * 0.74f, h * 0.20f, w * 0.42f, h * 0.18f, w * 0.36f, h * 0.39f)
                    cubicTo(left, h * 0.38f, left, bottom, w * 0.25f, bottom)
                    close()
                }
                drawPath(path = path, brush = cloudBrush, style = Fill)
            }
        }
        return
    }

    val presetIcon: ImageVector? = when (preset) {
        IconPreset.MONOGRAM -> null
        IconPreset.ICLOUD -> Icons.Rounded.Cloud
        IconPreset.MUSIC -> Icons.Rounded.MusicNote
        IconPreset.GAME -> Icons.Rounded.SportsEsports
        IconPreset.AI -> Icons.Rounded.AutoAwesome
        IconPreset.VIDEO -> Icons.Rounded.PlayArrow
        IconPreset.GLOBE -> Icons.Rounded.Language
        IconPreset.TELECOM -> Icons.Rounded.CellTower
        IconPreset.SHOPPING -> Icons.Rounded.ShoppingBag
        IconPreset.PRODUCTIVITY -> Icons.Rounded.Description
    }

    Box(
        modifier = modifier.background(brandColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (presetIcon != null) {
            Icon(
                imageVector = presetIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
        } else {
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (label.length >= 2) (size.value * 0.34f).sp else (size.value * 0.44f).sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BrandAvatar(
    label: String,
    colorHex: Long,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 22.dp,
    dimmed: Boolean = false
) {
    val shape = if (cornerRadius >= size / 2) CircleShape else RoundedCornerShape(cornerRadius)
    PresetOrMonogramAvatar(
        label = label,
        colorHex = colorHex,
        preset = IconPreset.MONOGRAM,
        size = size,
        modifier = modifier
            .size(size)
            .clip(shape)
            .let { if (dimmed) it.alpha(0.5f) else it }
    )
}

/**
 * Clean subscription row matching Screenshot 1 & 2 inside grouped white cards.
 */
@Composable
fun SubscriptionGroupRow(
    subscription: Subscription,
    subtitle: String,
    settings: AppSettings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = subscription.status == SubscriptionStatus.ACTIVE
    val monthlyEquiv = SubscriptionCalculator.monthlyNormalizedAmount(subscription, settings)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SubscriptionAvatar(
            subscription = subscription,
            size = 42.dp,
            dimmed = !isActive
        )
        Spacer(Modifier.width(13.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = subscription.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = SubscriptionCalculator.formatMoney(
                    subscription.amount,
                    subscription.currency
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val cycleText = if (subscription.currency != settings.baseCurrency) {
                    "≈${SubscriptionCalculator.formatMoney(monthlyEquiv, settings.baseCurrency, compact = true)}/月 · ${subscription.cycle.subscriptionLabel}"
                } else {
                    subscription.cycle.subscriptionLabel
                }
                Text(
                    text = cycleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (subscription.autoRenew && isActive) {
                    Icon(
                        imageVector = Icons.Rounded.SyncAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FrostedCircleButton(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .springClickable(pressedScale = 0.90f, onClick = onClick)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Top-right frosted capsule on "即将到来" showing circular progress ring (e.g. 5/6) + Profile/Settings icon.
 */
@Composable
fun FrostedProgressProfilePill(
    paidCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetProgress = if (totalCount > 0) {
        (paidCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 200f),
        label = "monthPaidRingProgress"
    )

    Row(
        modifier = modifier
            .height(40.dp)
            .springClickable(pressedScale = 0.93f, onClick = onClick)
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
            .padding(start = 5.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(30.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 2.4.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = Color.White.copy(alpha = 0.28f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                if (animatedProgress > 0.005f) {
                    drawArc(
                        color = Color.White,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                text = "$paidCount/$totalCount",
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = "设置与更新",
            tint = Color.White,
            modifier = Modifier.size(21.dp)
        )
    }
}

enum class MainCapsuleTab(val label: String) {
    UPCOMING("即将到来"),
    SUBSCRIPTIONS("订阅")
}

/**
 * Floating frosted glass dual-capsule bottom tab bar with physical spring sliding indicator pill.
 */
@Composable
fun FloatingCapsuleTabBar(
    selectedTab: MainCapsuleTab,
    onSelectTab: (MainCapsuleTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val capsuleBg = if (isDark) {
        Color(0xFF1F2430).copy(alpha = 0.94f)
    } else {
        Color(0xFFFAFAFC).copy(alpha = 0.95f)
    }
    val selectedPillBg = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color(0xFFE5E5EC).copy(alpha = 0.92f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.07f)
    }

    val tabWidth = 98.dp
    val tabGap = 4.dp
    val pillHeight = 52.dp

    val indicatorOffsetX by animateDpAsState(
        targetValue = if (selectedTab == MainCapsuleTab.UPCOMING) 0.dp else tabWidth + tabGap,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 440f
        ),
        label = "capsulePillSlide"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = capsuleBg,
        shadowElevation = 12.dp,
        border = BorderStroke(0.8.dp, borderColor)
    ) {
        Box(modifier = Modifier.padding(5.dp)) {
            // Physical sliding capsule background pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffsetX)
                    .width(tabWidth)
                    .height(pillHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(selectedPillBg)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(tabGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainCapsuleTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        },
                        animationSpec = spring(stiffness = 500f),
                        label = "tabColor_${tab.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 0.95f,
                        animationSpec = spring(
                            dampingRatio = 0.56f,
                            stiffness = 480f
                        ),
                        label = "tabIconPop_${tab.name}"
                    )

                    Column(
                        modifier = Modifier
                            .width(tabWidth)
                            .height(pillHeight)
                            .clip(RoundedCornerShape(999.dp))
                            .springClickable(
                                pressedScale = 0.92f,
                                onClick = { onSelectTab(tab) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                    ) {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                        ) {
                            when (tab) {
                                MainCapsuleTab.UPCOMING -> OverlappingCirclesTabIcon(
                                    color = contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                MainCapsuleTab.SUBSCRIPTIONS -> FourDotsGridTabIcon(
                                    color = contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlappingCirclesTabIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.34f
        val cy = size.height * 0.52f
        val leftCx = size.width * 0.40f
        val rightCx = size.width * 0.64f
        // Right trailing crescent circle
        drawCircle(
            color = color.copy(alpha = 0.45f),
            radius = r * 0.92f,
            center = Offset(rightCx, cy)
        )
        // Main foreground circle
        drawCircle(
            color = color,
            radius = r,
            center = Offset(leftCx, cy)
        )
    }
}

@Composable
private fun FourDotsGridTabIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.17f
        val offset1 = size.minDimension * 0.31f
        val offset2 = size.minDimension * 0.69f
        drawCircle(color = color, radius = r, center = Offset(offset1, offset1))
        drawCircle(color = color, radius = r, center = Offset(offset2, offset1))
        drawCircle(color = color, radius = r, center = Offset(offset1, offset2))
        drawCircle(color = color, radius = r, center = Offset(offset2, offset2))
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

fun SubscriptionCategory.iconVector(): ImageVector = when (this) {
    SubscriptionCategory.ENTERTAINMENT -> Icons.Rounded.Movie
    SubscriptionCategory.AI_TOOLS -> Icons.Rounded.AutoAwesome
    SubscriptionCategory.CLOUD -> Icons.Rounded.Cloud
    SubscriptionCategory.PRODUCTIVITY -> Icons.Rounded.Work
    SubscriptionCategory.GAMING -> Icons.Rounded.SportsEsports
    SubscriptionCategory.READING -> Icons.AutoMirrored.Rounded.MenuBook
    SubscriptionCategory.LIFESTYLE -> Icons.Rounded.ShoppingBag
    SubscriptionCategory.OTHER -> Icons.Rounded.Category
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    MinimalCard(
        modifier = modifier,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

/**
 * Helper to format renewal subtitle for any subscription row.
 */
fun formatSubscriptionRowSubtitle(subscription: Subscription, today: LocalDate): String {
    return when (subscription.status) {
        SubscriptionStatus.ACTIVE -> {
            val next = SubscriptionCalculator.nextBillingDate(subscription, today)
            SubscriptionCalculator.formatRenewalSubtitle(next, today)
        }
        SubscriptionStatus.PAUSED -> "已暂停 · 不计入扣费"
        SubscriptionStatus.CANCELLED -> "已取消"
    }
}
