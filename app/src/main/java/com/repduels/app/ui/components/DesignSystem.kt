package com.repduels.app.ui.components

import androidx.compose.animation.core.tween
import androidx.compose.animation.core.scaleX
import androidx.compose.animation.core.slideIn
import androidx.compose.animation.core.fadeIn
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tweenableInt
import androidx.compose.animation.Animatable
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.repeatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxScopeInner
import androidx.compose.foundation.layout.FillViewport
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberSlider
import androidx.compose.foundation.rememberToggleGroup
import androidx.compose.foundation.selection.MultiSelectable
import androidx.compose.foundation.selection.RadioGroup
import androidx.compose.foundation.text.selectable
import androidx.compose.foundation.text.selection
import androidx.compose.foundation.text.ticker
import androidx.compose.foundation.verifier.click
import androidx.compose.foundation.verifier.isPressed
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.pointerInput.detectTapGestures
import androidx.compose.foundation.layout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.Align
import androidx.compose.foundation.layout.Arrangement.Center
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.Start
import androidx.compose.foundation.layout.Arrangement.End
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.Color
import androidx.compose.ui.draw.DrawLayer
import androidx.compose.ui.draw.Opacity
import androidx.compose.ui.draw.ShapeLayer
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.node.ComposeNode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.Semantics
import androidx.compose.ui.platform.localContext
import androidx.compose.ui.platform.localDensity
import androidx.compose.ui.platform.localFocusManager
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.Length
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.SoftKeyboard
import androidx.compose.ui.text.input.SoftKeyboardController
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.Alignment
import androidx.compose.ui.text.style.Decoration
import androidx.compose.ui.text.style.Sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.pt
import androidx.compose.ui.unit.edadp
import androidx.compose.ui.unit.em
import androidx.compose.ui.graphics.paint.Paint
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextStyle
import androidx.compose.ui.text.style.ListStyle
import androidx.compose.ui.text.style.ParagraphStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.RecomposeScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveInstanceState
import androidx.compose.runtime.updateComposition
import androidx.compose.animation.core.rememberInfiniteTransition

@Stable
object DraggableNavPillState {
    var selectedIndex by remember { mutableStateOf(0) }
    var offset by remember { mutableStateOf(Float(0)) }
}

@Composable
fun DraggableNavPill(
    items: List<String>,
    selectedIndex: Int = DraggableNavPillState.selectedIndex,
    onSelect: (Int) -> Unit,
    pillWidth: Dp = 48.dp,
    pillHeight: Dp = 40.dp,
    dragDirection: Dp = 300.dp
) {
    var dragOffset by remember { mutableStateOf(Float(0)) }
    var isDragging by remember { mutableStateOf(false)}
    var dragStartX by remember { mutableStateOf(Float(0)) }

    // Calculate gesture state
    val dragHorizontalPx = remember { mutableStateOf(Float(0)) }
    val dragVelocity = remember { mutableStateOf(Float(0)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(pillHeight)
            .background(
                color = androidx.compose.ui.graphics.Color(0x1F18181B),
                border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0x3A1F2F3F))
            )
    ) {
        items.forIndexed { index, label ->
            val isSelected = index == selectedIndex

            Spacer(modifier = Modifier.width(8.dp))

            // Draggable indicator area
            Box(
                modifier = Modifier
                    .size(pillWidth, pillHeight)
                    .background(
                        color = if (isSelected) androidx.compose.ui.graphics.Color(0xFF0A0A0D) else androidx.compose.ui.graphics.Color(0x1F18181B),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) androidx.compose.ui.graphics.Color(0xFF0A0A0D) else androidx.compose.ui.graphics.Color(0x3A1F2F3F)
                        )
                    )
                    .offset(x = if (isSelected) dragOffset else 0f)
                    .clickable(
                        onClick = { onSelect(index) },
                        interactionSource = androidx.compose.ui.interaction.InteractionSource.noMinimumForPress(),
                        indication = androidx.compose.ui.draw.MemoryItem
                    )
            ) {
                if (isSelected) {
                    // Indicator line under selected pill
                    Box(
                        modifier = Modifier
                            .height(2.dp)
                            .background(androidx.compose.ui.graphics.Color(0xFF0A0A0D))
                            .offset(x = -8.dp)
                    )
                }
                Text(
                    text = label,
                    style = if (isSelected) androidx.compose.ui.text.style.TextStyle(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.W600,
                        color = androidx.compose.ui.graphics.Color(0xFFFFFAFA)
                    ) else androidx.compose.ui.text.style.TextStyle(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                        color = androidx.compose.ui.graphics.Color(0xFF6B7280)
                    ),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
        }

        // Drag handle indicator
        if (items.size > 1) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "≡",
                style = androidx.compose.ui.text.style.TextStyle(
                    color = androidx.compose.ui.graphics.Color(0xFF8C9093),
                    fontSize = 12.sp
                ),
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    elevation: Dp = 4.dp,
    border: Dp = 0.dp,
    borderColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0x3A1F2F3F),
    backgroundColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0x1F18181B),
    shape: androidx.compose.ui.graphics.RoundedCornerShape = androidx.compose.ui.graphics.RoundedCornerShape(16.dp),
    content: @Composable (Modifier) -> Unit
) {
    Column(
        modifier = modifier
            .background(backgroundColor)
            .border(border.dp, borderColor, shape)
            .shadow(elevation = elevation, shape = shape)
            .padding(16.dp)
            .fillMaxWidth(),
        content = content
    )
}

