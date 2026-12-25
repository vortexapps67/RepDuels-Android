package com.repduels.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.BuildConfig
import com.repduels.app.data.CoachChatMessage
import com.repduels.app.data.CoachResult
import com.repduels.app.data.ExerciseLogEntry
import com.repduels.app.data.ExerciseType
import com.repduels.app.data.NvidiaCoachClient
import com.repduels.app.data.UserProfile
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import android.util.Log
import com.openui.compose.OpenUIActionEvent
import com.openui.compose.OpenUIView
import com.openui.compose.rememberOpenUIState
import com.repduels.app.ui.openui.RepDuelsLibrary
import kotlinx.coroutines.launch

enum class AiCoachTab(val label: String) {
    CHAT("Coach Chat"),
    REVIEWER("Exercise Reviewer")
}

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
    initialTab: AiCoachTab = AiCoachTab.CHAT,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val colors = RepDuelsColors()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val apiKeyConfigured = BuildConfig.NVIDIA_API_KEY.isNotBlank()

    var activeTab by remember(initialTab, visible) { mutableStateOf(initialTab) }

    // Coach Chat state
    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    val messages = remember {
        mutableStateListOf(
            CoachChatMessage(
                role = "assistant",
                content = buildWelcomeCoachProgram(userProfile)
            )
        )
    }

    // Exercise Reviewer state
    var selectedExercise by remember { mutableStateOf(ExerciseType.PUSH_UPS) }
    var draftSets by remember { mutableIntStateOf(3) }
    var draftReps by remember { mutableIntStateOf(15) }
    var reviewerNotes by remember { mutableStateOf("") }
    val loggedExercises = remember {
        mutableStateListOf(
            ExerciseLogEntry(ExerciseType.PUSH_UPS, reps = 20, sets = 3)
        )
    }
    var isReviewing by remember { mutableStateOf(false) }
    var reviewResult by remember { mutableStateOf<CoachResult?>(null) }

    LaunchedEffect(initialTab, visible) {
        if (visible) activeTab = initialTab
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
            }.onFailure {
                val fallbackTip = buildLocalBiomechanicsTip(trimmed, userProfile)
                messages.add(
                    CoachChatMessage(
                        role = "assistant",
                        content = fallbackTip
                    )
                )
            }
            isSending = false
        }
    }

    fun runWorkoutReview() {
        if (loggedExercises.isEmpty() || isReviewing) return
        isReviewing = true
        scope.launch {
            val result = runCatching {
                NvidiaCoachClient.reviewExercises(
                    apiKey = BuildConfig.NVIDIA_API_KEY,
                    entries = loggedExercises.toList(),
                    notes = reviewerNotes
                )
            }.getOrElse {
                CoachResult(
                    summary = "Strong session volume across ${loggedExercises.size} movement(s). Focus on crisp lockouts and controlled eccentrics.",
                    formTips = listOf(
                        "Keep your core braced and avoid rushing the bottom transition.",
                        "Match breathing to cadence: inhale on the eccentric, exhale on the drive."
                    ),
                    recoveryTip = "Hydrate and take 60–90 seconds between hard sets to preserve form quality.",
                    progressionTip = "Add 2–3 clean reps per set next session once all reps hit full range of motion.",
                    isFallback = true
                )
            }
            reviewResult = result
            isReviewing = false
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
                .padding(bottom = 20.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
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

            // Two-Tab Switcher: Coach Chat | Exercise Reviewer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RepDuelsShapes.Full)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outline, RepDuelsShapes.Full)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AiCoachTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val bg by animateColorAsState(
                        targetValue = if (selected) colors.surface else Color.Transparent,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "coachTabBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "coachTabFg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RepDuelsShapes.Full)
                            .background(bg)
                            .clickable { activeTab = tab }
                            .padding(vertical = 9.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label.uppercase(),
                            style = MonoSmall,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Offline API key banner if NVIDIA_API_KEY is blank
            if (!apiKeyConfigured) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.primary, RepDuelsShapes.Medium),
                    shape = RepDuelsShapes.Medium,
                    color = colors.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "LOCAL BIOMECHANICS MODE",
                            style = MonoSmall,
                            color = colors.primary
                        )
                        Text(
                            text = "Cloud NVIDIA NIM key is not configured. On-device coaching insights remain active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "coachTabContent"
            ) { tab ->
                when (tab) {
                    AiCoachTab.CHAT -> {
                        CoachChatTabContent(
                            messages = messages,
                            inputText = inputText,
                            onInputChange = { inputText = it },
                            isSending = isSending,
                            onSubmitPrompt = ::submitPrompt
                        )
                    }

                    AiCoachTab.REVIEWER -> {
                        ExerciseReviewerTabContent(
                            selectedExercise = selectedExercise,
                            onSelectExercise = { selectedExercise = it },
                            draftSets = draftSets,
                            onDraftSetsChange = { draftSets = it.coerceIn(1, 20) },
                            draftReps = draftReps,
                            onDraftRepsChange = { draftReps = it.coerceIn(1, 200) },
                            loggedExercises = loggedExercises,
                            onAddExercise = {
                                loggedExercises.add(
                                    ExerciseLogEntry(
                                        exercise = selectedExercise,
                                        reps = draftReps,
                                        sets = draftSets
                                    )
                                )
                            },
                            onRemoveExercise = { index ->
                                if (index in loggedExercises.indices) {
                                    loggedExercises.removeAt(index)
                                }
                            },
                            notes = reviewerNotes,
                            onNotesChange = { reviewerNotes = it },
                            isReviewing = isReviewing,
                            reviewResult = reviewResult,
                            onReviewClick = ::runWorkoutReview
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachChatTabContent(
    messages: List<CoachChatMessage>,
    inputText: String,
    onInputChange: (String) -> Unit,
    isSending: Boolean,
    onSubmitPrompt: (String) -> Unit
) {
    val colors = RepDuelsColors()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        .clickable(enabled = !isSending) { onSubmitPrompt(prompt) }
                        .border(1.dp, colors.outline, RepDuelsShapes.Full),
                    shape = RepDuelsShapes.Full,
                    color = colors.surfaceVariant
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
                .heightIn(min = 180.dp, max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                val isOpenUi = !isUser && isOpenUIProgram(msg.content)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    if (isOpenUi) {
                        val openUiState = rememberOpenUIState()
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "COACH  ·  LIVE UI",
                                style = MonoSmall,
                                color = colors.onSurfaceVariant
                            )
                            OpenUIView(
                                response = msg.content,
                                isStreaming = false,
                                library = RepDuelsLibrary,
                                state = openUiState,
                                onAction = { event ->
                                    when (event) {
                                        is OpenUIActionEvent.ContinueConversation ->
                                            onSubmitPrompt(event.message)
                                        is OpenUIActionEvent.OpenUrl -> Unit
                                        is OpenUIActionEvent.Custom -> Unit
                                    }
                                },
                                onError = { errors ->
                                    errors.forEach {
                                        Log.w("OpenUI", "${it.code.wire} ${it.statementId ?: "-"}: ${it.message} ${it.hint ?: ""}")
                                    }
                                }
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .border(1.dp, colors.outline, RepDuelsShapes.Medium),
                            shape = RepDuelsShapes.Medium,
                            color = if (isUser) colors.surface else colors.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isUser) "YOU" else "COACH",
                                    style = MonoSmall,
                                    color = if (isUser) colors.onSurface else colors.onSurfaceVariant
                                )
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface
                                )
                            }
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
                onValueChange = onInputChange,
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
                    unfocusedBorderColor = colors.outline,
                    focusedTextColor = colors.onSurface,
                    unfocusedTextColor = colors.onSurface,
                    cursorColor = colors.primary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSubmitPrompt(inputText) }),
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RepDuelsShapes.Circle)
                    .background(if (inputText.isNotBlank() && !isSending) colors.primary else colors.surfaceVariant)
                    .border(1.dp, colors.outline, RepDuelsShapes.Circle)
                    .clickable(enabled = inputText.isNotBlank() && !isSending) {
                        onSubmitPrompt(inputText)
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

@Composable
private fun ExerciseReviewerTabContent(
    selectedExercise: ExerciseType,
    onSelectExercise: (ExerciseType) -> Unit,
    draftSets: Int,
    onDraftSetsChange: (Int) -> Unit,
    draftReps: Int,
    onDraftRepsChange: (Int) -> Unit,
    loggedExercises: List<ExerciseLogEntry>,
    onAddExercise: () -> Unit,
    onRemoveExercise: (Int) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    isReviewing: Boolean,
    reviewResult: CoachResult?,
    onReviewClick: () -> Unit
) {
    val colors = RepDuelsColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 480.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Movement Chips
        Text(
            text = "SELECT MOVEMENT",
            style = MonoSmall,
            color = colors.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExerciseType.entries.forEach { exercise ->
                val isSelected = selectedExercise == exercise
                Surface(
                    modifier = Modifier
                        .clip(RepDuelsShapes.Full)
                        .clickable { onSelectExercise(exercise) }
                        .border(1.dp, if (isSelected) colors.primary else colors.outline, RepDuelsShapes.Full),
                    shape = RepDuelsShapes.Full,
                    color = if (isSelected) colors.surface else colors.surfaceVariant
                ) {
                    Text(
                        text = exercise.label.uppercase(),
                        style = MonoSmall,
                        color = if (isSelected) colors.onSurface else colors.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Sets & Reps Steppers + Add Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperPill(
                label = "SETS",
                value = draftSets,
                onDecrement = { onDraftSetsChange(draftSets - 1) },
                onIncrement = { onDraftSetsChange(draftSets + 1) },
                modifier = Modifier.weight(1f)
            )
            StepperPill(
                label = "REPS",
                value = draftReps,
                onDecrement = { onDraftRepsChange((draftReps - 5).coerceAtLeast(1)) },
                onIncrement = { onDraftRepsChange(draftReps + 5) },
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RepDuelsShapes.Full)
                    .clickable(onClick = onAddExercise),
                shape = RepDuelsShapes.Full,
                color = colors.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add exercise",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "ADD",
                        style = MonoSmall,
                        color = colors.onPrimary
                    )
                }
            }
        }

        // Logged Exercises List
        if (loggedExercises.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "LOGGED WORKOUT (${loggedExercises.size})",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                loggedExercises.forEachIndexed { idx, entry ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RepDuelsShapes.Medium),
                        shape = RepDuelsShapes.Medium,
                        color = colors.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.exercise.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "${entry.sets} SETS × ${entry.reps} REPS",
                                    style = MonoSmall,
                                    color = colors.primary
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove exercise",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onRemoveExercise(idx) }
                            )
                        }
                    }
                }
            }
        }

        // Optional Notes
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            placeholder = {
                Text(
                    text = "Optional notes (fatigue, shoulder tightness, tempo)...",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            },
            maxLines = 2,
            shape = RepDuelsShapes.Medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceVariant,
                unfocusedContainerColor = colors.surfaceVariant,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outline,
                focusedTextColor = colors.onSurface,
                unfocusedTextColor = colors.onSurface,
                cursorColor = colors.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        PrimaryButton(
            label = if (isReviewing) "ANALYZING WORKOUT..." else "REVIEW MY WORKOUT ↗",
            onClick = onReviewClick,
            enabled = loggedExercises.isNotEmpty() && !isReviewing,
            loading = isReviewing,
            icon = Icons.Outlined.AutoAwesome,
            fullWidth = true
        )

        // Clean AI Insights Card
        if (reviewResult != null) {
            GalleryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COACH REVIEW",
                            style = MonoSmall,
                            color = colors.primary
                        )
                        StatusPill(
                            text = if (reviewResult.isFallback) "LOCAL INSIGHT" else "NVIDIA NIM",
                            containerColor = colors.surface,
                            contentColor = colors.onSurfaceVariant
                        )
                    }

                    Text(
                        text = reviewResult.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface
                    )

                    if (reviewResult.formTips.isNotEmpty()) {
                        MinimalDivider()
                        Text(
                            text = "FORM CUES",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        reviewResult.formTips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface
                            )
                        }
                    }

                    if (reviewResult.recoveryTip.isNotBlank()) {
                        MinimalDivider()
                        Text(
                            text = "RECOVERY",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = reviewResult.recoveryTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface
                        )
                    }

                    if (reviewResult.progressionTip.isNotBlank()) {
                        MinimalDivider()
                        Text(
                            text = "NEXT PROGRESSION",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = reviewResult.progressionTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperPill(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    Surface(
        modifier = modifier
            .height(48.dp)
            .border(1.dp, colors.outline, RepDuelsShapes.Full),
        shape = RepDuelsShapes.Full,
        color = colors.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Remove,
                contentDescription = "Decrease $label",
                tint = colors.onSurface,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onDecrement)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = value.toString(),
                    style = MonoMedium,
                    color = colors.onSurface
                )
            }
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "Increase $label",
                tint = colors.onSurface,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onIncrement)
            )
        }
    }
}

