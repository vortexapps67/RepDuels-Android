package `fun`.octadevs.repduels.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `fun`.octadevs.repduels.R
import `fun`.octadevs.repduels.ui.components.GalleryBadge
import `fun`.octadevs.repduels.ui.theme.PillShape
import `fun`.octadevs.repduels.ui.theme.RepDuelsColors

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        RepDuelsColors.Espresso,
                        RepDuelsColors.EspressoSurface,
                        RepDuelsColors.Espresso
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp)
            .alpha(contentAlpha.value),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GalleryBadge(
                    text = "REPDUELS · EDITION 01",
                    dotColor = RepDuelsColors.BurntClay
                )
                GalleryBadge(
                    text = "NO GYM NEEDED",
                    accentColor = RepDuelsColors.ElectricBlue,
                    dotColor = RepDuelsColors.ElectricBlue
                )
            }

            // Brand Book Clear-Space Logo Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(RepDuelsColors.ObsidianBlack)
                    .border(1.dp, RepDuelsColors.EspressoBorder, RoundedCornerShape(26.dp))
                    .padding(vertical = 26.dp, horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.repduels_logo),
                    contentDescription = "RepDuels Brand Mark",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(110.dp)
                )
            }

            Text(
                text = "“Pushups,\nwith a witness.”",
                style = MaterialTheme.typography.displayLarge,
                color = RepDuelsColors.Alabaster
            )

            Text(
                text = "RepDuels turns solo sets into verified head-to-head competitions. On-device camera tracking checks form and counts clean reps—built for athletes everywhere.",
                style = MaterialTheme.typography.bodyLarge,
                color = RepDuelsColors.AlabasterMuted,
                lineHeight = 23.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WelcomePillarCard(
                    icon = Icons.Outlined.Visibility,
                    accent = RepDuelsColors.BurntClay,
                    title = "Verified Camera Form Witness",
                    subtitle = "AI pose tracking gates setup posture and counts only clean, full-range reps."
                )
                WelcomePillarCard(
                    icon = Icons.Outlined.Bolt,
                    accent = RepDuelsColors.ElectricBlue,
                    title = "1v1 Live Push-Up Duels",
                    subtitle = "Challenge athletes worldwide or sharpen your streak in solo practice."
                )
                WelcomePillarCard(
                    icon = Icons.Outlined.Restaurant,
                    accent = RepDuelsColors.Success,
                    title = "Custom Veg & Non-Veg Plans",
                    subtitle = "Tailored slim-trim targets, Indian-friendly Veg/Non-Veg diets, and coach chat."
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onGetStarted,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RepDuelsColors.BurntClay,
                    contentColor = RepDuelsColors.ClassicLinen
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "ENTER THE ARENA",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
            }
            Text(
                text = "ACCOUNTABILITY · TRANSPARENCY · FAIRNESS · PRECISION",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = RepDuelsColors.AlabasterDim,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WelcomePillarCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(RepDuelsColors.EspressoSurface)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = RepDuelsColors.Alabaster
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = RepDuelsColors.AlabasterMuted
            )
        }
    }
}
