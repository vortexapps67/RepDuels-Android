package com.repduels.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.R
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.IconCircleButton
import com.repduels.app.ui.components.InverseCard
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import com.repduels.app.ui.theme.StoneBorder

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    onReturnToArena: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircleButton(
                onClick = onNavigateBack,
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back to Settings"
            )
            Text(
                text = "ABOUT REPDUELS",
                style = MonoSmall,
                color = colors.onSurfaceVariant
            )
            StatusPill(
                text = "V1.4.0",
                containerColor = colors.surfaceVariant,
                contentColor = colors.onSurface
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outline)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Brand Monograph & Philosophy
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.repduels_logo),
                    contentDescription = "RepDuels Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RepDuelsShapes.Circle)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.outline, RepDuelsShapes.Circle)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append("Built for ")
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.primary)) {
                                append("strict-depth")
                            }
                            append(" discipline")
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "RepDuels turns bodyweight pushups into a fair, 90-second head-to-head sport judged by on-device 60 FPS pose telemetry.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 3-Metric Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GalleryCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "TRACKING",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "60 FPS",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.onSurface
                        )
                    }
                }

                GalleryCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DEPTH",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "90° MIN",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.onSurface
                        )
                    }
                }

                InverseCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "PRIVACY",
                            style = MonoSmall,
                            color = StoneBorder
                        )
                        Text(
                            text = "ON-DEVICE",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnEspresso
                        )
                    }
                }
            }

            // Expandable Legal, Rules & Privacy Rows
            GalleryCard {
                AboutExpandableRow(
                    title = "CAMERA & BIOMETRIC PRIVACY",
                    trailingBadge = "LOCAL ONLY",
                    expanded = expandedIndex == 0,
                    onClick = { expandedIndex = if (expandedIndex == 0) null else 0 },
                    body = "MediaPipe PoseLandmarker executes all skeletal landmark inference locally on your CPU/GPU. Solo sessions never transmit video frames; live 1v1 WebRTC streams can be disabled anytime via Low-Bandwidth HUD."
                )
                MinimalDivider()
                AboutExpandableRow(
                    title = "SEASON 01 ARENA RULES",
                    trailingBadge = null,
                    expanded = expandedIndex == 1,
                    onClick = { expandedIndex = if (expandedIndex == 1) null else 1 },
                    body = "Verified reps require a 135°+ plank alignment, elbow flexion to 90° Strict (or 85° Pro) at bottom, full elbow lockout on ascent, and a 450ms minimum rep interval. Ranked 90s duels award K=32 ELO."
                )
                MinimalDivider()
                AboutExpandableRow(
                    title = "OPEN SOURCE LICENSES",
                    trailingBadge = null,
                    expanded = expandedIndex == 2,
                    onClick = { expandedIndex = if (expandedIndex == 2) null else 2 },
                    body = "Built with Jetpack Compose, CameraX, Google MediaPipe Tasks Vision, Stream WebRTC Android, Coil, and Firebase Android SDKs under Apache 2.0 & BSD-style open-source licenses."
                )
            }

            // Studio Credit Card — Octa Devs
            InverseCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "STUDIO · ENGINEERING & DESIGN",
                            style = MonoSmall,
                            color = StoneBorder
                        )
                        StatusPill(
                            text = "OCTA DEVS",
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        )
                    }
                    Text(
                        text = buildAnnotatedString {
                            append("Developed by ")
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.primary)) {
                                append("Octa Devs")
                            }
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = OnEspresso
                    )
                    Text(
                        text = "Crafted with precision on-device computer vision, low-latency WebRTC, and Fine Art Athletic Gallery typography.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneBorder
                    )
                }
            }
        }

        // Bottom CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            PrimaryButton(
                label = "RETURN TO THE ARENA ↗",
                onClick = onReturnToArena
            )
        }
    }
}

@Composable
private fun AboutExpandableRow(
    title: String,
    trailingBadge: String?,
    expanded: Boolean,
    onClick: () -> Unit,
    body: String
) {
    val colors = RepDuelsColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MonoSmall,
                color = colors.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            if (!trailingBadge.isNullOrBlank()) {
                Text(
                    text = trailingBadge,
                    style = MonoSmall,
                    color = colors.primary
                )
            } else {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

