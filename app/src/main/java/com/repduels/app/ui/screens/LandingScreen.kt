package com.repduels.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.R
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.InverseCard
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.SecondaryButton
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.Espresso
import com.repduels.app.ui.theme.EspressoBorder
import com.repduels.app.ui.theme.EspressoSurface
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import com.repduels.app.ui.theme.StoneBorder

@Composable
fun LandingScreen(
    onStartDuelling: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Gallery Masthead
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.repduels_logo),
                        contentDescription = "RepDuels logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RepDuelsShapes.Circle)
                            .border(1.dp, colors.outline, RepDuelsShapes.Circle)
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.onSurface)) {
                                append("Rep")
                            }
                            withStyle(SpanStyle(color = colors.primary, fontStyle = FontStyle.Italic)) {
                                append("Duels")
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                StatusPill(text = "EXHIBITION 01")
            }

            Spacer(modifier = Modifier.height(14.dp))
            MinimalDivider()
        }

        // Center Artistic Hero
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Chiaroscuro Sculptural Frame
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.outline, RepDuelsShapes.Large),
                shape = RepDuelsShapes.Large,
                color = colors.surfaceVariant
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Espresso,
                                        EspressoSurface,
                                        Color(0xFF2E221B)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val primaryColor = colors.primary
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            // Gallery architectural plinth & arc
                            drawLine(
                                color = EspressoBorder,
                                start = Offset(w * 0.1f, h * 0.82f),
                                end = Offset(w * 0.9f, h * 0.82f),
                                strokeWidth = 2f
                            )
                            drawArc(
                                color = Ochre.copy(alpha = 0.45f),
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = Offset(w * 0.24f, h * 0.18f),
                                size = androidx.compose.ui.geometry.Size(w * 0.52f, h * 1.0f),
                                style = Stroke(width = 2.5f)
                            )

                            // Sculptural biomechanical push-up posture lines (90° depth form)
                            val ankle = Offset(w * 0.22f, h * 0.78f)
                            val hip = Offset(w * 0.45f, h * 0.62f)
                            val shoulder = Offset(w * 0.66f, h * 0.46f)
                            val elbow = Offset(w * 0.58f, h * 0.66f)
                            val wrist = Offset(w * 0.69f, h * 0.80f)
                            val head = Offset(w * 0.74f, h * 0.40f)

                            // Plank spine
                            drawLine(
                                color = OnEspresso,
                                start = ankle,
                                end = shoulder,
                                strokeWidth = 7f,
                                cap = StrokeCap.Round
                            )
                            // Arm 90-deg fold
                            drawLine(
                                color = primaryColor,
                                start = shoulder,
                                end = elbow,
                                strokeWidth = 7f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = primaryColor,
                                start = elbow,
                                end = wrist,
                                strokeWidth = 7f,
                                cap = StrokeCap.Round
                            )
                            // Neck & head silhouette
                            drawCircle(
                                color = OnEspresso,
                                radius = 14f,
                                center = head
                            )
                            // 90° angle arc at elbow
                            drawArc(
                                color = Ochre,
                                startAngle = -125f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = Offset(elbow.x - 24f, elbow.y - 24f),
                                size = androidx.compose.ui.geometry.Size(48f, 48f),
                                style = Stroke(width = 3f)
                            )
                            listOf(ankle, hip, shoulder, wrist).forEach { pt ->
                                drawCircle(color = OnEspresso, radius = 6f, center = pt)
                            }
                            drawCircle(color = primaryColor, radius = 8f, center = elbow)
                        }

                        StatusPill(
                            text = "ON-DEVICE POSE AI",
                            containerColor = EspressoSurface.copy(alpha = 0.9f),
                            contentColor = OnEspresso,
                            dotColor = colors.primary,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp)
                        )
                    }

                    MinimalDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface.copy(alpha = 0.85f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "90° STRICT DEPTH",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "60 FPS TRACKING",
                            style = MonoSmall,
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Expressive Serif Headline
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.onSurface)) {
                            append("No half reps.\n")
                        }
                        withStyle(SpanStyle(color = colors.primary, fontStyle = FontStyle.Italic)) {
                            append("Just 90 seconds.")
                        }
                    },
                    style = MaterialTheme.typography.displaySmall
                )
                Text(
                    text = "Head-to-head bodyweight duels judged by live on-device pose tracking. Hit full elbow depth or the rep doesn't count.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant
                )
            }

            // 3-Metric Gallery Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GalleryCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "CLOCK",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "01:30",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onSurface
                        )
                    }
                }

                GalleryCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "DEPTH",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "90° Min",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onSurface
                        )
                    }
                }

                InverseCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "FORMAT",
                            style = MonoSmall,
                            color = StoneBorder
                        )
                        Text(
                            text = "1v1 ELO",
                            style = MaterialTheme.typography.headlineSmall,
                            color = OnEspresso
                        )
                    }
                }
            }
        }

        // Bottom Pill Action Stack
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(
                label = "CLAIM HANDLE & ENTER ARENA ↗",
                onClick = onStartDuelling,
                icon = Icons.Outlined.Bolt,
                fullWidth = true
            )
            SecondaryButton(
                label = "I ALREADY HAVE AN ACCOUNT",
                onClick = onLoginClick,
                fullWidth = true
            )
        }
    }
}