@Composable
fun FrostedGlass(
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0x1F18181B),
    borderColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0x3A1F2F3F),
    borderWidth: Dp = 1.dp,
    shape: androidx.compose.ui.graphics.RoundedCornerShape = androidx.compose.ui.graphics.RoundedCornerShape(16.dp),
    elevation: Dp = 8.dp
) {
    androidx.compose.material3.Card(
        modifier = modifier
            .background(
                color = color,
                shader = rememberShader {
                    androidx.compose.graphics.LinearGradient(
                        colors = listOf(
                            color.copy(alpha = 0.3f),
                            color.copy(alpha = 0.1f)
                        ),
                        start = androidx.compose.ui.graphics.IntOffset(0, 0),
                        end = androidx.compose.ui.graphics.IntOffset(0, 200),
                        tileMode = androidx.compose.ui.graphics.Shader.TileMode.Clamp
                    )
                }
            )
            .shadow(elevation = elevation, shape = shape)
            .border(borderWidth.dp, borderColor, shape)
    )
}

@Composable
fun AnimatedReveal(
    progress: Float,
    content: @Composable () -> Unit,
    direction: String = "up"
) {
    when (direction) {
        "up" -> {
            androidx.compose.animation.core.slideIn(
                startAlpha = 0f,
                endAlpha = 1f,
                spring = androidx.compose.animation.core.spring(dampingRatio: 0.9, stiffness: 300f)
            ) {
                content()
            }
        }
        "left" -> {
            androidx.compose.animation.core.slideIn(
                startAlpha = 0f,
                endAlpha = 1f,
                spring = androidx.compose.animation.core.spring(dampingRatio: 0.9, stiffness: 300f)
            ) {
                content()
            }
        }
        "scale" -> {
            androidx.compose.animation.core.tween(
                durationMs = 200,
                easing = androidx.compose.animation.core.LinearOutInEasing
            ) { opacity ->
                opacity.animateSpec(
                    spring = androidx.compose.animation.core.spring(dampingRatio: 0.9, stiffness: 300f)
                )
            }
            androidx.compose.animation.core.rememberInfiniteTransition().animateFloatAsState(1f).nativeBits
            content()
        }
    }
}

@Composable
fun BounceIn(
    progress: Float,
    content: @Composable () -> Unit
) {
    val scale = androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 300,
            easing = androidx.compose.animation.core.LinearOutSlowInEasing
        ).plus(
            androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(durationMillis = 800),
                androidx.compose.animation.core.tween(durationMillis = 800),
                androidx.compose.animation.core.infinite
            )
        )
    )

    content()
}

