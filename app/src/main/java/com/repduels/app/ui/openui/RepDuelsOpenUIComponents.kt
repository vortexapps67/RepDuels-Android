package com.repduels.app.ui.openui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openui.annotations.OpenUIComponent
import com.openui.annotations.OpenUIModel
import com.openui.annotations.OpenUIName
import com.openui.compose.LocalOpenUIIsStreaming
import com.openui.compose.LocalOpenUITrigger
import com.openui.compose.OpenUIActionPlan
import com.openui.compose.OpenUIBinding
import com.openui.compose.OpenUIChildren
import com.openui.compose.OpenUIForm
import com.openui.compose.OpenUIRules
import com.openui.compose.rememberOpenUIField
import com.repduels.app.ui.theme.BodyFontFamily
import com.repduels.app.ui.theme.DisplayFontFamily
import com.repduels.app.ui.theme.MonoFontFamily
import com.repduels.app.ui.theme.MonoLarge
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.isDark
import kotlinx.coroutines.delay

enum class CoachTone {
    body,
    muted,
    accent,
    heading
}

enum class CueSeverity {
    tip,
    warning,
    good
}

/**
 * Monochrome-first, high-contrast palette tuned for RepDuels's editorial aesthetic
 * in both Obsidian Dark and Linen Light modes.
 */
private data class CoachPalette(
    val isDark: Boolean,
    val cardBg: Color,
    val cardBgElevated: Color,
    val border: Color,
    val borderStrong: Color,
    val divider: Color,
    val ink: Color,
    val inkMuted: Color,
    val accentBg: Color,
    val accentBgPressed: Color,
    val accentInk: Color,
    val chipBg: Color,
    val goodTint: Color,
    val goodBg: Color,
    val warnTint: Color,
    val warnBg: Color,
    val topSheen: Color,
    val gaugeGlow: Color
)

@Composable
private fun rememberCoachPalette(): CoachPalette {
    val dark = MaterialTheme.colorScheme.isDark
    return if (dark) {
        CoachPalette(
            isDark = true,
            cardBg = Color(0xFF131317),
            cardBgElevated = Color(0xFF1A1A20),
            border = Color(0xFF272730),
            borderStrong = Color(0xFF3E3E4A),
            divider = Color(0xFF22222B),
            ink = Color(0xFFFFFAFA),
            inkMuted = Color(0xFF9CA3AF),
            accentBg = Color(0xFFFFFAFA),
            accentBgPressed = Color(0xFFE4E4E7),
            accentInk = Color(0xFF0A0A0D),
            chipBg = Color(0xFF202028),
            goodTint = Color(0xFF34D399),
            goodBg = Color(0x1C34D399),
            warnTint = Color(0xFFFBBF24),
            warnBg = Color(0x1CFBBF24),
            topSheen = Color(0x28FFFFFF),
            gaugeGlow = Color(0x45FFFFFF)
        )
    } else {
        CoachPalette(
            isDark = false,
            cardBg = Color(0xFFFFFFFF),
            cardBgElevated = Color(0xFFF4F4F6),
            border = Color(0xFFE4E4E7),
            borderStrong = Color(0xFFD0D0D7),
            divider = Color(0xFFECECEF),
            ink = Color(0xFF0A0A0D),
            inkMuted = Color(0xFF52525B),
            accentBg = Color(0xFF0A0A0D),
            accentBgPressed = Color(0xFF27272A),
            accentInk = Color(0xFFFFFAFA),
            chipBg = Color(0xFFF1F1F4),
            goodTint = Color(0xFF059669),
            goodBg = Color(0x14059669),
            warnTint = Color(0xFFD97706),
            warnBg = Color(0x14D97706),
            topSheen = Color(0x55FFFFFF),
            gaugeGlow = Color(0x300A0A0D)
        )
    }
}

/**
 * Lightweight GPU-only entrance animation: fades and glides subtly upward.
 */
@Composable
private fun Modifier.coachEntrance(
    delayMillis: Int = 0,
    offsetDp: Float = 10f
): Modifier {
    val progress = remember { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { offsetDp.dp.toPx() }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 360,
                easing = FastOutSlowInEasing
            )
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}