private fun isOpenUIProgram(text: String): Boolean =
    text.trimStart().startsWith("root =")

private fun buildWelcomeCoachProgram(profile: UserProfile?): String {
    val repsValue = profile?.totalReps ?: 0
    val eloValue = profile?.elo ?: 1000
    val rank = profile?.rankTitle?.ifBlank { "Silver" } ?: "Silver"
    return """
root = CoachScreen("Biomechanics Coach", [intro, stats, quickDrill])
intro = CoachText("Ask about strict 90° elbow depth, 90-second duel pacing, or plank alignment.", "body")
stats = CoachMetricRow([CoachMetric("ELO", "$eloValue", null, true), CoachMetric("RANK", "$rank", null, false), CoachMetric("REPS", "$repsValue", null, false)])
quickDrill = DuelDrillCard("Ranked Opener", "Ranked 90s", 45, "Open with 20 smooth reps, pause 3s in high plank, then hold 1.3s/rep.", @ToAssistant("Give me a 90s duel pacing plan"))
""".trim()
}

private fun buildLocalBiomechanicsTip(query: String, profile: UserProfile?): String {
    val q = query.lowercase()
    return when {
        "depth" in q || "90" in q -> """
root = CoachScreen("90° Depth Check", [metrics, card, nextBtn])
metrics = CoachMetricRow([CoachMetric("ELBOW", "≤95", "deg", true), CoachMetric("TUCK", "45", "deg", false), CoachMetric("PAUSE", "0.2", "s", false)])
card = FormCueCard("Fix Bottom Depth", ["Tuck elbows ~45° from your torso and lower until upper arms are parallel to the floor.", "Pause 0.2s at the bottom so the pose tracker registers full depth cleanly."], "tip")
nextBtn = Button("Build warmup for depth", @ToAssistant("Warmup protocol"))
""".trim()
        "pace" in q || "90s" in q || "speed" in q -> """
root = CoachScreen("90s Duel Pacing", [metrics, drill, cues])
metrics = CoachMetricRow([CoachMetric("OPEN", "20", "reps", true), CoachMetric("CADENCE", "1.3", "s/rep", false), CoachMetric("RESET", "3", "s", false)])
drill = DuelDrillCard("Cluster Split", "Ranked 90s", 50, "Open with 20 smooth reps in 25s, micro-breathe 3s in high plank, then hold 1.3s/rep.", @ToAssistant("Warmup protocol"))
cues = FormCueCard("Protect Lockout", ["Never cut elbow extension short under fatigue — partial reps are rejected."], "warning")
""".trim()
        "hip" in q || "sag" in q || "plank" in q -> """
root = CoachScreen("Plank Alignment", [metrics, card, nextBtn])
metrics = CoachMetricRow([CoachMetric("TARGET", ">150", "deg", true), CoachMetric("CUTOFF", "135", "deg", false)])
card = FormCueCard("Prevent Hip Sag", ["Squeeze glutes and brace ribs down before descending.", "Keep shoulder-hip-ankle alignment above 150° — dipping below 135° pauses rep tracking."], "warning")
nextBtn = Button("Check 90° depth next", @ToAssistant("Fix 90° depth"))
""".trim()
        "warm" in q -> """
root = CoachScreen("Pre-Duel Warmup", [plan])
plan = WorkoutPlanCard("3-Minute Calibration", "Prime wrists, scapulae, and camera framing before locking in.", [WorkoutSet("Wrist Circles", 1, 20, 15, "Slow controlled rotations"), WorkoutSet("Scapular Push-Ups", 1, 10, 20, "Keep elbows locked"), WorkoutSet("Eccentric Test Reps", 1, 5, 30, "3s lower in camera preview")], @ToAssistant("Give me a 90s duel pacing plan"))
""".trim()
        else -> {
            val eloNote = profile?.let { " At ${it.elo} ELO (${it.rankTitle}), consistency on full elbow lockout wins close 90s duels." } ?: ""
            """
root = CoachScreen("Form Fundamentals", [summary, card, drill])
summary = CoachText("Keep hands shoulder-width, drive cleanly to full arm extension (>152°) on every rep, and maintain a rigid plank line.$eloNote", "body")
card = FormCueCard("Key Targets", ["Lockout above 152° at the top of every rep.", "Maintain a straight shoulder-hip-ankle line throughout."], "good")
drill = DuelDrillCard("Baseline Check", "Casual 60s", 35, "Hold a steady 1.7s/rep rhythm and log zero rejected reps.", @ToAssistant("Fix 90° depth"))
""".trim()
        }
    }
}

