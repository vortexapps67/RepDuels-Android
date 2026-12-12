package com.repduels.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.multiplayer.MatchmakingManager
import com.repduels.app.multiplayer.MatchmakingState
import com.repduels.app.ui.theme.MonoFontFamily
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.Primary
import com.repduels.app.ui.theme.StoneBorder
import com.repduels.app.ui.theme.StoneMuted
import com.repduels.app.ui.theme.Success
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class DuelMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationLabel: String,
    val icon: ImageVector
) {
    RANKED(
        id = "ranked",
        title = "Ranked Duel",
        subtitle = "60s 1v1 pushup battle. ELO rating on the line.",
        durationLabel = "60s • ELO",
        icon = Icons.Default.EmojiEvents
    ),
    CASUAL(
        id = "casual",
        title = "Casual Spar",
        subtitle = "60s unrated match. Warm up or test your form.",
        durationLabel = "60s • Unrated",
        icon = Icons.Default.FitnessCenter
    ),
    BLITZ(
        id = "blitz",
        title = "Blitz Sprint",
        subtitle = "30s all-out rep sprint. Pure speed and endurance.",
        durationLabel = "30s • Sprint",
        icon = Icons.Default.Bolt
    )
}

@Composable
fun MatchmakingScreen(
    onNavigateBack: () -> Unit,
    onMatchFound: (roomId: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val matchmakingManager = remember { MatchmakingManager() }

    var selectedMode by remember { mutableStateOf(DuelMode.RANKED) }
    var isSearching by remember { mutableStateOf(false) }
    var searchSeconds by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf("Choose your arena mode") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Elapsed search timer
    LaunchedEffect(isSearching) {
        if (isSearching) {
            searchSeconds = 0
            while (isSearching) {
                delay(1000L)
                searchSeconds++
            }
        }
    }

    // Listen for match found from Firebase RTDB queue
    LaunchedEffect(isSearching) {
        if (!isSearching) return@LaunchedEffect
        val user = FirebaseRepository.currentUser
        if (user == null) {
            errorMessage = "Please sign in before entering matchmaking."
            isSearching = false
            return@LaunchedEffect
        }

        val profile = try {
            FirebaseRepository.getUserProfile(user.uid)
        } catch (_: Exception) {
            null
        } ?: UserProfile(
            uid = user.uid,
            displayName = user.displayName ?: "Athlete",
            elo = 1000
        )

        try {
            matchmakingManager.joinQueueAndObserveMatch(profile).collectLatest { state ->
                when (state) {
                    is MatchmakingState.Matched -> {
                        statusMessage = "Opponent found! Entering arena..."
                        isSearching = false
                        onMatchFound(state.roomId)
                    }
                    is MatchmakingState.Error -> {
                        errorMessage = state.message
                        isSearching = false
                    }
                    else -> {}
                }
            }
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Matchmaking connection failed."
            isSearching = false
        }
    }

    // Clean up queue if user leaves screen
    DisposableEffect(Unit) {
        onDispose {
            if (isSearching) {
                val uid = FirebaseRepository.currentUser?.uid
                if (uid != null) {
                    scope.launch {
                        runCatching { matchmakingManager.leaveQueue(uid) }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (isSearching) {
                            val uid = FirebaseRepository.currentUser?.uid
                            if (uid != null) {
                                scope.launch { runCatching { matchmakingManager.leaveQueue(uid) } }
                            }
                            isSearching = false
                        }
                        onNavigateBack()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "MATCHMAKING",
                        style = MaterialTheme.typography.labelSmall,
                        color = Primary
                    )
                    Text(
                        text = "Find an Opponent",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (!isSearching) {
                // Mode Selection
                Text(
                    text = "SELECT DUEL MODE",
                    style = MaterialTheme.typography.labelMedium,
                    color = StoneMuted
                )
                Spacer(modifier = Modifier.height(12.dp))

                DuelMode.entries.forEach { mode ->
                    val isSelected = selectedMode == mode
                    ModeCard(
                        mode = mode,
                        selected = isSelected,
                        onClick = {
                            selectedMode = mode
                            errorMessage = null
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                AnimatedVisibility(visible = errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        errorMessage = null
                        statusMessage = "Searching ${selectedMode.title} queue..."
                        isSearching = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "FIND ${selectedMode.title.uppercase()}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                // Searching Animation State
                SearchingView(
                    mode = selectedMode,
                    elapsedSeconds = searchSeconds,
                    statusMessage = statusMessage,
                    onCancel = {
                        val uid = FirebaseRepository.currentUser?.uid
                        if (uid != null) {
                            scope.launch { runCatching { matchmakingManager.leaveQueue(uid) } }
                        }
                        isSearching = false
                        statusMessage = "Choose your arena mode"
                    }
                )
            }
        }
    }
}

@Composable
private fun ModeCard(
    mode: DuelMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) Primary else StoneBorder
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = mode.icon,
                    contentDescription = mode.title,
                    tint = if (selected) Primary else StoneMuted,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = mode.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Primary else Ochre
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StoneMuted
                )
            }
        }
    }
}

@Composable
private fun SearchingView(
    mode: DuelMode,
    elapsedSeconds: Int,
    statusMessage: String,
    onCancel: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(180.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(Primary.copy(alpha = 0.10f))
                    .border(1.dp, Primary.copy(alpha = 0.35f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = mode.icon,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = statusMessage,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        Text(
            text = String.format("%02d:%02d", mins, secs),
            style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
            color = Primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Queue: ${mode.title} • Live RTDB",
            style = MaterialTheme.typography.labelSmall,
            color = Success
        )

        Spacer(modifier = Modifier.height(40.dp))

        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, StoneBorder)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cancel",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "CANCEL SEARCH",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
