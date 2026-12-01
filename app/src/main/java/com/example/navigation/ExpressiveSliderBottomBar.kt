package com.example.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

data class SliderNavItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

/**
 * Material 3 Expressive floating slider-style bottom navigation bar.
 * Features a bouncy spring-animated sliding capsule thumb isolated in its own placement layer
 * so zero tab items recompose during the slide animation (smooth 60/120fps on all devices).
 */
@Composable
fun ExpressiveSliderBottomBar(
    items: List<SliderNavItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val count = items.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val latestOnSelect by rememberUpdatedState(onSelectIndex)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember {
        mutableFloatStateOf(if (count <= 1) 0f else safeIndex.toFloat() / (count - 1))
    }
    var lastHapticIndex by remember { mutableIntStateOf(safeIndex) }

    LaunchedEffect(safeIndex, count, isDragging) {
        if (!isDragging) {
            dragFraction = if (count <= 1) 0f else safeIndex.toFloat() / (count - 1)
            lastHapticIndex = safeIndex
        }
    }

    val activeIndex = if (isDragging) {
        (dragFraction * (count - 1)).roundToInt().coerceIn(0, (count - 1).coerceAtLeast(0))
    } else {
        safeIndex
    }

    val targetVisualIndex = if (isDragging) {
        dragFraction * (count - 1)
    } else {
        safeIndex.toFloat()
    }

    val animatedVisualIndexState = animateFloatAsState(
        targetValue = targetVisualIndex,
        animationSpec = if (isDragging) {
            spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessHigh)
        } else {
            spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "slider_thumb_index"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .height(68.dp)
                .testTag("expressive_slider_bottom_bar")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
                    .pointerInput(count, isRtl) {
                        if (items.isEmpty()) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val raw = (offset.x / w).coerceIn(0f, 1f)
                                val visualRatio = if (isRtl) 1f - raw else raw
                                dragFraction = visualRatio
                                lastHapticIndex = (visualRatio * (count - 1))
                                    .roundToInt()
                                    .coerceIn(0, count - 1)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val raw = (change.position.x / w).coerceIn(0f, 1f)
                                val visualRatio = if (isRtl) 1f - raw else raw
                                dragFraction = visualRatio
                                val hoveredIdx = (visualRatio * (count - 1))
                                    .roundToInt()
                                    .coerceIn(0, count - 1)
                                if (hoveredIdx != lastHapticIndex) {
                                    lastHapticIndex = hoveredIdx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                val finalIdx = (dragFraction * (count - 1))
                                    .roundToInt()
                                    .coerceIn(0, count - 1)
                                isDragging = false
                                latestOnSelect(finalIdx)
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    }
            ) {
                val slotWidth = maxWidth / count
                val slotWidthPx = with(density) { slotWidth.toPx() }

                // Isolated leaf thumb: ONLY placement lambda reads animatedVisualIndexState.value,
                // eliminating per-frame recomposition of the nav bar and its 5 destination tabs.
                SliderPillThumb(
                    animatedIndex = animatedVisualIndexState,
                    slotWidth = slotWidth,
                    slotWidthPx = slotWidthPx,
                    isDragging = isDragging
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        SliderNavSegment(
                            item = item,
                            selected = index == activeIndex,
                            onClick = {
                                if (index != safeIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnSelect(index)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderPillThumb(
    animatedIndex: State<Float>,
    slotWidth: Dp,
    slotWidthPx: Float,
    isDragging: Boolean
) {
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "slider_thumb_drag_scale"
    )
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        tonalElevation = 4.dp,
        modifier = Modifier
            .offset {
                IntOffset((slotWidthPx * animatedIndex.value).roundToInt(), 0)
            }
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
            }
            .width(slotWidth)
            .fillMaxHeight()
    ) {}
}

@Composable
private fun SliderNavSegment(
    item: SliderNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 160),
        label = "slider_item_color"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 0.94f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slider_item_scale"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(item.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = item.label,
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
