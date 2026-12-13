package `fun`.octadevs.repduels.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `fun`.octadevs.repduels.data.AuthUser
import `fun`.octadevs.repduels.data.BodyProfile
import `fun`.octadevs.repduels.data.OnlineMatchSummary
import `fun`.octadevs.repduels.data.PracticeSessionLog
import `fun`.octadevs.repduels.data.PracticeStats
import `fun`.octadevs.repduels.ui.components.GalleryBadge
import `fun`.octadevs.repduels.ui.theme.PillShape
import `fun`.octadevs.repduels.ui.theme.RepDuelsColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    currentUser: AuthUser?,
    bodyProfile: BodyProfile?,
    practiceStats: PracticeStats,
    practiceLogs: List<PracticeSessionLog>,
    recentOnlineMatches: List<OnlineMatchSummary>,
    onEditBodyProfile: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayName = currentUser?.username?.takeIf { it.isNotBlank() }
        ?: bodyProfile?.name?.takeIf { it.isNotBlank() }
        ?: "RepDuels Athlete"
    val initials = displayName.trim().take(2).uppercase()
    val onlineWins = recentOnlineMatches.count { it.won == true }
    val totalReps = practiceStats.totalRepsByExercise.values.sum()
        .coerceAtLeast(practiceStats.totalNormalReps + practiceStats.totalKneeReps)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(RepDuelsColors.Espresso)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ATHLETE DOSSIER",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepDuelsColors.Violet
                    )
                    Text(
                        text = "Your Profile",
                        style = MaterialTheme.typography.displayMedium
                    )
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = PillShape
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SETTINGS", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Identity Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(RepDuelsColors.EspressoSurface)
                    .border(1.dp, RepDuelsColors.BurntClay.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(RepDuelsColors.BurntClay),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleLarge,
                        color = RepDuelsColors.ClassicLinen,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = RepDuelsColors.Alabaster
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GalleryBadge(
                            text = if (currentUser != null) currentUser.country.uppercase() else "LOCAL MODE",
                            dotColor = if (currentUser != null) RepDuelsColors.Success else RepDuelsColors.Ochre
                        )
                        if (practiceStats.currentStreakDays > 0) {
                            GalleryBadge(
                                text = "${practiceStats.currentStreakDays}D STREAK",
                                dotColor = RepDuelsColors.Ochre
                            )
                        }
                    }
                }
            }
        }

        // Multicolour Lifetime Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatCard(
                    label = "TOTAL REPS",
                    value = totalReps.toString(),
                    accent = RepDuelsColors.BurntClay,
                    modifier = Modifier.weight(1f)
                )
                ProfileStatCard(
                    label = "SESSIONS",
                    value = practiceStats.totalSessions.toString(),
                    accent = RepDuelsColors.ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                ProfileStatCard(
                    label = "DUEL WINS",
                    value = onlineWins.toString(),
                    accent = RepDuelsColors.Success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Body Metrics Summary
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(RepDuelsColors.EspressoSurface)
                    .border(1.dp, RepDuelsColors.Success.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BODY & SLIM PROFILE",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepDuelsColors.Success
                    )
                    OutlinedButton(
                        onClick = onEditBodyProfile,
                        shape = PillShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("EDIT", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (bodyProfile != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("AGE / GENDER", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "${bodyProfile.age} yrs · ${bodyProfile.gender.label}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("HEIGHT / WEIGHT", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "${bodyProfile.heightCm.toInt()} cm · ${String.format(Locale.US, "%.1f", bodyProfile.weightKg)} kg",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    Text(
                        text = "BMI ${String.format(Locale.US, "%.1f", bodyProfile.bmi())} · ${bodyProfile.timelineHeadline()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RepDuelsColors.AlabasterMuted
                    )
                } else {
                    Text(
                        text = "Add your age, weight, height, and gender to unlock your slim-trim estimate and personalized diet plan.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Account & Leaderboard Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenAuth,
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RepDuelsColors.ElectricBlue,
                        contentColor = RepDuelsColors.ClassicLinen
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentUser == null) "SIGN IN" else "ACCOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepDuelsColors.ClassicLinen
                    )
                }
                Button(
                    onClick = onOpenLeaderboard,
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RepDuelsColors.Ochre,
                        contentColor = RepDuelsColors.ObsidianBlack
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LEADERBOARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepDuelsColors.ObsidianBlack
                    )
                }
            }
        }

        // Recent Sessions
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = RepDuelsColors.Ochre,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "RECENT TRAINING LOG",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepDuelsColors.Ochre
                )
            }
        }

        if (practiceLogs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RepDuelsColors.EspressoSurface)
                        .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "No workouts recorded yet. Head to Workouts to log your first verified set.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(practiceLogs.take(6)) { log ->
                val dateText = SimpleDateFormat("MMM d · h:mm a", Locale.US).format(Date(log.timestampMs))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RepDuelsColors.EspressoSurface)
                        .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.FitnessCenter,
                            contentDescription = null,
                            tint = RepDuelsColors.BurntClay,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(log.exerciseType.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(dateText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Text(
                        text = "${log.reps} REPS",
                        style = MaterialTheme.typography.labelLarge,
                        color = RepDuelsColors.Success
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(RepDuelsColors.EspressoSurface)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        Text(value, style = MaterialTheme.typography.displayMedium, color = RepDuelsColors.Alabaster)
    }
}
