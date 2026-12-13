package `fun`.octadevs.repduels.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import `fun`.octadevs.repduels.ai.NvidiaAiCoach
import `fun`.octadevs.repduels.data.BodyProfile
import `fun`.octadevs.repduels.ui.components.GalleryBadge
import `fun`.octadevs.repduels.ui.theme.PillShape
import `fun`.octadevs.repduels.ui.theme.RepDuelsColors
import kotlinx.coroutines.launch
import java.util.Locale

private data class ChatMessage(
    val isUser: Boolean,
    val text: String
)

private val QUICK_PROMPTS = listOf(
    "Swap my breakfast for high protein",
    "Can I eat rice at dinner?",
    "Best pre-workout snack?",
    "How to hit my daily protein goal?"
)

@Composable
fun CoachChatScreen(
    bodyProfile: BodyProfile?,
    savedDietPlan: String?,
    nvidiaApiKey: String,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                isUser = false,
                text = if (bodyProfile != null) {
                    "Hey! I'm your RepDuels AI Diet Coach. I know your ${bodyProfile.weightKg.toInt()}kg / ${bodyProfile.heightCm.toInt()}cm profile and your slim timeline. Ask me anything about your meals, swaps, or macros!"
                } else {
                    "Hey! I'm your RepDuels AI Diet Coach. Ask me anything about nutrition, fat-loss meals, protein targets, or workout recovery!"
                }
            )
        )
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun sendQuestion(rawQuestion: String) {
        val question = rawQuestion.trim()
        if (question.isEmpty() || isSending) return

        inputText = ""
        messages.add(ChatMessage(isUser = true, text = question))
        isSending = true

        val profileSummary = if (bodyProfile != null) {
            String.format(
                Locale.US,
                "Gender=%s, Age=%d, Weight=%.1fkg, Height=%.0fcm, BMI=%.1f, Timeline=%s",
                bodyProfile.gender.label,
                bodyProfile.age,
                bodyProfile.weightKg,
                bodyProfile.heightCm,
                bodyProfile.bmi(),
                bodyProfile.timelineHeadline()
            )
        } else {
            "Not calibrated yet"
        }

        val historyPairs = messages.dropLast(1).map { msg ->
            (if (msg.isUser) "user" else "assistant") to msg.text
        }

        scope.launch {
            NvidiaAiCoach.askDietCoach(
                question = question,
                bodyProfileSummary = profileSummary,
                currentDietPlan = savedDietPlan,
                history = historyPairs,
                userApiKey = nvidiaApiKey
            ).onSuccess { reply ->
                messages.add(ChatMessage(isUser = false, text = reply))
            }.onFailure { err ->
                messages.add(
                    ChatMessage(
                        isUser = false,
                        text = "Coach couldn't reach AI service (${err.message ?: "network error"}). Please try again."
                    )
                )
            }
            isSending = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RepDuelsColors.Espresso)
            .statusBarsPadding()
            .imePadding()
            .padding(bottom = 94.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = RepDuelsColors.PrimaryVermilion,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("AI DIET COACH", style = MaterialTheme.typography.labelSmall, color = RepDuelsColors.PrimaryVermilion)
                    Text("Nutrition Q&A", style = MaterialTheme.typography.headlineMedium, color = RepDuelsColors.Alabaster)
                }
            }
            GalleryBadge(
                text = if (savedDietPlan != null) "DIET SYNCED" else "READY",
                accentColor = RepDuelsColors.Success,
                dotColor = RepDuelsColors.Success
            )
        }

        // Quick Starter Prompts
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(QUICK_PROMPTS) { prompt ->
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(RepDuelsColors.EspressoSurface)
                        .border(1.dp, RepDuelsColors.EspressoBorder, PillShape)
                        .clickable(enabled = !isSending) { sendQuestion(prompt) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RepDuelsColors.AlabasterMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chat Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                    bottomEnd = if (msg.isUser) 4.dp else 18.dp
                                )
                            )
                            .background(
                                if (msg.isUser) RepDuelsColors.PrimaryVermilion else RepDuelsColors.EspressoSurface
                            )
                            .border(
                                1.dp,
                                if (msg.isUser) RepDuelsColors.PrimaryVermilion else RepDuelsColors.EspressoBorder,
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                    bottomEnd = if (msg.isUser) 4.dp else 18.dp
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = RepDuelsColors.Alabaster
                        )
                    }
                }
            }

            if (isSending) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = RepDuelsColors.PrimaryVermilion
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Coach is thinking...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RepDuelsColors.AlabasterMuted
                        )
                    }
                }
            }
        }

        // Message Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask about your diet or meals...") },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RepDuelsColors.PrimaryVermilion,
                    unfocusedBorderColor = RepDuelsColors.EspressoBorder,
                    focusedTextColor = RepDuelsColors.Alabaster,
                    unfocusedTextColor = RepDuelsColors.Alabaster,
                    focusedContainerColor = RepDuelsColors.EspressoSurface,
                    unfocusedContainerColor = RepDuelsColors.EspressoSurface
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = { sendQuestion(inputText) },
                enabled = inputText.isNotBlank() && !isSending,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        if (inputText.isNotBlank() && !isSending) RepDuelsColors.PrimaryVermilion
                        else RepDuelsColors.EspressoSurface
                    )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = "Send",
                    tint = RepDuelsColors.Alabaster
                )
            }
        }
    }
}
