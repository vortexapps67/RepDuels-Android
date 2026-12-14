package com.repduels.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FillViewport
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verifier.click
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.ContentColor
import androidx.compose.ui.draw.opacity
import androidx.compose.ui.element.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.repduels.app.ui.components.*
import com.repduels.app.ui.theme.RepDuelsTheme

@Composable
fun CoachChatScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    showTypingIndicator: Boolean = true
) {
    // Header with frosted glass
    GlassHeader(
        title = "AI Coach",
        showBack = true,
        onBack = onNavigateBack
    )

    // Chat message area
    BoxWithConstraints(
        minWidth = dp(360),
        minHeight = dp(640)
    ) {
        // Scrollable message column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Sample messages
            items(8) { index ->
                ChatMessage(
                    isUser = index % 2 == 0,
                    message = when (index) {
                        0 -> "Hey! I'm ready for my workout. What should I focus on today?"
                        1 -> "Great! Let's start with some dynamic stretches to warm up. Your shoulders look a bit tight from yesterday's session."
                        2 -> "How about we focus on leg strength today? I can design a great lower body routine for you."
                        3 -> "Perfect! I'll create a 30-minute leg workout with squats, lunges, and calf raises."
                        4 -> "Just finished! How did I do? Any feedback on my form?"
                        5 -> "Your form looked great! Your squat depth improved by 15% since last week."
                        6 -> "Really? What should I work on next?"
                        7 -> "Let's work on your core stability. I can add some planks and Russian twists to your routine."
                        else -> "Keep pushing!"
                    },
                    time = "${8 - index}h ago"
                )
            }
        }

        // Input area at bottom
        if (showTypingIndicator) {
            TypingIndicator()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(RepDuelsColors.FrostBackground)
                .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(24.dp))
                .padding(bottom 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Message input field
            OutlinedTextField(
                value = "",
                onValueChange = { /* handle input */ },
                placeholder = "Type a prompt...",
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .background(RepDuelsColors.FrostBackground)
                    .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(12.dp)),
                label = { Text(text = "Message", color = RepDuelsColors.Grey) },
                visualTransformation = PasswordVisualTransformation(),
            )

            // Send button
            Spacer(modifier = Modifier.width(8.dp))
            CircleSendButton()
        }
    }
}

@Composable
fun ChatMessage(
    isUser: Boolean,
    message: String,
    time: String
) {
    // Message bubble with glass effect
    val bubbleColor = if (isUser) RepDuelsColors.Obsidian else RepDuelsColors.FrostElevated
    val tailColor = if (isUser) RepDuelsColors.Obsidian else RepDuelsColors.Slate

    GlassCard(
        modifier = Modifier
            .width(280.dp)
            .maxWidth(dp(0.8) * LocalContext.current density),
        elevation = 2.dp,
        backgroundColor = bubbleColor,
        borderColor = bubbleColor.copy(alpha = 0.3f),
        shape = if (isUser) RoundedCornerShape(16.dp, 4.dp, 16.dp, 16.dp)
            else RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
    ) {
        Text(
            text = message,
            style = TextStyle(
                color = if (isUser) RepDuelsColors.Snow else RepDuelsColors.Obsidian,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            ),
            maxLines = 5,
            overflow = OverflowClip,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
fun TypingIndicator() {
    Row(
        modifier = Modifier
            .width(280.dp)
            .height(20.dp)
            .background(RepDuelsColors.FrostBackground)
            .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(12.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Three typing dots
        items(3) { index ->
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(6.dp)
                    .background(RepDuelsColors.Grey)
                    .background(RepDuelsColors.FrostElevated, RoundedCornerShape(3.dp))
                    .offset(x = index.toFloat() * 8.dp)
                    .animateFloatAsState(
                        targetValue = if (index == 1) 4f else 0f,
                        animationSpec = tween(
                            durationMillis = 1500,
                            easing = LinearOutSlowInEasing
                        ).repeatable(
                            count = InfiniteRepeatable,
                            tweenDurationMillis = 1500,
                            tweenEasing = LinearOutInEasing
                        )
                    ),
                content = {}
            )
        }
    }
}

@Composable
fun CircleSendButton() {
    // Circle button with frost effect
    Box(
        modifier = Modifier
            .width(40.dp)
            .height(40.dp)
            .background(RepDuelsColors.FrostBackground)
            .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = { /* send message */ }),
        content = {}
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.filled.Send,
            contentDescription = null,
            tint = RepDuelsColors.Obsidian,
            modifier = Modifier.size(20.dp)
        )
    }
}