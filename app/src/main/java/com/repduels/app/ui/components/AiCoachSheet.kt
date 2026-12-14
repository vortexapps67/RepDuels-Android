package com.repduels.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.BuildConfig
import com.repduels.app.data.CoachChatMessage
import com.repduels.app.data.NvidiaCoachClient
import com.repduels.app.data.UserProfile
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import kotlinx.coroutines.launch

private val QUICK_PROMPTS = listOf(
    "Fix 90° depth",
    "Increase 90s pace",
    "Prevent hip sag",
    "Warmup protocol"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    userProfile: UserProfile?,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val colors = RepDuelsTheme.colors
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val apiKeyConfigured = BuildConfig.NVIDIA_API_KEY.isNotBlank()

    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    val messages = remember {
        mutableStateListOf(
            CoachChatMessage(
                role = "assistant",
                content = buildString {
                    append("Ask me about strict 90° elbow depth, 90-second duel pacing, or plank alignment.")
                    if (userProfile != null && userProfile.totalReps > 0) {
                        append(" Tracking ${userProfile.totalReps} career reps (${userProfile.elo} ELO).")
                    }
                }
            )
        )
    }

    fun submitPrompt(promptText: String) {
        val trimmed = promptText.trim()
        if (trimmed.isBlank() || isSending) return
        val historySnapshot = messages.toList()
        messages.add(CoachChatMessage(role = "user", content = trimmed))
        inputText = ""
        isSending = true

        scope.launch {
            val result = NvidiaCoachClient.chatWithCoach(
                apiKey = BuildConfig.NVIDIA_API_KEY,
                message = trimmed,
                history = historySnapshot,
                profile = userProfile
            )
            result.onSuccess { reply ->
                messages.add(CoachChatMessage(role = "assistant", content = reply))
            }.onFailure { err ->
                val fallbackTip = buildLocalBiomechanicsTip(trimmed, userProfile)
                val prefix = if (!apiKeyConfigured) {
                    "[Offline Coach] "
                } else {
                    "[Fallback: ${err.localizedMessage ?: "Network unavailable"}] "
                }
                messages.add(
                    CoachChatMessage(
                        role = "assistant",
                        content = "$prefix$fallbackTip"
                    )
                )
            }
            isSending = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        contentColor = colors.onSurface,
        shape = RepDuelsShapes.Large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "NVIDIA NIM BIOMECHANICS",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = colors.onSurface)) { append("AI ") }
                                withStyle(SpanStyle(color = colors.primary, fontStyle = FontStyle.Italic)) { append("Coach") }
                            },
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                }

                IconCircleButton(
                    onClick = onDismiss,
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close AI Coach"
                )
            }

            // Offline API key banner if NVIDIA_API_KEY is blank
            if (!apiKeyConfigured) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RepDuelsShapes.Medium,
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.ochre)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "OFFLINE COACH MODE",
                            style = MonoSmall,
                            color = colors.ochre
                        )
                        Text(
                            text = "NVIDIA_API_KEY is not set in BuildConfig. Local biomechanics tips remain active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Quick Prompt Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QUICK_PROMPTS.forEach { prompt ->
                    Surface(
                        modifier = Modifier
                            .clip(RepDuelsShapes.Full)
                            .clickable(enabled = !isSending) { submitPrompt(prompt) },
                        shape = RepDuelsShapes.Full,
                        color = colors.surfaceVariant,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text(
                            text = prompt.uppercase(),
                            style = MonoSmall,
                            color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            MinimalDivider()

            // Chat History
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(0.86f),
                            shape = RepDuelsShapes.Medium,
                            color = if (isUser) colors.inverseSurface else colors.surfaceVariant,
                            border = if (isUser) null else BorderStroke(1.dp, colors.border)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isUser) "YOU" else "COACH",
                                    style = MonoSmall,
                                    color = if (isUser) colors.primary else colors.onSurfaceVariant
                                )
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) colors.inverseOnSurface else colors.onSurface
                                )
                            }
                        }
                    }
                }

                if (isSending) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "COACH THINKING...",
                                style = MonoSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Ask about form, depth, pacing...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RepDuelsShapes.Full,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceVariant,
                        unfocusedContainerColor = colors.surfaceVariant,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface,
                        cursorColor = colors.primary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitPrompt(inputText) }),
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RepDuelsShapes.Circle)
                        .background(if (inputText.isNotBlank() && !isSending) colors.primary else colors.surfaceVariant)
                        .border(1.dp, colors.border, RepDuelsShapes.Circle)
                        .clickable(enabled = inputText.isNotBlank() && !isSending) {
                            submitPrompt(inputText)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send prompt",
                        tint = if (inputText.isNotBlank() && !isSending) colors.onPrimary else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun buildLocalBiomechanicsTip(query: String, profile: UserProfile?): String {
    val q = query.lowercase()
    return when {
        "depth" in q || "90" in q ->
            "Tuck elbows ~45° from your torso and lower until your upper arms are parallel to the floor (<=95° elbow angle). Pause 0.2s at the bottom so the pose tracker registers full depth cleanly."
        "pace" in q || "90s" in q || "speed" in q ->
            "For a 90s ranked duel, split your effort into controlled clusters: open with 20 smooth reps in 25s, micro-breathe 3s in high plank, then hold 1.3s/rep cadence without sacrificing lockout."
        "hip" in q || "sag" in q || "plank" in q ->
            "Squeeze glutes and brace ribs down before descending. Keep shoulder-hip-ankle alignment above 150° — if hips dip below 135°, the state machine pauses rep tracking."
        "warm" in q ->
            "Run 20s wrist circles, 10 scapular push-ups, and 5 slow 3-second-eccentric test reps in camera preview to verify framing before locking in."
        else -> {
            val eloNote = profile?.let { " At ${it.elo} ELO (${it.rankTitle}), consistency on full elbow lockout wins close 90s duels." } ?: ""
            "Keep hands shoulder-width, drive cleanly to full arm extension (>152°) on every rep, and maintain a rigid plank line.$eloNote"
        }
    }
}
