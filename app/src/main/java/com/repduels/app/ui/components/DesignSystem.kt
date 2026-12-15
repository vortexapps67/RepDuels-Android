package com.repduels.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.repeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repduels.app.ui.theme.RepDuelsShapes

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    elevation: Dp = 4.dp,
    border: Dp = 0.dp,
    borderColor: Color = Color(0x3A2A2A2F),
    backgroundColor: Color = Color(0x1F141418),
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .background(backgroundColor)
            .border(border, borderColor, shape)
            .padding(16.dp)
            .fillMaxWidth(),
        content = content
    )
}

@Composable
fun FrostedGlass(
    modifier: Modifier = Modifier,
    color: Color = Color(0x1F141418),
    borderColor: Color = Color(0x3A2A2A2F),
    borderWidth: Dp = 1.dp,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    elevation: Dp = 8.dp
) {
    Card(
        modifier = modifier
            .background(color)
            .shadow(elevation = elevation, shape = shape)
            .border(borderWidth, borderColor, shape),
        colors = CardDefaults.frozenCardColors(containerColor = color)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize(),
            content = androidx.compose.foundation.layout.BoxScope.content
        )
    }
}

@Composable
fun SubtleHorizontalDivider(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF8C9093),
    thickness: Dp = 0.5.dp
) {
    androidx.compose.foundation.HorizontalDivider(
        modifier = modifier
            .height(thickness)
            .background(color)
    )
}

@Composable
fun ScrollHint(
    modifier: Modifier = Modifier,
    hintText: String = "Swipe up for more",
    color: Color = Color(0xFF8C9093)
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
fun ExerciseCard(
    category: String,
    duration: String,
    calories: String,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF0A0A0D)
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
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = category,
                    style = TextStyle(
                        color = Color(0xFF6B7280),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
                Text(
                    text = duration,
                    style = TextStyle(
                        color = Color(0xFFFFFFFF),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.W600
                    )
                )
                Text(
                    text = calories,
                    style = TextStyle(
                        color = Color(0xFF8C9093),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }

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
                Color(0x1F141418),
                shape = RoundedCornerShape(20.dp)
            )
            .border(
                1.dp,
                Color(0x3A2A2A2F),
                RoundedCornerShape(20.dp)
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .align(Alignment.CenterVertically)
        ) {
            if (showBack) {
                androidx.compose.material3.IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .width(40.dp)
                        .height(40.dp)
                        .background(Color(0x1F141418))
                        .border(1.dp, Color(0x3A2A2A2F), RoundedCornerShape(18.dp))
                ) {
                    androidx.compose.material.icons.filled.ArrowBack(
                        contentDescription = null,
                        tint = Color(0xFFFFFFFF),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = title,
                style = TextStyle(
                    color = Color(0xFFFFFFFF),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(36.dp)
                    .background(Color(0x1F141418))
                    .border(1.dp, Color(0x3A2A2A2F), RoundedCornerShape(18.dp))
                    .offset(x = -4.dp)
            ) {
                androidx.compose.material.icons.filled.Person(
                    contentDescription = null,
                    tint = Color(0xFF8C9093),
                    modifier = Modifier.size(20.dp)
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
    color: Color = MaterialTheme.colorScheme.primary,
    duration: Long = 2000,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition()
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = repeatable(
            animation = tween(durationMillis = duration.toInt()),
            repeatMode = RepeatMode.Restart,
            iterations = infiniteRepeatable
        )
    )
    Box(
        modifier = modifier
            .background(color.copy(alpha = alpha), shape = CircleShape)
            .blur(12.dp)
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
        animationSpec = tween(durationMillis = duration.toInt(), easing = FastOutSlowInEasing),
        label = "slideFadeY"
    )
    val alpha = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = duration.toInt(), easing = FastOutSlowInEasing),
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
            animation = tween(durationMillis = duration.toInt()),
            repeatMode = RepeatMode.Restart,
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
        Box(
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


