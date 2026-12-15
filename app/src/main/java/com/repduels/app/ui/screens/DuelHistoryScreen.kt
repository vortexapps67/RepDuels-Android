package com.repduels.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchResult
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.WorkoutSession
import com.repduels.app.ui.components.EmptyState
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

private data class DayRepBar(
    val dayInitial: String,
    val reps: Int,
    val isToday: Boolean
)

@Composable
fun DuelHistoryScreen(
    onQueueDuel: () -> Unit,
    onRematch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val scope = rememberCoroutineScope()
    val prefs by PreferencesRepository.preferences.collectAsState()

    var matches by remember { mutableStateOf<List<MatchResult>>(emptyList()) }
    var workouts by remember { mutableStateOf<List<WorkoutSession>>(emptyList()) }
    var unsyncedCount by remember { mutableStateOf(0) }
    var isSyncing by remember { mutableStateOf(false) }

    val uid = FirebaseRepository.currentUser?.uid

    suspend fun loadTelemetry() {
        val localMatches = PreferencesRepository.getLocalMatches()
        val localWorkouts = PreferencesRepository.getLocalWorkouts()
        unsyncedCount = PreferencesRepository.getUnsyncedWorkouts().size

        if (!uid.isNullOrBlank()) {
            val remoteMatches = runCatching { FirebaseRepository.getRecentMatches(uid, limit = 30) }
                .getOrDefault(emptyList())
            val remoteWorkouts = runCatching { FirebaseRepository.getUserWorkouts(uid, limit = 30) }
                .getOrDefault(emptyList())
            matches = (remoteMatches + localMatches)
                .distinctBy { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
                .sortedByDescending { it.timestamp }
            workouts = (remoteWorkouts + localWorkouts)
                .distinctBy { it.id.ifBlank { it.createdAt.toString() } }
                .sortedByDescending { it.createdAt }
        } else {
            matches = localMatches
                .distinctBy { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
                .sortedByDescending { it.timestamp }
            workouts = localWorkouts
                .distinctBy { it.id.ifBlank { it.createdAt.toString() } }
                .sortedByDescending { it.createdAt }
        }
    }

    LaunchedEffect(uid) {
        loadTelemetry()
    }

    val avgForm = remember(matches, workouts) {
        val scores = matches.map { it.formScore } + workouts.map { it.avgFormScore }
        if (scores.isEmpty()) 0 else scores.average().roundToInt()
    }

    val (dayBars, sevenDayTotal, priorSevenDayTotal) = remember(matches, workouts) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val repsByDate = mutableMapOf<LocalDate, Int>()

        matches.forEach { m ->
            if (m.timestamp > 0L) {
                val date = Instant.ofEpochMilli(m.timestamp).atZone(zone).toLocalDate()
                repsByDate[date] = (repsByDate[date] ?: 0) + m.playerReps
            }
        }
        workouts.forEach { w ->
            if (w.createdAt > 0L) {
                val date = Instant.ofEpochMilli(w.createdAt).atZone(zone).toLocalDate()
                repsByDate[date] = (repsByDate[date] ?: 0) + w.reps
            }
        }

        val bars = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val label = date.dayOfWeek.name.take(1)
            DayRepBar(
                dayInitial = label,
                reps = repsByDate[date] ?: 0,
                isToday = offset == 0
            )
        }
        val currentSum = bars.sumOf { it.reps }
        val priorSum = (7..13).sumOf { offset ->
            val date = today.minusDays(offset.toLong())
            repsByDate[date] ?: 0
        }
        Triple(bars, currentSum, priorSum)
    }

    val weekDeltaLabel = remember(sevenDayTotal, priorSevenDayTotal) {
        when {
            priorSevenDayTotal > 0 -> {
                val pct = (((sevenDayTotal - priorSevenDayTotal).toFloat() / priorSevenDayTotal) * 100f).roundToInt()
                val sign = if (pct >= 0) "+" else ""
                "$sign$pct% VS LAST WK"
            }
            sevenDayTotal > 0 -> "${sevenDayTotal} THIS WK"
            else -> "NO LOGS YET"
        }
    }

    val formattedSevenDay = NumberFormat.getIntegerInstance(Locale.US).format(sevenDayTotal)
    val totalDuels = matches.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TELEMETRY LOG · $totalDuels DUELS",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildAnnotatedString {
                        append("Duel ")
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.primary)) {
                            append("Analytics")
                        }
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onBackground
                )
            }
            StatusPill(
                text = "$avgForm% FORM",
                containerColor = colors.inverseSurface,
                contentColor = colors.inverseOnSurface
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outline)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 7-Day Verified Reps Canvas Chart Card
            item(key = "chart_card") {
                GalleryCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "7-DAY VERIFIED REPS",
                                    style = MonoSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$formattedSevenDay Reps",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.onSurface
                                )
                            }
                            Text(
                                text = weekDeltaLabel,
                                style = MonoSmall,
                                color = if (sevenDayTotal > 0) colors.primary else colors.onSurfaceVariant
                            )
                        }

                        MinimalDivider()

                        SevenDayBarChart(bars = dayBars)
                    }
                }
            }

            // Primary Action CTA
            item(key = "queue_cta") {
                PrimaryButton(
                    label = "QUEUE RANKED DUEL NOW ↗",
                    onClick = onQueueDuel
                )
            }

            // Match Log Header + Sync Control
            item(key = "match_log_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MATCH LOG",
                        style = MonoSmall,
                        color = colors.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val syncText = when {
                            isSyncing -> "SYNCING..."
                            unsyncedCount > 0 -> "$unsyncedCount PENDING · SYNC NOW"
                            prefs.onlineMode && FirebaseRepository.isConfigured -> "● ONLINE SYNCED"
                            else -> "○ OFFLINE CACHE"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RepDuelsShapes.Full)
                                .clickable(enabled = !isSyncing && !uid.isNullOrBlank() && FirebaseRepository.isConfigured) {
                                    scope.launch {
                                        isSyncing = true
                                        if (!uid.isNullOrBlank()) {
                                            FirebaseRepository.syncPendingWorkouts(uid)
                                            loadTelemetry()
                                        }
                                        isSyncing = false
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (unsyncedCount > 0) {
                                    Icon(
                                        imageVector = Icons.Outlined.Sync,
                                        contentDescription = "Sync Pending Workouts",
                                        tint = colors.primary,
                                        modifier = Modifier.height(14.dp)
                                    )
                                }
                                Text(
                                    text = syncText,
                                    style = MonoSmall,
                                    color = if (unsyncedCount > 0 || (prefs.onlineMode && FirebaseRepository.isConfigured)) {
                                        colors.primary
                                    } else {
                                        colors.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (matches.isEmpty() && workouts.isEmpty()) {
                item(key = "empty_log") {
                    GalleryCard {
                        EmptyState(
                            icon = Icons.Outlined.FitnessCenter,
                            title = "No duels recorded yet",
                            subtitle = "Queue a 90-second ranked duel or solo session to build your telemetry log."
                        )
                    }
                }
            } else {
                items(
                    items = matches,
                    key = { "m_${it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } }}" }
                ) { match ->
                    DuelLogRow(
                        match = match,
                        onRematch = onRematch
                    )
                }

                if (workouts.isNotEmpty()) {
                    item(key = "solo_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "SOLO SESSIONS (${workouts.size})",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    items(
                        items = workouts.take(10),
                        key = { "w_${it.id.ifBlank { it.createdAt.toString() }}" }
                    ) { workout ->
                        SoloWorkoutRow(workout = workout)
                    }
                }
            }
        }
    }
}

@Composable
private fun SevenDayBarChart(bars: List<DayRepBar>) {
    val colors = RepDuelsColors()
    val maxReps = remember(bars) { (bars.maxOfOrNull { it.reps } ?: 0).coerceAtLeast(1) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        ) {
            val count = bars.size.coerceAtLeast(1)
            val gapPx = 10.dp.toPx()
            val barWidth = ((size.width - gapPx * (count - 1)) / count).coerceAtLeast(6f)
            val maxBarHeight = size.height - 6.dp.toPx()

            bars.forEachIndexed { index, bar ->
                val x = index * (barWidth + gapPx)
                val barColor = when {
                    bar.reps == 0 -> colors.outline.copy(alpha = 0.55f)
                    bar.isToday || bar.reps >= maxReps * 0.75f -> colors.primary
                    else -> colors.inverseSurface
                }
                val barHeight = if (bar.reps == 0) {
                    6.dp.toPx()
                } else {
                    ((bar.reps.toFloat() / maxReps.toFloat()) * maxBarHeight).coerceAtLeast(10.dp.toPx())
                }
                val topY = size.height - barHeight
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, topY),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            bars.forEach { bar ->
                Text(
                    text = bar.dayInitial,
                    style = MonoSmall,
                    color = if (bar.isToday) colors.primary else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DuelLogRow(
    match: MatchResult,
    onRematch: () -> Unit
) {
    val colors = RepDuelsColors()
    val opponentHandle = remember(match.opponentName) {
        val clean = match.opponentName.trim().ifBlank { "OPPONENT" }
        if (clean.startsWith("@")) clean.uppercase() else "@${clean.uppercase()}"
    }
    val deltaPrefix = if (match.eloDelta >= 0) "+" else ""
    val paceLabel = if (match.peakPaceRpm > 0) "${match.peakPaceRpm} RPM" else "${match.formScore}% FORM"

    GalleryCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = "VS $opponentHandle",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${match.playerReps}–${match.opponentReps} · $paceLabel · $deltaPrefix${match.eloDelta} ELO",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val btnBg = if (match.won) colors.inverseSurface else colors.background
            val btnFg = if (match.won) colors.inverseOnSurface else colors.onSurface
            Box(
                modifier = Modifier
                    .clip(RepDuelsShapes.Full)
                    .background(btnBg)
                    .then(
                        if (!match.won) Modifier.border(1.dp, colors.outline, RepDuelsShapes.Full)
                        else Modifier
                    )
                    .clickable(onClick = onRematch)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "REMATCH ↻",
                    style = MonoSmall,
                    color = btnFg
                )
            }
        }
    }
}

@Composable
private fun SoloWorkoutRow(workout: WorkoutSession) {
    val colors = RepDuelsColors()
    GalleryCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SOLO · ${workout.exercise.uppercase()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Text(
                    text = "${workout.reps} REPS · ${workout.avgFormScore}% FORM · ${workout.durationSeconds}S",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
            }
            StatusPill(
                text = if (workout.synced) "SYNCED" else "LOCAL",
                containerColor = colors.background,
                contentColor = if (workout.synced) Color(0xFF22C55E) else Color(0xFFF59E0B)
            )
        }
    }
}