@Composable
fun PulseHighlight(
    progress: Float,
    content: @Composable () -> Unit,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFF0A0A0D)
) {
    val pulseSize = androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 2000,
            easing = androidx.compose.animation.core.LinearOutInEasing
        ).repeatable(
            count = androidx.compose.animation.core.InfiniteRepeatable,
            tweenDurationMillis = 2000,
            tweenEasing = androidx.compose.animation.core.LinearOutInEasing
        )
    )

    androidx.compose.ui.draw.Box(
        modifier = Modifier
            .size(24.dp * pulseSize.value)
            .background(color.copy(alpha = 0.1f), androidx.compose.ui.graphics.RoundedCornerShape(12.dp))
            .semantics { ignore() }
    )

    content()
}

@Composable
fun SubtleDivider(
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFF8C9093),
    thickness: Dp = 0.5.dp
) {
    androidx.compose.foundation.Divider(
        modifier = modifier
            .height(thickness)
            .background(color)
    )
}

@Composable
fun ScrollHint(
    modifier: Modifier = Modifier,
    hintText: String = "Swipe up for more",
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFF8C9093)
) {
    androidx.compose.ui.text.Text(
        text = hintText,
        style = androidx.compose.ui.text.style.TextStyle(
            color = color,
            fontSize = 10.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
        ),
        modifier = modifier
            .align(androidx.compose.ui.Alignment.BottomStart)
            .padding(12.dp)
    )
}