/**
 * One biomechanics or performance metric displayed in a metric row.
 * @param label short uppercase metric label, e.g. ELBOW DEPTH
 * @param value formatted metric value, e.g. 90
 * @param unit optional unit suffix, e.g. deg or s/rep
 * @param accent highlight this metric with high-contrast inverted styling
 */
@OpenUIModel
data class CoachMetric(
    val label: String,
    val value: String,
    val unit: String? = null,
    val accent: Boolean = false
)

/**
 * One prescribed exercise set inside a WorkoutPlanCard.
 * @param exercise movement name, e.g. Push-Ups
 * @param sets number of sets
 * @param reps repetitions per set
 * @param restSeconds optional rest between sets in seconds
 * @param note optional tempo or form cue
 */
@OpenUIModel
data class WorkoutSet(
    val exercise: String,
    val sets: Int,
    val reps: Int,
    val restSeconds: Int? = null,
    val note: String? = null
)

/**
 * Root container for an AI Coach response. Put all coach cards, text, metrics, and actions inside children.
 * @param title short title for the coaching response
 * @param children ordered list of child components to render vertically
 */
@OpenUIComponent
@Composable
fun CoachScreen(
    title: String,
    children: OpenUIChildren,
    modifier: Modifier = Modifier
) {
    val p = rememberCoachPalette()
    val isStreaming = LocalOpenUIIsStreaming.current
    val ruleProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        ruleProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    val pulseAlpha = if (isStreaming) {
        val infinite = rememberInfiniteTransition(label = "coachPulse")
        infinite.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(680, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "coachPulseAlpha"
        ).value
    } else {
        1f
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (title.isNotBlank()) {
            Column(
                modifier = Modifier.coachEntrance(delayMillis = 0, offsetDp = 6f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .graphicsLayer {
                                alpha = pulseAlpha
                                val s = if (isStreaming) 0.9f + (pulseAlpha * 0.25f) else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RepDuelsShapes.Circle)
                            .background(p.ink)
                    )
                    Text(
                        text = title.uppercase(),
                        style = MonoSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = p.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .graphicsLayer {
                            scaleX = ruleProgress.value
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(
                            Brush.horizontalGradient(
                                listOf(p.borderStrong, p.divider, Color.Transparent)
                            )
                        )
                )
            }
        }
        children.forEach { it.Content() }
    }
}

/**
 * Concise coaching text paragraph. Use tone to distinguish headings, body copy, muted notes, or accent callouts.
 * @param text text content to display
 * @param tone visual emphasis style
 */
@OpenUIComponent
@Composable
fun CoachText(
    text: String,
    tone: CoachTone = CoachTone.body,
    modifier: Modifier = Modifier
) {
    val p = rememberCoachPalette()
    val style = when (tone) {
        CoachTone.heading -> MaterialTheme.typography.titleMedium.copy(
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 23.sp
        )
        CoachTone.body -> MaterialTheme.typography.bodyMedium.copy(
            fontFamily = BodyFontFamily,
            fontSize = 13.5.sp,
            lineHeight = 20.sp
        )
        CoachTone.muted -> MaterialTheme.typography.bodySmall.copy(
            fontFamily = BodyFontFamily,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        CoachTone.accent -> MonoSmall.copy(
            fontFamily = MonoFontFamily,
            fontSize = 11.sp,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    val color = when (tone) {
        CoachTone.heading -> p.ink
        CoachTone.body -> p.ink.copy(alpha = 0.92f)
        CoachTone.muted -> p.inkMuted
        CoachTone.accent -> p.ink
    }
    Text(
        text = text,
        style = style,
        color = color,
        modifier = modifier
            .fillMaxWidth()
            .coachEntrance(delayMillis = 30, offsetDp = 6f)
    )
}

/**
 * Horizontal row of 2 to 4 biomechanics or performance metrics (angle, pace, reps, ELO).
 * @param items metrics to display side by side
 */
@OpenUIComponent
@Composable
fun CoachMetricRow(
    items: List<CoachMetric>,
    modifier: Modifier = Modifier
) {
    val p = rememberCoachPalette()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.take(4).forEachIndexed { index, metric ->
            val bg = if (metric.accent) p.accentBg else p.cardBg
            val border = if (metric.accent) p.accentBg else p.border
            val valueColor = if (metric.accent) p.accentInk else p.ink
            val labelColor = if (metric.accent) p.accentInk.copy(alpha = 0.62f) else p.inkMuted

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .coachEntrance(delayMillis = index * 55, offsetDp = 12f),
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(1.dp, border)
            ) {
                Box {
                    // Subtle specular top rim on non-inverted tiles
                    if (!metric.accent) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, p.topSheen, Color.Transparent)
                                    )
                                )
                        )
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = metric.label.uppercase(),
                            style = MonoSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = metric.value,
                                style = MonoLarge.copy(
                                    fontSize = 20.sp,
                                    lineHeight = 21.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = valueColor,
                                maxLines = 1
                            )
                            if (!metric.unit.isNullOrBlank()) {
                                Text(
                                    text = metric.unit,
                                    style = MonoSmall.copy(fontSize = 10.sp),
                                    color = labelColor,
                                    modifier = Modifier.padding(bottom = 1.5.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Card listing actionable biomechanics form cues or safety warnings.
 * @param title short card heading, e.g. Fix 90° Depth
 * @param cues concise bullet points describing exact movement corrections
 * @param severity visual status badge: tip, warning, or good
 */
@OpenUIComponent
@Composable
fun FormCueCard(
    title: String,
    cues: List<String>,
    severity: CueSeverity = CueSeverity.tip,
    modifier: Modifier = Modifier
) {
    val p = rememberCoachPalette()
    val badgeText = when (severity) {
        CueSeverity.tip -> "FORM CUE"
        CueSeverity.warning -> "CHECK FORM"
        CueSeverity.good -> "ON TARGET"
    }
    val dotColor = when (severity) {
        CueSeverity.tip -> p.ink
        CueSeverity.warning -> p.warnTint
        CueSeverity.good -> p.goodTint
    }
    val pillBg = when (severity) {
        CueSeverity.tip -> p.chipBg
        CueSeverity.warning -> p.warnBg
        CueSeverity.good -> p.goodBg
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .coachEntrance(delayMillis = 70, offsetDp = 14f),
        shape = RoundedCornerShape(18.dp),
        color = p.cardBg,
        border = BorderStroke(1.dp, p.border)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, p.topSheen, Color.Transparent)
                        )
                    )
            )
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                listOf(dotColor, dotColor.copy(alpha = 0.25f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                lineHeight = 20.sp
                            ),
                            color = p.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(
                            text = badgeText,
                            dotColor = dotColor,
                            backgroundColor = pillBg,
                            textColor = dotColor
                        )
                    }

                    if (cues.isNotEmpty()) {
                        HorizontalDivider(thickness = 0.5.dp, color = p.divider)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            cues.forEachIndexed { idx, cue ->
                                Row(
                                    modifier = Modifier.coachEntrance(
                                        delayMillis = 120 + (idx * 60),
                                        offsetDp = 8f
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(5.dp)
                                            .clip(RepDuelsShapes.Circle)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = cue,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = BodyFontFamily,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp
                                        ),
                                        color = p.ink.copy(alpha = 0.9f),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Structured workout or warmup prescription card with sets, reps, rest, and an optional action button.
 * @param title workout title
 * @param summary brief goal or focus of this block
 * @param sets ordered list of prescribed WorkoutSet items
 * @param onStart optional action triggered when the athlete taps Start Plan
 */
@OpenUIComponent
@Composable
fun WorkoutPlanCard(
    title: String,
    summary: String,
    sets: List<WorkoutSet>,
    onStart: OpenUIActionPlan? = null,
    modifier: Modifier = Modifier
) {
    val p = rememberCoachPalette()
    val isStreaming = LocalOpenUIIsStreaming.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .coachEntrance(delayMillis = 70, offsetDp = 14f),
        shape = RoundedCornerShape(18.dp),
        color = p.cardBg,
        border = BorderStroke(1.dp, p.border)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, p.topSheen, Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WORKOUT PRESCRIPTION",
                        style = MonoSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = p.inkMuted
                    )
                    StatusBadge(
                        text = "${sets.size} BLOCKS",
                        dotColor = p.ink,
                        backgroundColor = p.chipBg,
                        textColor = p.ink
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            lineHeight = 24.sp
                        ),
                        color = p.ink
                    )
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = BodyFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            ),
                            color = p.inkMuted
                        )
                    }
                }

                if (sets.isNotEmpty()) {
                    HorizontalDivider(thickness = 0.5.dp, color = p.divider)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sets.forEachIndexed { index, item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .coachEntrance(
                                        delayMillis = 120 + (index * 65),
                                        offsetDp = 10f
                                    ),
                                shape = RoundedCornerShape(13.dp),
                                color = p.cardBgElevated,
                                border = BorderStroke(0.5.dp, p.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 11.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(p.chipBg)
                                            .border(0.5.dp, p.borderStrong, RoundedCornerShape(9.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = (index + 1).toString().padStart(2, '0'),
                                            style = MonoSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = p.ink
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.exercise,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = BodyFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp
                                            ),
                                            color = p.ink
                                        )
                                        if (!item.note.isNullOrBlank()) {
                                            Text(
                                                text = item.note,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 11.5.sp
                                                ),
                                                color = p.inkMuted
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${item.sets}×${item.reps}",
                                            style = MonoMedium.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = p.ink
                                        )
                                        if (item.restSeconds != null && item.restSeconds > 0) {
                                            Text(
                                                text = "${item.restSeconds}S REST",
                                                style = MonoSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    letterSpacing = 0.8.sp
                                                ),
                                                color = p.inkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (onStart != null) {
                    PremiumActionPill(
                        label = "START PLAN",
                        enabled = !isStreaming,
                        palette = p,
                        onClick = { onStart.invoke() }
                    )
                }
            }
        }
    }
}

/**
 * Compact 1v1 duel pacing drill card for Ranked (90s), Casual (60s), or Blitz (30s) matches.
 * @param title drill name
 * @param mode duel mode label such as Ranked 90s or Blitz 30s
 * @param targetReps target clean rep count
 * @param paceCue short pacing instruction
 * @param onAccept optional action run when the athlete selects the drill
 */
@OpenUIComponent
@Composable
fun DuelDrillCard(
    title: String,
    mode: String,
    targetReps: Int,
    paceCue: String,
    onAccept: OpenUIActionPlan? = null,
    modifier: Modifier = Modifier
) {
    val p = rememberCoachPalette()
    val isStreaming = LocalOpenUIIsStreaming.current
    val targetFraction = (targetReps / 60f).coerceIn(0.2f, 1f)
    val gaugeAnim = remember { Animatable(0f) }

    LaunchedEffect(targetFraction) {
        delay(120)
        gaugeAnim.animateTo(
            targetValue = targetFraction,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
    }

    val shimmer = rememberInfiniteTransition(label = "gaugeShimmer")
    val shimmerOffset by shimmer.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gaugeShimmerOffset"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .coachEntrance(delayMillis = 90, offsetDp = 14f),
        shape = RoundedCornerShape(18.dp),
        color = p.cardBg,
        border = BorderStroke(1.dp, p.border)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, p.topSheen, Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        text = mode.uppercase(),
                        dotColor = p.ink,
                        backgroundColor = p.chipBg,
                        textColor = p.ink
                    )
                    Text(
                        text = "$targetReps REPS",
                        style = MonoMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        ),
                        color = p.ink
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 23.sp
                        ),
                        color = p.ink
                    )
                    Text(
                        text = paceCue,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = BodyFontFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = p.inkMuted
                    )
                }

                // Animated intensity gauge with subtle sheen sweep
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RepDuelsShapes.Full)
                        .background(p.chipBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(gaugeAnim.value)
                            .height(4.dp)
                            .clip(RepDuelsShapes.Full)
                            .background(
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0f to p.ink,
                                        (shimmerOffset - 0.15f).coerceIn(0f, 1f) to p.ink,
                                        shimmerOffset.coerceIn(0f, 1f) to p.ink.copy(alpha = 0.65f),
                                        (shimmerOffset + 0.15f).coerceIn(0f, 1f) to p.ink,
                                        1f to p.ink
                                    )
                                )
                            )
                    )
                }

                if (onAccept != null) {
                    PremiumActionPill(
                        label = "USE THIS DRILL",
                        enabled = !isStreaming,
                        palette = p,
                        onClick = { onAccept.invoke() }
                    )
                }
            }
        }
    }
}

