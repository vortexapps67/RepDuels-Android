package `fun`.octadevs.repduels.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `fun`.octadevs.repduels.ai.NvidiaAiCoach
import `fun`.octadevs.repduels.data.BodyProfile
import `fun`.octadevs.repduels.data.DietPreference
import `fun`.octadevs.repduels.data.WeightEntry
import `fun`.octadevs.repduels.ui.components.GalleryBadge
import `fun`.octadevs.repduels.ui.theme.PillShape
import `fun`.octadevs.repduels.ui.theme.RepDuelsColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TrackerScreen(
    bodyProfile: BodyProfile?,
    weightLogs: List<WeightEntry>,
    savedDietPlan: String?,
    dietPreference: DietPreference = DietPreference.VEG_ONLY,
    nvidiaApiKey: String,
    onEditBodyProfile: () -> Unit,
    onUpdateAthleteName: (String) -> Unit = {},
    onUpdateDietPreference: (DietPreference) -> Unit = {},
    onLogWeight: (Float) -> Unit,
    onSaveDietPlan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var nameInput by remember(bodyProfile?.name) { mutableStateOf(bodyProfile?.name ?: "") }
    var nameSaved by remember { mutableStateOf(false) }
    var dietMenuExpanded by remember { mutableStateOf(false) }
    var weightInput by remember(bodyProfile?.weightKg) {
        mutableStateOf(
            bodyProfile?.weightKg?.let { String.format(Locale.US, "%.1f", it) } ?: "74.0"
        )
    }
    var isGeneratingDiet by remember { mutableStateOf(false) }
    var dietError by remember { mutableStateOf<String?>(null) }

    fun generateDiet(profile: BodyProfile, pref: DietPreference = dietPreference) {
        scope.launch {
            isGeneratingDiet = true
            dietError = null
            NvidiaAiCoach.getPersonalizedDietPlan(
                age = profile.age,
                weightKg = profile.weightKg,
                heightCm = profile.heightCm,
                genderLabel = profile.gender.label,
                bmi = profile.bmi(),
                targetWeightKg = profile.targetLeanWeightKg(),
                dailyCalories = profile.dailyMaintenanceCalories(),
                slimWeeks = profile.estimatedSlimWeeks(),
                userApiKey = nvidiaApiKey,
                dietPreferenceHint = pref.promptHint
            ).onSuccess { plan ->
                onSaveDietPlan(plan)
            }.onFailure { err ->
                dietError = err.message ?: "Unable to generate AI diet plan"
            }
            isGeneratingDiet = false
        }
    }

    // Auto-generate personalized AI diet on first visit once body profile exists
    LaunchedEffect(bodyProfile, savedDietPlan) {
        if (bodyProfile != null && savedDietPlan.isNullOrBlank() && !isGeneratingDiet) {
            generateDiet(bodyProfile)
        }
    }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.MonitorWeight,
                        contentDescription = null,
                        tint = RepDuelsColors.Success,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "SLIM & TRIM TRACKER",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepDuelsColors.Success
                        )
                        Text(
                            text = "Body & AI Diet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = RepDuelsColors.Alabaster
                        )
                    }
                }

                GalleryBadge(
                    text = if (bodyProfile != null) "EDIT" else "SETUP",
                    accentColor = RepDuelsColors.Ochre,
                    modifier = Modifier.clickable { onEditBodyProfile() }
                )
            }
        }

        if (bodyProfile == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(RepDuelsColors.EspressoSurface)
                        .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Calibrate Your Body Baseline",
                        style = MaterialTheme.typography.titleLarge,
                        color = RepDuelsColors.Alabaster
                    )
                    Text(
                        text = "Enter your age, weight, height, and gender to unlock your estimated slim timeline and personalized AI diet plan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RepDuelsColors.AlabasterMuted
                    )
                    Button(
                        onClick = onEditBodyProfile,
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = RepDuelsColors.PrimaryVermilion),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SET BODY PROFILE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            return@LazyColumn
        }

        val slimWeeks = bodyProfile.estimatedSlimWeeks()
        val cutCalories = if (slimWeeks > 0) {
            (bodyProfile.dailyMaintenanceCalories() - 420).coerceAtLeast(1200)
        } else {
            bodyProfile.dailyMaintenanceCalories()
        }
        val proteinTargetG = (bodyProfile.weightKg * 1.6f).roundToInt().coerceIn(60, 220)

        // Athlete Name Box
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(RepDuelsColors.EspressoSurface)
                    .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ATHLETE NAME", style = MaterialTheme.typography.labelSmall, color = RepDuelsColors.AlabasterMuted)
                    if (nameSaved) {
                        GalleryBadge(text = "SAVED", accentColor = RepDuelsColors.Success)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it.take(32)
                            nameSaved = false
                        },
                        placeholder = { Text("Enter your name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RepDuelsColors.PrimaryVermilion,
                            unfocusedBorderColor = RepDuelsColors.EspressoBorder,
                            focusedTextColor = RepDuelsColors.Alabaster,
                            unfocusedTextColor = RepDuelsColors.Alabaster
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onUpdateAthleteName(nameInput)
                            nameSaved = true
                        },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = RepDuelsColors.PrimaryVermilion),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("SAVE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Slim Timeline & Metrics Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(RepDuelsColors.EspressoSurface)
                    .border(1.dp, RepDuelsColors.Success.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SLIM TIMELINE", style = MaterialTheme.typography.labelSmall, color = RepDuelsColors.Success)
                    GalleryBadge(
                        text = String.format(Locale.US, "BMI %.1f", bodyProfile.bmi()),
                        accentColor = RepDuelsColors.Ochre
                    )
                }

                Text(
                    text = bodyProfile.timelineHeadline(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = RepDuelsColors.Alabaster
                )

                HorizontalDivider(color = RepDuelsColors.EspressoBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TrackerMetric("CURRENT", String.format(Locale.US, "%.1f kg", bodyProfile.weightKg))
                    TrackerMetric("TARGET", "${bodyProfile.targetLeanWeightKg().roundToInt()} kg")
                    TrackerMetric("CALORIES", "$cutCalories kcal")
                    TrackerMetric("PROTEIN", "${proteinTargetG}g")
                }
            }
        }

        // Personalized AI Diet Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(RepDuelsColors.EspressoSurface)
                    .border(1.dp, RepDuelsColors.PrimaryVermilion.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Restaurant,
                            contentDescription = null,
                            tint = RepDuelsColors.PrimaryVermilion,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SMART AI DIET PLAN",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepDuelsColors.PrimaryVermilion
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(RepDuelsColors.EspressoElevated)
                            .border(1.dp, RepDuelsColors.EspressoBorder, PillShape)
                            .clickable(enabled = !isGeneratingDiet) {
                                bodyProfile?.let { generateDiet(it) }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isGeneratingDiet) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 2.dp,
                                color = RepDuelsColors.PrimaryVermilion
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Regenerate Diet",
                                tint = RepDuelsColors.Alabaster,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isGeneratingDiet) "GENERATING..." else "REGENERATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepDuelsColors.Alabaster
                        )
                    }
                }

                // Food Preference Dropdown (Veg Only / Non-Veg + Veg / Eggetarian)
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(RepDuelsColors.EspressoElevated)
                            .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(14.dp))
                            .clickable { dietMenuExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "FOOD PREFERENCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepDuelsColors.AlabasterMuted
                            )
                            Text(
                                text = dietPreference.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = RepDuelsColors.Alabaster
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = "Select food preference",
                            tint = RepDuelsColors.Alabaster
                        )
                    }
                    DropdownMenu(
                        expanded = dietMenuExpanded,
                        onDismissRequest = { dietMenuExpanded = false }
                    ) {
                        DietPreference.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    dietMenuExpanded = false
                                    onUpdateDietPreference(option)
                                    bodyProfile?.let { generateDiet(it, option) }
                                }
                            )
                        }
                    }
                }

                if (!dietError.isNullOrBlank()) {
                    Text(
                        text = dietError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RepDuelsColors.ErrorRed
                    )
                }

                if (savedDietPlan.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = RepDuelsColors.Ochre,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isGeneratingDiet) {
                                "Crafting your personalized meal plan for ${bodyProfile.weightKg.toInt()}kg, ${bodyProfile.age}y ${bodyProfile.gender.label}..."
                            } else {
                                "Tap REGENERATE to build your personalized AI diet plan."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = RepDuelsColors.AlabasterMuted
                        )
                    }
                } else {
                    Text(
                        text = savedDietPlan,
                        style = MaterialTheme.typography.bodyLarge,
                        color = RepDuelsColors.Alabaster
                    )
                }
            }
        }

        // Quick Weight Logger
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(RepDuelsColors.EspressoSurface)
                    .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("LOG TODAY'S WEIGHT", style = MaterialTheme.typography.labelSmall, color = RepDuelsColors.AlabasterMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Weight (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RepDuelsColors.Success,
                            unfocusedBorderColor = RepDuelsColors.EspressoBorder,
                            focusedTextColor = RepDuelsColors.Alabaster,
                            unfocusedTextColor = RepDuelsColors.Alabaster
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val w = weightInput.toFloatOrNull()
                            if (w != null && w in 30f..250f) {
                                onLogWeight(w)
                            }
                        },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = RepDuelsColors.Success),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("LOG KG", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Weight History
        if (weightLogs.isNotEmpty()) {
            item {
                Text("WEIGHT CHECK-INS", style = MaterialTheme.typography.labelSmall, color = RepDuelsColors.AlabasterMuted)
            }
            items(weightLogs.take(8)) { entry ->
                val dateStr = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(entry.timestampMs))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RepDuelsColors.EspressoSurface)
                        .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = dateStr, style = MaterialTheme.typography.bodyMedium, color = RepDuelsColors.AlabasterMuted)
                    Text(
                        text = String.format(Locale.US, "%.1f kg", entry.weightKg),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = RepDuelsColors.Alabaster
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackerMetric(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = RepDuelsColors.AlabasterMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = RepDuelsColors.Alabaster)
    }
}