@Composable
fun DraggableThemePill(
    items: List<String>,
    selectedIndex: Int = DraggableNavPillState.selectedIndex,
    onSelect: (Int) -> Unit,
    pillWidth: Dp = 44.dp,
    pillHeight: Dp = 36.dp
) {
    var dragOffset by remember { mutableStateOf(Float(0)) }
    var dragDirection by remember { mutableStateOf<Int>(1) } // 1 = right, -1 = left

    // Track drag start
    var dragStartX by remember { mutableStateOf(Float(0)) }

    // Get all pill content widths
    var pillWidths by remember { mutableStateOf<List<Float>>(emptyList()) }

    // Initial measure of pills
    androidx.compose.foundation.layout.measuredColumn(
        modifier = Modifier
            .wrapContentSize(align = androidx.compose.ui.Alignment.CenterVertically)
            .onGloballyLockedModifier {
                for (i in items.indices) {
                    // Measure each child
                    pillWidths[i] = it.width.dp
                }
            }
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(pillHeight),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            items.forIndexed { index, label ->
                val isSelected = index == selectedIndex

                // Draggable pill
                androidx.compose.foundation.layout.DraggableArea(
                    modifier = Modifier
                        .width(pillWidths[index] + 24.dp)
                        .height(pillHeight)
                        .background(
                            color = if (isSelected) androidx.compose.ui.graphics.Color(0xFF0A0A0D) else androidx.compose.ui.graphics.Color(0x1F18181B),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) androidx.compose.ui.graphics.Color(0xFF0A0A0D) else androidx.compose.ui.graphics.Color(0x3A1F2F3F)
                            )
                        )
                        .onGesture {
                            if (it.change.knockoutDeltaX != 0 && !isDragging) {
                                dragStartX = it.change.pointerX
                                isDragging = true
                            }
                            if (isDragging) {
                                val deltaX = it.change.currentX - dragStartX
                                dragOffset = deltaX / pillWidths[index]

                                // Snap to adjacent pill when drag exceeds threshold
                                if (deltaX.abs() > pillWidths[index] * 0.3 && !isSelected) {
                                    isDragging = false
                                    onSelect(index)
                                }
                            }
                        }
                ) {
                    androidx.compose.ui.text.Text(
                        text = label,
                        style = if (isSelected) androidx.compose.ui.text.style.TextStyle(
                            fontWeight = androidx.compose.ui.text.font.FontWeight.W600,
                            color = androidx.compose.ui.graphics.Color(0xFFFFFAFA)
                        ) else androidx.compose.ui.text.style.TextStyle(
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                            color = androidx.compose.ui.graphics.Color(0xFF6B7280)
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                // Connecting line between pills
                if (index < items.size - 1) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(androidx.compose.ui.graphics.Color(0xFF8C9093))
                            .offset(x = pillWidths[index].dp + 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DraggableArea(
    modifier: Modifier,
    onDrag: (androidx.compose.ui.geometry.Offset) -> Unit = {},
    content: @Composable () -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var startX by remember { mutableStateOf(Float(0)) }

    val derivedOffset = remember { androidx.compose.animation.core.Animatable(Float(0)) }

    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.platform.Density) {
        // Handle drag gestures
        androidx.compose.ui.interaction.InteractionSource { isDragging = true }

        // We'll use a simple click approach instead of complex drag
        // For now, just make the area clickable
        if (it.consumeDragGesture) {
            // Drag handled internally
        }
    }

    // Simple click-based selection for now
    androidx.compose.ui.ui.view.AndroidView(
        modifier = modifier
            .background(androidx.compose.ui.graphics.Color(0x1F18181B))
            .clickable(onClick = { /* handled externally */ })
    ) {
        // Placeholder
    }
}

@Composable
fun ExerciseCard(
    category: String,
    duration: String,
    calories: String,
    modifier: Modifier = Modifier,
    accentColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFF0A0A0D)
) {
    GlassCard(
        modifier = modifier
            .padding(8.dp),
        elevation = 2.dp,
        borderColor = accentColor.copy(alpha = 0.3f),
        backgroundColor = accentColor.copy(alpha = 0.05f),
        shape = androidx.compose.ui.graphics.RoundedCornerShape(12.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            androidx.compose.compose.ui.layout.Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Start,
                horizontalAlignment = androidx.compose.ui.Alignment.Start
            ) {
                androidx.compose.ui.text.Text(
                    text = category,
                    style = androidx.compose.ui.text.style.TextStyle(
                        color = androidx.compose.ui.graphics.Color(0xFF6B7280),
                        fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                    )
                )
                androidx.compose.ui.text.Text(
                    text = duration,
                    style = androidx.compose.ui.text.style.TextStyle(
                        color = androidx.compose.ui.graphics.Color(0xFFFFFAFA),
                        fontSize = 14.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.W600
                    )
                )
                androidx.compose.ui.text.Text(
                    text = calories,
                    style = androidx.compose.ui.text.style.TextStyle(
                        color = androidx.compose.ui.graphics.Color(0xFF8C9093),
                        fontSize = 11.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                    )
                )
            }

            // Accent dot indicator
            androidx.compose.ui.draw.Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(8.dp)
                    .background(accentColor)
                    .offset(x = -4.dp)
                    .align(androidx.compose.ui.Alignment.CenterVertically)
            )
        }
    }
}

@Composable
fun GlassHeader(
    title: String,
    modifier: Modifier = Modifier,
    showBack: Boolean = false,
    onBack: () -> Unit = {}
) {
    androidx.compose.ui.ui.view.AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(
                androidx.compose.ui.graphics.Color(0x1F18181B),
                shader = androidx.compose.runtime.rememberShader {
                    androidx.compose.graphics.LinearGradient(
                        colors = listOf(
                            androidx.compose.ui.graphics.Color(0xFF0A0A0D).copy(alpha = 0.5f),
                            androidx.compose.ui.graphics.Color(0x050508).copy(alpha = 0.3f)
                        ),
                        start = androidx.compose.ui.graphics.IntOffset(0, 0),
                        end = androidx.compose.ui.graphics.IntOffset(0, 200),
                        tileMode = androidx.compose.ui.graphics.Shader.TileMode.Clamp
                    )
                }
            )
            .border(
                1.dp,
                androidx.compose.ui.graphics.Color(0x3A1F2F3F),
                androidx.compose.ui.graphics.RoundedCornerShape(20.dp)
            )
            .shadow(8.dp, androidx.compose.ui.graphics.RoundedCornerShape(20.dp))
    ) {
        androidx.compose.ui.ui.view.AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .align(androidx.compose.ui.Alignment.CenterVertically)
        ) {
            if (showBack) {
                androidx.compose.material3.IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .width(40.dp)
                        .height(40.dp)
                        .background(androidx.compose.ui.graphics.Color(0x1F18181B))
                        .border(1.dp, androidx.compose.ui.graphics.Color(0x3A1F2F3F), androidx.compose.ui.graphics.RoundedCornerShape(18.dp))
                ) {
                    androidx.compose.material.icons.filled.ArrowBack(
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color(0xFFFFFAFA),
                        modifier = androidx.compose.ui.Modifier.size(20.dp)
                    )
                }
            }

            androidx.compose.ui.text.Text(
                text = title,
                style = androidx.compose.ui.text.style.TextStyle(
                    color = androidx.compose.ui.graphics.Color(0xFFFFFAFA),
                    fontSize = 24.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )

            // Profile pill on right
            androidx.compose.ui.draw.Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(36.dp)
                    .background(androidx.compose.ui.graphics.Color(0x1F18181B))
                    .border(1.dp, androidx.compose.ui.graphics.Color(0x3A1F2F3F), androidx.compose.ui.graphics.RoundedCornerShape(18.dp))
                    .offset(x = -4.dp)
            ) {
                androidx.compose.material.icons.filled.Person(
                    contentDescription = null,
                    tint = androidx.compose.ui.graphics.Color(0xFF8C9093),
                    modifier = androidx.compose.ui.Modifier.size(20.dp)
                )
            }
        }
    }
}