/**
 * A form container. Put TextField inputs and the submit Button directly in children.
 * @param name unique form name
 * @param children form fields and submit button
 */
@OpenUIName("Form")
@OpenUIComponent
@Composable
fun RepDuelsForm(
    name: String,
    children: OpenUIChildren,
    modifier: Modifier = Modifier
) {
    OpenUIForm(name) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .coachEntrance(delayMillis = 60, offsetDp = 10f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            children.forEach { it.Content() }
        }
    }
}

/**
 * Single-line text input field for use inside a Form.
 * @param name field key included in formState
 * @param label placeholder label shown inside the field
 * @param rules optional validation rules
 * @param value two-way bound string value
 */
@OpenUIName("TextField")
@OpenUIComponent
@Composable
fun RepDuelsTextField(
    name: String,
    label: String,
    rules: OpenUIRules? = null,
    value: OpenUIBinding<String?>,
    modifier: Modifier = Modifier
) {
    val p = rememberCoachPalette()
    val field = rememberOpenUIField(name, value, rules)
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) p.ink else p.border,
        animationSpec = tween(180),
        label = "fieldBorder"
    )
    OutlinedTextField(
        value = field.value ?: "",
        onValueChange = { field.value = it },
        placeholder = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = p.inkMuted
            )
        },
        singleLine = true,
        enabled = field.enabled,
        isError = field.error != null,
        supportingText = field.error?.let { err -> { Text(err) } },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = p.cardBg,
            unfocusedContainerColor = p.cardBg,
            focusedBorderColor = borderColor,
            unfocusedBorderColor = borderColor,
            focusedTextColor = p.ink,
            unfocusedTextColor = p.ink,
            cursorColor = p.ink
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged {
                isFocused = it.isFocused
                field.focusChanged(it.isFocused)
            }
    )
}

