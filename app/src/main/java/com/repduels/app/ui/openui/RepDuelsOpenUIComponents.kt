package com.repduels.app.ui.openui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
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
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme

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
 * One biomechanics or performance metric displayed in a metric row.
 * @param label short uppercase metric label, e.g. ELBOW DEPTH
 * @param value formatted metric value, e.g. 90
 * @param unit optional unit suffix, e.g. deg or s/rep
 * @param accent highlight this metric with the primary accent color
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
    val colors = RepDuelsTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (title.isNotBlank()) {
            Text(
                text = title.uppercase(),
                style = MonoSmall,
                color = colors.primary
            )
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
    val colors = RepDuelsTheme.colors
    val style = when (tone) {
        CoachTone.heading -> MaterialTheme.typography.titleSmall
        CoachTone.body -> MaterialTheme.typography.bodyMedium
        CoachTone.muted -> MaterialTheme.typography.bodySmall
        CoachTone.accent -> MonoSmall
    }
    val color = when (tone) {
        CoachTone.heading -> colors.onSurface
        CoachTone.body -> colors.onSurface
        CoachTone.muted -> colors.onSurfaceVariant
        CoachTone.accent -> colors.primary
    }
    Text(
        text = text,
        style = style,
        color = color,
        modifier = modifier.fillMaxWidth()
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
    val colors = RepDuelsTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.take(4).forEach { metric ->
            Surface(
                modifier = Modifier.weight(1f),
                shape = RepDuelsShapes.Medium,
                color = colors.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (metric.accent) colors.primary else colors.border
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = metric.label.uppercase(),
                        style = MonoSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = metric.value,
                            style = MonoMedium,
                            color = if (metric.accent) colors.primary else colors.onSurface
                        )
                        if (!metric.unit.isNullOrBlank()) {
                            Text(
                                text = metric.unit,
                                style = MonoSmall,
                                color = colors.onSurfaceVariant
                            )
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
    val colors = RepDuelsTheme.colors
    val badgeText = when (severity) {
        CueSeverity.tip -> "FORM CUE"
        CueSeverity.warning -> "CHECK FORM"
        CueSeverity.good -> "ON TARGET"
    }
    val badgeColor = when (severity) {
        CueSeverity.tip -> colors.primary
        CueSeverity.warning -> colors.ochre
        CueSeverity.good -> colors.primary
    }

    GalleryCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    text = badgeText,
                    containerColor = colors.surface,
                    contentColor = badgeColor
                )
            }
            if (cues.isNotEmpty()) {
                MinimalDivider()
                cues.forEach { cue ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(5.dp)
                                .clip(RepDuelsShapes.Circle)
                                .background(badgeColor)
                        )
                        Text(
                            text = cue,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f)
                        )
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
    val colors = RepDuelsTheme.colors
    val isStreaming = LocalOpenUIIsStreaming.current
    GalleryCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "WORKOUT PLAN",
                style = MonoSmall,
                color = colors.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface
            )
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            if (sets.isNotEmpty()) {
                MinimalDivider()
                sets.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.exercise,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface
                            )
                            if (!item.note.isNullOrBlank()) {
                                Text(
                                    text = item.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${item.sets}×${item.reps}",
                                style = MonoMedium,
                                color = colors.primary
                            )
                            if (item.restSeconds != null && item.restSeconds > 0) {
                                Text(
                                    text = "${item.restSeconds}s REST",
                                    style = MonoSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (onStart != null) {
                Button(
                    onClick = { onStart.invoke() },
                    enabled = !isStreaming,
                    shape = RepDuelsShapes.Full,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "START PLAN",
                        style = MonoSmall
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
    val colors = RepDuelsTheme.colors
    val isStreaming = LocalOpenUIIsStreaming.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RepDuelsShapes.Medium,
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = mode.uppercase(),
                    style = MonoSmall,
                    color = colors.primary
                )
                StatusPill(
                    text = "$targetReps REPS",
                    containerColor = colors.surface,
                    contentColor = colors.onSurface
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface
            )
            Text(
                text = paceCue,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            if (onAccept != null) {
                Button(
                    onClick = { onAccept.invoke() },
                    enabled = !isStreaming,
                    shape = RepDuelsShapes.Full,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.inverseSurface,
                        contentColor = colors.inverseOnSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "USE THIS DRILL",
                        style = MonoSmall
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
            modifier = modifier.fillMaxWidth(),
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
    val colors = RepDuelsTheme.colors
    val field = rememberOpenUIField(name, value, rules)
    OutlinedTextField(
        value = field.value ?: "",
        onValueChange = { field.value = it },
        placeholder = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        },
        singleLine = true,
        enabled = field.enabled,
        isError = field.error != null,
        supportingText = field.error?.let { err -> { Text(err) } },
        shape = RepDuelsShapes.Medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceVariant,
            unfocusedContainerColor = colors.surfaceVariant,
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.border,
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            cursorColor = colors.primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { field.focusChanged(it.isFocused) }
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
    val colors = RepDuelsTheme.colors
    val trigger = LocalOpenUITrigger.current
    val isStreaming = LocalOpenUIIsStreaming.current
    Button(
        onClick = { trigger(label, action, validateForm = true) },
        enabled = !isStreaming,
        shape = RepDuelsShapes.Full,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = label.uppercase(),
            style = MonoSmall
        )
    }
}
