package `fun`.octadevs.repduels.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `fun`.octadevs.repduels.ai.NvidiaAiCoach
import `fun`.octadevs.repduels.cv.ExerciseType
import `fun`.octadevs.repduels.cv.PushUpType
import `fun`.octadevs.repduels.ui.components.GalleryBadge
import `fun`.octadevs.repduels.ui.theme.PillShape
import `fun`.octadevs.repduels.ui.theme.RepDuelsColors

data class SessionResultData(
    val isOnline: Boolean,
    val pushupType: PushUpType,
    val exerciseType: ExerciseType = ExerciseType.fromPushUpType(pushupType),
    val myReps: Int,
    val durationSeconds: Int,
    val avgAlignment: Float,
    val opponentUsername: String? = null,
    val opponentReps: Int? = null,
    val won: Boolean? = null,
    val isDraw: Boolean = false
)

@Composable
fun ResultsScreen(
    result: SessionResultData,
    aiCoachEnabled: Boolean = true,
    nvidiaApiKey: String = "",
    onDoneToArena: () -> Unit,
    onTrainAgain: () -> Unit,
    onViewLeaderboard: () -> Unit
) {
    var aiVerdict by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(result) {
        if (aiCoachEnabled) {
            NvidiaAiCoach.getFormVerdict(
                exerciseName = result.exerciseType.displayName,
                reps = result.myReps,
                durationSeconds = result.durationSeconds,
                formPct = (result.avgAlignment * 100).toInt(),
                userApiKey = nvidiaApiKey
            ).onSuccess { verdict ->
                aiVerdict = verdict
            }
        }
    }
    val headline = when {
        !result.isOnline -> "SESSION RECORDED"
        result.isDraw -> "GALLERY DRAW"
        result.won == true -> "VICTORY"
        else -> "DEFEAT"
    }
    val accent = when {
        !result.isOnline -> RepDuelsColors.Success
        result.isDraw -> RepDuelsColors.Ochre
        result.won == true -> RepDuelsColors.Success
        else -> RepDuelsColors.PrimaryVermilion
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RepDuelsColors.Espresso)
            .statusBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.5.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (result.isOnline) Icons.Outlined.EmojiEvents else Icons.Outlined.CheckCircle,
                contentDescription = headline,
                tint = accent,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        GalleryBadge(
            text = if (result.isOnline) "ONLINE 1V1 DUEL" else "${result.pushupType.name} PRACTICE",
            accentColor = accent
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = headline,
            style = MaterialTheme.typography.displayMedium,
            color = RepDuelsColors.Alabaster
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(RepDuelsColors.EspressoSurface)
                .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(24.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (result.isOnline && result.opponentUsername != null && result.opponentReps != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("YOU", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${result.myReps}",
                            style = MaterialTheme.typography.displayLarge,
                            color = RepDuelsColors.Alabaster
                        )
                    }
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelLarge,
                        color = RepDuelsColors.PrimaryVermilion
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(result.opponentUsername.uppercase(), style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${result.opponentReps}",
                            style = MaterialTheme.typography.displayLarge,
                            color = RepDuelsColors.AlabasterMuted
                        )
                    }
                }
            } else {
                Text("VERIFIED REPS", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${result.myReps}",
                    style = MaterialTheme.typography.displayLarge,
                    color = RepDuelsColors.Alabaster
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = RepDuelsColors.EspressoBorder)
            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DURATION", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format("%02d:%02d", result.durationSeconds / 60, result.durationSeconds % 60),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("AVG FORM", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${(result.avgAlignment * 100).toInt()}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = RepDuelsColors.Ochre
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!aiVerdict.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RepDuelsColors.EspressoSurface)
                    .border(1.dp, RepDuelsColors.Success.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("AI FORM COACH", style = MaterialTheme.typography.labelSmall, color = RepDuelsColors.Success)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = aiVerdict.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RepDuelsColors.Alabaster,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }

        Button(
            onClick = onDoneToArena,
            shape = PillShape,
            colors = ButtonDefaults.buttonColors(containerColor = RepDuelsColors.PrimaryVermilion),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("RETURN TO ARENA", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onTrainAgain,
                shape = PillShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AGAIN", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onViewLeaderboard,
                shape = PillShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Outlined.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("BOARD", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