/**
 * An interactive action button. Runs action when tapped; without one, sends label as the next message.
 * @param label button text
 * @param action optional OpenUI action plan to execute
 */
@OpenUIName("Button")
@OpenUIComponent
@Composable
fun RepDuelsActionButton(
    label: String,
    action: OpenUIActionPlan? = null,
    modifier: Modifier = Modifier
) {
    val p = rememberCoachPalette()
    val trigger = LocalOpenUITrigger.current
    val isStreaming = LocalOpenUIIsStreaming.current
    PremiumActionPill(
        label = label.uppercase(),
        enabled = !isStreaming,
        palette = p,
        modifier = modifier.coachEntrance(delayMillis = 120, offsetDp = 8f),
        onClick = { trigger(label, action, validateForm = true) }
    )
}

/**
 * Tactile spring-scaled monochrome action pill used across interactive OpenUI components.
 */
@Composable
private fun PremiumActionPill(
    label: String,
    enabled: Boolean,
    palette: CoachPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pillScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> palette.chipBg
            pressed -> palette.accentBgPressed
            else -> palette.accentBg
        },
        animationSpec = tween(140),
        label = "pillBg"
    )
    val contentColor = if (enabled) palette.accentInk else palette.inkMuted

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(43.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RepDuelsShapes.Full)
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MonoSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 1.3.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "↗",
                style = MonoSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = contentColor
            )
        }
    }
}

@Composable
private fun StatusBadge(
    text: String,
    dotColor: Color,
    backgroundColor: Color,
    textColor: Color
) {
    Row(
        modifier = Modifier
            .clip(RepDuelsShapes.Full)
            .background(backgroundColor)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(RepDuelsShapes.Circle)
                .background(dotColor)
        )
        Text(
            text = text,
            style = MonoSmall.copy(
                fontSize = 9.5.sp,
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = textColor,
            maxLines = 1
        )
    }
}
