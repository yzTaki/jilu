package com.yztaki.jilu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.ui.theme.AccentAmber
import com.yztaki.jilu.ui.theme.AccentEmerald
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tactile iOS-like physical spring press scale modifier with subtle haptic feedback.
 * Uses graphicsLayer so zero layout/measure work happens during 120Hz animations.
 */
fun Modifier.springClickable(
    pressedScale: Float = 0.965f,
    enableHaptic: Boolean = true,
    showIndication: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 520f
        ),
        label = "springPressScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = if (showIndication) LocalIndication.current else null,
            onClick = {
                if (enableHaptic) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

/**
 * Subscription row with damped rubber-band left-swipe revealing "编辑" and "暂停/恢复" quick actions.
 */
@Composable
fun SwipeableSubscriptionGroupRow(
    subscription: Subscription,
    subtitle: String,
    settings: AppSettings,
    isRevealed: Boolean,
    onRevealChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onEdit: (Subscription) -> Unit,
    onTogglePauseResume: (Subscription) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val revealWidthDp = 148.dp
    val revealWidthPx = remember(density) { with(density) { revealWidthDp.toPx() } }
    val offsetX = remember { Animatable(0f) }

    val snapSpring = remember {
        spring<Float>(
            dampingRatio = 0.74f,
            stiffness = 460f
        )
    }

    LaunchedEffect(isRevealed, revealWidthPx) {
        val target = if (isRevealed) -revealWidthPx else 0f
        if (abs(offsetX.value - target) > 0.5f) {
            offsetX.animateTo(target, snapSpring)
        }
    }

    val revealProgress = (-offsetX.value / revealWidthPx).coerceIn(0f, 1.15f)
    val isActive = subscription.status == SubscriptionStatus.ACTIVE

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Background quick-action buttons revealed on left swipe
        if (offsetX.value < -1f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(revealWidthDp)
                    .fillMaxHeight()
                    .padding(end = 10.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SwipeActionPillButton(
                    icon = Icons.Rounded.Edit,
                    label = "编辑",
                    backgroundColor = MaterialTheme.colorScheme.primary,
                    revealProgress = revealProgress,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            offsetX.animateTo(0f, snapSpring)
                            onRevealChange(false)
                            onEdit(subscription)
                        }
                    }
                )

                SwipeActionPillButton(
                    icon = if (isActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    label = if (isActive) "暂停" else "恢复",
                    backgroundColor = if (isActive) AccentAmber else AccentEmerald,
                    revealProgress = revealProgress,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            offsetX.animateTo(0f, snapSpring)
                            onRevealChange(false)
                            onTogglePauseResume(subscription)
                        }
                    }
                )
            }
        }

        // Foreground sliding row with rubber-band resistance
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(containerColor)
                .pointerInput(subscription.id, revealWidthPx) {
                    var crossedThreshold = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            crossedThreshold = offsetX.value <= -revealWidthPx * 0.45f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val current = offsetX.value
                            val delta = when {
                                // Rubber-band resistance when pulling right past 0
                                current + dragAmount > 0f -> dragAmount * 0.18f
                                // Rubber-band resistance when pulling left past revealWidthPx
                                current + dragAmount < -revealWidthPx -> dragAmount * 0.24f
                                else -> dragAmount
                            }
                            val next = (current + delta).coerceIn(-revealWidthPx * 1.28f, revealWidthPx * 0.16f)
                            val nowCrossed = next <= -revealWidthPx * 0.45f
                            if (nowCrossed != crossedThreshold) {
                                crossedThreshold = nowCrossed
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            scope.launch {
                                offsetX.snapTo(next)
                            }
                        },
                        onDragEnd = {
                            val shouldOpen = offsetX.value <= -revealWidthPx * 0.38f
                            onRevealChange(shouldOpen)
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = if (shouldOpen) -revealWidthPx else 0f,
                                    animationSpec = snapSpring
                                )
                            }
                        },
                        onDragCancel = {
                            val target = if (isRevealed) -revealWidthPx else 0f
                            scope.launch {
                                offsetX.animateTo(target, snapSpring)
                            }
                        }
                    )
                }
        ) {
            SubscriptionGroupRow(
                subscription = subscription,
                subtitle = subtitle,
                settings = settings,
                onClick = {
                    if (isRevealed || offsetX.value < -8f) {
                        scope.launch {
                            offsetX.animateTo(0f, snapSpring)
                            onRevealChange(false)
                        }
                    } else {
                        onClick()
                    }
                }
            )
        }
    }
}

@Composable
private fun SwipeActionPillButton(
    icon: ImageVector,
    label: String,
    backgroundColor: Color,
    revealProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val popScale = (0.72f + 0.28f * revealProgress.coerceIn(0f, 1f))
    val alpha = revealProgress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
                this.alpha = alpha
            }
            .clip(RoundedCornerShape(15.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