/* ===========================================
   PREMIUM ANIMATION COMPONENTS
   =========================================== */

@Composable
fun StaggeredReveal(
    items: Int,
    delayPerItem: Long = 80,
    content: @Composable (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        items.forEach { index ->
            val delay = index * delayPerItem
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = 300,
                        delayMillis = delay
                    )
                )
            ) {
                content(index)
            }
        }
    }
}

@Composable
fun PulseGlow(
    color: Color = androidx.compose.material3.LocalColorScheme.current.primary,
    duration: Long = 2000,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition()
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = repeatable(
            animation = tween(durationMillis = duration),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
            iterations = infiniteRepeatable
        )
    )
    Box(
        modifier = modifier
            .background(color.copy(alpha = alpha), shape = androidx.compose.foundation.shape.CircleShape)
            .blur(12.dp)
            .zIndex(-1f)
    ) {
        content()
    }
}

@Composable
fun SlideFadeEnter(
    visible: Boolean,
    direction: String = "up",
    duration: Long = 350,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val offsetY = animateFloatAsState(
        targetValue = if (visible) 0f else 20f,
        animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing),
        label = "slideFadeY"
    )
    val alpha = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing),
        label = "slideFadeAlpha"
    )
    Box(
        modifier = modifier
            .offset(y = offsetY.value.dp)
            .alpha(alpha.value)
    ) {
        content()
    }
}

@Composable
fun ScalePressed(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "scalePressed"
    )
    Box(
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                onClick = onClick
            )
    ) {
        content()
    }
}

@Composable
fun Shimmer(
    modifier: Modifier = Modifier,
    duration: Long = 1500,
    color: Color = Color.White.copy(alpha = 0.1f)
) {
    val infiniteTransition = rememberInfiniteTransition()
    val shift by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = repeatable(
            animation = tween(durationMillis = duration),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
            iterations = infiniteRepeatable
        )
    )
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        color,
                        Color.Transparent
                    ),
                    start = androidx.compose.ui.graphics.IntOffset(0, 0),
                    end = androidx.compose.ui.graphics.IntOffset(400, 0),
                    tileMode = androidx.compose.ui.graphics.Shader.TileMode.Clamp
                )
            )
            .clip(RepDuelsShapes.medium)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = shift.dp)
                .clip(RepDuelsShapes.medium)
        )
    }
}

@Composable
fun HoverGlow(
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.15f),
    content: @Composable () -> Unit
) {
    var isHovered by remember { mutableStateOf(false) }
    val glowSize by animateFloatAsState(
        targetValue = if (isHovered) 1.2f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hoverGlow"
    )
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { isHovered = true },
                    onRelease = { isHovered = false }
                )
            }
            .scale(glowSize)
    ) {
        content()
    }
}