package com.repduels.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.repduels.app.ui.theme.Alabaster
import com.repduels.app.ui.theme.Espresso
import com.repduels.app.ui.theme.EspressoBorder
import com.repduels.app.ui.theme.EspressoSurface
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import com.repduels.app.ui.theme.StoneBorder
import com.repduels.app.ui.theme.Travertine

private const val SNAP_DURATION_MS = 180

/**
 * Architectural stone/espresso depth background with subtle radial gallery lighting.
 */
@Composable
fun RepDuelsBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = RepDuelsTheme.colors
    val baseColor = colors.background
    val topGlow = if (colors.isDark) {
        EspressoSurface.copy(alpha = 0.85f)
    } else {
        Color(0xFFF8F4EC)
    }
    val stoneWash = if (colors.isDark) {
        Ochre.copy(alpha = 0.06f)
    } else {
        Travertine.copy(alpha = 0.72f)
    }
    val bottomDepth = if (colors.isDark) {
        Color(0xFF100E0C)
    } else {
        StoneBorder.copy(alpha = 0.22f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topGlow, baseColor, bottomDepth)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(stoneWash, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.12f),
                    radius = size.maxDimension * 0.65f
                ),
                radius = size.maxDimension * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bottomDepth, Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.85f),
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.15f, size.height * 0.85f)
            )
        }
        content()
    }
}

@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    fullWidth: Boolean = true
) {
    val colors = RepDuelsTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val containerColor by animateColorAsState(
        targetValue = if (isPressed) colors.primaryPressed else colors.primary,
        animationSpec = tween(SNAP_DURATION_MS, easing = FastOutSlowInEasing),
        label = "primaryBtnBg"
    )
    val widthModifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !loading) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "primaryBtnScale"
    )

    Button(
        onClick = onClick,
        modifier = modifier
            .then(widthModifier)
            .scale(pressScale)
            .defaultMinSize(minHeight = 52.dp),
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = RepDuelsShapes.Full,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.onSurface.copy(alpha = 0.14f),
            disabledContentColor = colors.onSurfaceVariant.copy(alpha = 0.6f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = colors.onPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    fullWidth: Boolean = true
) {
    val colors = RepDuelsTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isPressed) colors.onSurface else colors.border,
        animationSpec = tween(SNAP_DURATION_MS, easing = FastOutSlowInEasing),
        label = "secondaryBtnBorder"
    )
    val widthModifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier

    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .then(widthModifier)
            .defaultMinSize(minHeight = 48.dp),
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RepDuelsShapes.Full,
        border = BorderStroke(1.dp, borderColor),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surfaceVariant,
            contentColor = colors.onSurface,
            disabledContainerColor = colors.surfaceVariant.copy(alpha = 0.5f),
            disabledContentColor = colors.onSurfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TertiaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    fullWidth: Boolean = false
) {
    val colors = RepDuelsTheme.colors
    val widthModifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier

    TextButton(
        onClick = onClick,
        modifier = modifier
            .then(widthModifier)
            .defaultMinSize(minHeight = 44.dp),
        enabled = enabled,
        shape = RepDuelsShapes.Full,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = colors.primary,
            disabledContentColor = colors.onSurfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IconCircleButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isPressed) colors.onSurface else colors.border,
        animationSpec = tween(SNAP_DURATION_MS, easing = FastOutSlowInEasing),
        label = "iconCircleBorder"
    )

    Box(
        modifier = modifier
            .size(42.dp)
            .clip(RepDuelsShapes.Circle)
            .background(colors.surfaceVariant)
            .border(1.dp, borderColor, RepDuelsShapes.Circle)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.onSurface,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun GalleryCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = RepDuelsTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (onClick != null && isPressed) colors.onSurface else colors.border,
        animationSpec = tween(SNAP_DURATION_MS, easing = FastOutSlowInEasing),
        label = "galleryCardBorder"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clip(RepDuelsShapes.Medium)
            .then(clickModifier),
        shape = RepDuelsShapes.Medium,
        color = colors.surfaceVariant,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun InverseCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = RepDuelsTheme.colors
    val containerColor = if (colors.isDark) EspressoSurface else Espresso
    val contentColor = OnEspresso
    val borderColor = EspressoBorder
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedBorder by animateColorAsState(
        targetValue = if (onClick != null && isPressed) colors.primary else borderColor,
        animationSpec = tween(SNAP_DURATION_MS, easing = FastOutSlowInEasing),
        label = "inverseCardBorder"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clip(RepDuelsShapes.Large)
            .then(clickModifier),
        shape = RepDuelsShapes.Large,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, animatedBorder),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(content = content)
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = RepDuelsTheme.colors.surfaceVariant,
    contentColor: Color = RepDuelsTheme.colors.onSurfaceVariant,
    dotColor: Color? = null
) {
    val colors = RepDuelsTheme.colors
    val hasOwnFill = containerColor != colors.surfaceVariant
    Surface(
        modifier = modifier,
        shape = RepDuelsShapes.Full,
        color = containerColor,
        contentColor = contentColor,
        border = if (!hasOwnFill) BorderStroke(1.dp, colors.border) else null,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RepDuelsShapes.Circle)
                        .background(dotColor)
                )
            }
            Text(
                text = text.uppercase(),
                style = MonoSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AvatarBadge(
    name: String,
    imageUrl: String? = null,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    val initials = remember(name) {
        val parts = name.trim().removePrefix("@").split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.isNotEmpty() -> parts[0].take(2).uppercase()
            else -> "RD"
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RepDuelsShapes.Circle)
            .background(colors.surfaceVariant)
            .border(1.dp, colors.border, RepDuelsShapes.Circle),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp
            ),
            color = colors.onSurface,
            maxLines = 1
        )
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    trailingLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MonoSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingLabel.isNullOrBlank()) {
            val trailingModifier = if (onTrailingClick != null) {
                Modifier
                    .clip(RepDuelsShapes.Full)
                    .clickable(onClick = onTrailingClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            } else {
                Modifier
            }
            Text(
                text = trailingLabel.uppercase(),
                style = MonoSmall,
                color = if (onTrailingClick != null) colors.primary else colors.onSurfaceVariant,
                modifier = trailingModifier,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MinimalDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = RepDuelsTheme.colors.border
    )
}

@Composable
fun SettingToggleRow(
    title: String,
    valueLabel: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    val pillBg by animateColorAsState(
        targetValue = if (isActive) colors.primary else colors.surface,
        animationSpec = tween(SNAP_DURATION_MS, easing = FastOutSlowInEasing),
        label = "toggleBg"
    )
    val pillText by animateColorAsState(
        targetValue = if (isActive) colors.onPrimary else colors.onSurfaceVariant,
        animationSpec = tween(SNAP_DURATION_MS, easing = FastOutSlowInEasing),
        label = "toggleText"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MonoSmall,
            color = colors.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .clip(RepDuelsShapes.Full)
                .background(pillBg)
                .then(
                    if (!isActive) Modifier.border(1.dp, colors.border, RepDuelsShapes.Full)
                    else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = valueLabel.uppercase(),
                style = MonoSmall,
                color = pillText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RepDuelsShapes.Circle)
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, RepDuelsShapes.Circle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Spacer(modifier = Modifier.height(18.dp))
            PrimaryButton(
                label = actionLabel,
                onClick = onActionClick,
                fullWidth = false
            )
        }
    }
}

@Composable
fun LoadingState(
    message: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = colors.primary,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(34.dp)
        )
        if (!message.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message.uppercase(),
                style = MonoSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
