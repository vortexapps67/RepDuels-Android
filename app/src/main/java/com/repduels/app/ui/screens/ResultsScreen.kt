package com.repduels.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchRoom
import com.repduels.app.ui.theme.MonoFontFamily
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.Primary
import com.repduels.app.ui.theme.StoneBorder
import com.repduels.app.ui.theme.StoneMuted
import com.repduels.app.ui.theme.Success
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

@Composable
fun ResultsScreen(
    roomId: String,
    onRematch: () -> Unit,
    onReturnToDashboard: () -> Unit
) {
    val currentUid = FirebaseRepository.currentUser?.uid.orEmpty()
    var matchRoom by remember { mutableStateOf<MatchRoom?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(roomId) {
        isLoading = true
        try {
            val snapshot = FirebaseRepository.database
                .getReference("duels")
                .child(roomId)
                .get()
                .await()
            matchRoom = snapshot.getValue(MatchRoom::class.java)
        } catch (_: Exception) {
            matchRoom = null
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Primary)
            }
            return@Scaffold
        }

        val room = matchRoom
        val localPlayer = room?.participants?.get(currentUid)
        val opponent = room?.participants?.entries?.firstOrNull { it.key != currentUid }?.value

        val localReps = localPlayer?.reps ?: 0
        val opponentReps = opponent?.reps ?: 0
        val repDiff = abs(localReps - opponentReps)

        val isDraw = localReps == opponentReps
        val isWinner = !isDraw && (room?.winnerUid == currentUid || localReps > opponentReps)

        val headline = when {
            isDraw -> "DRAW"
            isWinner -> "VICTORY"
            else -> "DEFEAT"
        }
        val accentColor = when {
            isDraw -> Ochre
            isWinner -> Success
            else -> Primary
        }

        val durationSeconds = if (room?.startedAt != null && room.endedAt != null) {
            ((room.endedAt - room.startedAt) / 1000L).toInt().coerceAtLeast(1)
        } else {
            room?.durationSeconds ?: 60
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = headline,
                    tint = accentColor,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "MATCH COMPLETE",
                style = MaterialTheme.typography.labelSmall,
                color = StoneMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = headline,
                style = MaterialTheme.typography.displayLarge,
                color = accentColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Scoreboard Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, StoneBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScoreColumn(
                            label = localPlayer?.displayName?.ifBlank { "You" } ?: "You",
                            reps = localReps,
                            highlight = isWinner
                        )
                        Text(
                            text = "VS",
                            style = MaterialTheme.typography.titleMedium,
                            color = StoneMuted
                        )
                        ScoreColumn(
                            label = opponent?.displayName?.ifBlank { "Opponent" } ?: "Opponent",
                            reps = opponentReps,
                            highlight = !isWinner && !isDraw
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = StoneBorder)
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatItem(label = "DURATION", value = "${durationSeconds}s")
                        StatItem(
                            label = "REP DIFF",
                            value = if (isDraw) "0" else "+$repDiff"
                        )
                        StatItem(label = "ROOM", value = room?.code?.ifBlank { roomId.take(6) } ?: roomId.take(6))
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onRematch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("REMATCH", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onReturnToDashboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StoneBorder)
            ) {
                Icon(
                    Icons.Default.Home,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RETURN TO DASHBOARD",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ScoreColumn(
    label: String,
    reps: Int,
    highlight: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = reps.toString(),
            style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
            color = if (highlight) Primary else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "REPS",
            style = MaterialTheme.typography.labelSmall,
            color = StoneMuted
        )
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StoneMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
