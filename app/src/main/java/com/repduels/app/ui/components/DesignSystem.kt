package com.repduels.app.ui.components

import androidx.animation.core.tween
import androidx.compose.animation.AlphaKt tween
import androidx.compose.animation.core.scaleX
import androidx.compose.animation.core.slideIn
import androidx.compose.animation.core.fadeIn
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tweenableInt
import androidx.compose.foundation.Background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxScopeInner
import androidx.compose.foundation.layout.Arrangement.End
import androidx.compose.foundation.layout.Arrangement.Start
import androidx.compose.foundation.layout.FillViewport
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxScopeInner
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.inset
import androidx.compose.foundation.layout.insets
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.parallelColumn
import androidx.compose.foundation.layout.parallelRow
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.layoutAlign
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.RecomposeScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveInstanceState
import androidx.compose.runtime.updateComposition
import androidx.compose.ui.Alignment
import androidx.compose.api.Stable
import androidx.compose.draw.BoxShape
import androidx.compose.draw.DrawingScope
import androidx.compose.draw.Matrix
import androidx.compose.draw.Path
import androidx.compose.draw.PathBuilder
import androidx.compose.draw.VectorPainter
import androidx.compose.ui.Modifier
import androidx.compose.ui.LayoutId
import androidx.compose.ui.draw.ContentColor
import androidx.compose.draw.painterColor
import androidx.compose.graphics.Color
import androidx.compose.graphics.Brush
import androidx.compose.graphics.CompositeOperation
import androidx.compose.graphics.BlendMode
import androidx.compose.graphics.GradientBrush
import androidx.compose.graphics.LinearGradient
import androidx.compose.graphics.RadialGradient
import androidx.compose.graphics.Shader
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
import androidx.compose.ui.platform.TextLayoutResult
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
import androidx.compose.ui.text.style.TextStyle
import androidx.compose.ui.text.style.ListStyle
import androidx.compose.ui.text.style.ParagraphStyle
import androidx.compose.foundation.layout.sp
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
                color = RepDuelsColors.FrostSurface,
                border = BorderStroke(1.dp, RepDuelsColors.FrostBorder)
            )
    ) {
        items.forIndexed { index, label ->
            val isSelected = index == selectedIndex
            val pillClickable = remember { ClickableKnowledgeable() }

            Spacer(modifier = Modifier.width(8.dp))

            // Draggable indicator area
            Box(
                modifier = Modifier
                    .size(pillWidth, pillHeight)
                    .background(
                        color = if (isSelected) RepDuelsColors.Obsidian else RepDuelsColors.FrostBackground,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) RepDuelsColors.Obsidian else RepDuelsColors.FrostBorder
                        )
                    )
                    .offset(x = if (isSelected) dragOffset else 0f)
                    .clickable(
                        onClick = { onSelect(index) },
                        interactionSource = remember { InteractionSource },
                        indication = rememberUiKitDraggable(
                            direction = if (index == 0) DrawerDirection.Start else DrawerDirection.End
                        )
                    )
            ) {
                if (isSelected) {
                    // Indicator line under selected pill
                    Box(
                        modifier = Modifier
                            .height(2.dp)
                            .background(RepDuelsColors.Obsidian)
                            .offset(x = -8.dp)
                    )
                }
                Text(
                    text = label,
                    style = if (isSelected) TextStyle(
                        fontWeight = FontWeight.W600,
                        color = RepDuelsColors.Snow
                    ) else TextStyle(
                        fontWeight = FontWeight.Normal,
                        color = RepDuelsColors.Slate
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
                style = TextStyle(
                    color = RepDuelsColors.Grey,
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
    borderColor: Color = RepDuelsColors.FrostBorder,
    backgroundColor: Color = RepDuelsColors.FrostBackground,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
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
    color: Color = RepDuelsColors.FrostBackground,
    borderColor: Color = RepDuelsColors.FrostBorder,
    borderWidth: Dp = 1.dp,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    elevation: Dp = 8.dp
) {
    Card(
        modifier = modifier
            .background(
                color = color,
                shader = rememberShader {
                    LinearGradient(
                        colors = listOf(
                            color.copy(alpha = 0.3f),
                            color.copy(alpha = 0.1f)
                        ),
                        start = androidx.compose.ui.graphics.IntOffset(0, 0),
                        end = androidx.compose.ui.graphics.IntOffset(0, 200),
                        tileMode = Shader.TileMode.Clamp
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
            SlideInHorizontal(
                startAlpha = 0f,
                endAlpha = 1f,
                spring = spring(dampingRatio: 0.9, stiffness: 300f)
            ) {
                content()
            }
        }
        "left" -> {
            SlideInVertical(
                startAlpha = 0f,
                endAlpha = 1f,
                spring = spring(dampingRatio: 0.9, stiffness: 300f)
            ) {
                content()
            }
        }
        "scale" -> {
            TweenSpec(
                durationMs = 200,
                easing = LinearOutInEasing
            ) { opacity ->
                opacity.animateSpec(
                    spring = spring(dampingRatio: 0.9, stiffness: 300f)
                )
            }
            rememberInfiniteTransition().animateFloatAsState(1f).nativeBits
            content()
        }
    }
}

@Composable
fun BounceIn(
    progress: Float,
    content: @Composable () -> Unit
) {
    val scale = animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(
            durationMillis = 300,
            easing = LinearOutSlowInEasing
        ).plus(
            infiniteRepeatable(
                tween(durationMillis = 800),
                tween(durationMillis = 800),
                infiniteRepeatable(tween(durationMillis = 800), tween(durationMillis = 800), infinite)
            )
        )
    )

    //scale.animateTo(1f, tween(300, easing = LinearOutSlowInEasing))
    content()
}

@Composable
fun PulseHighlight(
    progress: Float,
    content: @Composable () -> Unit,
    color: Color = RepDuelsColors.Obsidian
) {
    val pulseSize = animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(
            durationMillis = 2000,
            easing = LinearOutInEasing
        ).repeatable(
            count = InfiniteRepeatable,
            tweenDurationMillis = 2000,
            tweenEasing = LinearOutInEasing
        )
    )

    Box(
        modifier = Modifier
            .size(24.dp * pulseSize.value)
            .background(color.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .semantics { ignore() }
    )

    content()
}

@Composable
fun SubtleDivider(
    modifier: Modifier = Modifier,
    color: Color = RepDuelsColors.Grey,
    thickness: Dp = 0.5.dp
) {
    Divider(
        modifier = modifier
            .height(thickness)
            .background(color)
    )
}

@Composable
fun ScrollHint(
    modifier: Modifier = Modifier,
    hintText: String = "Swipe up for more",
    color: Color = RepDuelsColors.Grey
) {
    Text(
        text = hintText,
        style = TextStyle(
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Normal
        ),
        modifier = modifier
            .align(Alignment.BottomStart)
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
    var pillWidths by remember { mutableStateOf(List(items.size) { 0f }) }

    // Initial measure of pills
    measuredColumn(
        modifier = Modifier
            .wrapContentSize(align = Alignment.CenterVertically)
            .onGloballyLockedModifier {
                for (i in items.indices) {
                    // Measure each child
                    pillWidths[i] = it.width.dp
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(pillHeight),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forIndexed { index, label ->
                val isSelected = index == selectedIndex

                // Draggable pill
                DraggableArea(
                    modifier = Modifier
                        .width(pillWidths[index] + 24.dp)
                        .height(pillHeight)
                        .background(
                            color = if (isSelected) RepDuelsColors.Obsidian else RepDuelsColors.FrostBackground,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) RepDuelsColors.Obsidian else RepDuelsColors.FrostBorder
                            )
                        )
                        .onGesture {
                            if (it.change.knockoutDeltaX != 0 && !isDragging) {
                                dragStartX = it.change.pointerX
                                isDragging = true
                            }
                            if (isDragging) {
                                val deltaX = it.change.currentX - dragStartX
                                dragOffset = deltaX / pillWidths[index].dp

                                // Snap to adjacent pill when drag exceeds threshold
                                if (deltaX.abs() > pillWidths[index].dp * 0.3 && !isSelected) {
                                    isDragging = false
                                    onSelect(index)
                                }
                            }
                        }
                ) {
                    Text(
                        text = label,
                        style = if (isSelected) TextStyle(
                            fontWeight = FontWeight.W600,
                            color = RepDuelsColors.Snow
                        ) else TextStyle(
                            fontWeight = FontWeight.Normal,
                            color = RepDuelsColors.Slate
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                // Connecting line between pills
                if (index < items.size - 1) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(RepDuelsColors.Grey)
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
    onDrag: (Offset) -> Unit = {},
    content: @Composable () -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var startX by remember { mutableStateOf(Float(0)) }

    val derivedOffset = remember { Animatable(Float(0)) }

    CompositionLocalProvider(LocalDensity provides Density) {
        // Handle drag gestures
        InteractionSource { isDragging = true }

        // We'll use a simple click approach instead of complex drag
        // For now, just make the area clickable
        if (it.consumeDragGesture {
            // Drag handled internally
        })
    }

    // Simple click-based selection for now
    Box(
        modifier = modifier
            .background(RepDuelsColors.FrostBackground)
            .clickable(onClick = { /* handled externally */ }),
        content = content
    )
}

@Composable
fun ExerciseCard(
    category: String,
    duration: String,
    calories: String,
    modifier: Modifier = Modifier,
    accentColor: Color = RepDuelsColors.Obsidian
) {
    GlassCard(
        modifier = modifier
            .padding(8.dp),
        elevation = 2.dp,
        borderColor = accentColor.copy(alpha = 0.3f),
        backgroundColor = accentColor.copy(alpha = 0.05f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Start,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = category,
                    style = TextStyle(
                        color = RepDuelsColors.Slate,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
                Text(
                    text = duration,
                    style = TextStyle(
                        color = RepDuelsColors.Snow,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.W600
                    )
                )
                Text(
                    text = calories,
                    style = TextStyle(
                        color = RepDuelsColors.Grey,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }

            // Accent dot indicator
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(8.dp)
                    .background(accentColor)
                    .offset(x = -4.dp)
                    .align(Alignment.CenterVertically)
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(
                RepDuelsColors.FrostBackground,
                shader = rememberShader {
                    LinearGradient(
                        colors = listOf(
                            RepDuelsColors.Obsidian.copy(alpha = 0.5f),
                            RepDuelsColors.Midnight.copy(alpha = 0.3f)
                        ),
                        start = androidx.compose.ui.graphics.IntOffset(0, 0),
                        end = androidx.compose.ui.graphics.IntOffset(0, 200),
                        tileMode = Shader.TileMode.Clamp
                    )
                }
            )
            .border(
                1.dp,
                RepDuelsColors.FrostBorder,
                RoundedCornerShape(20.dp)
            )
            .shadow(8.dp, RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .align(Alignment.CenterVertically)
        ) {
            if (showBack) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .width(40.dp)
                        .height(40.dp)
                        .background(RepDuelsColors.FrostBackground)
                        .border(1.dp, RepDuelsColors.FrostBorder, CircleShapeInstance)
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.filled.ArrowBack,
                        contentDescription = null,
                        tint = RepDuelsColors.Snow
                    )
                }
            }

            Text(
                text = title,
                style = TextStyle(
                    color = RepDuelsColors.Snow,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )

            // Profile pill on right
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(36.dp)
                    .background(RepDuelsColors.FrostBackground)
                    .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(18.dp))
                    .offset(x = -4.dp)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.filled.Person,
                    contentDescription = null,
                    tint = RepDuelsColors.Grey,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}