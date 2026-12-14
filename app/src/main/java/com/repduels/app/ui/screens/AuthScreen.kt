package com.repduels.app.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.repduels.app.R
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.IconCircleButton
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.SecondaryButton
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.components.TertiaryButton
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val COUNTRIES = listOf(
    "Global", "United States", "United Kingdom", "Canada", "India",
    "Germany", "Australia", "Japan", "Brazil", "France"
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onGuestContinue: () -> Unit,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var isSignUp by remember { mutableStateOf(true) }
    var handle by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedCountry by remember { mutableStateOf("Global") }
    var countryMenuExpanded by remember { mutableStateOf(false) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val anyLoading = isLoading || isGoogleLoading

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        avatarUri = uri
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.background,
        unfocusedContainerColor = colors.background,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.onSurface,
        unfocusedTextColor = colors.onSurface,
        cursorColor = colors.primary,
        focusedLeadingIconColor = colors.primary,
        unfocusedLeadingIconColor = colors.onSurfaceVariant
    )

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
        // Top Header + Mode Switcher + Serif Heading
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconCircleButton(
                    onClick = onNavigateBack,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Go back"
                )
                Image(
                    painter = painterResource(id = R.drawable.repduels_logo),
                    contentDescription = "RepDuels logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RepDuelsShapes.Circle)
                        .border(1.dp, colors.border, RepDuelsShapes.Circle)
                )
                StatusPill(text = "BETA WAVE 03")
            }

            // Mode Switcher Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RepDuelsShapes.Full)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.border, RepDuelsShapes.Full)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(true to "CLAIM HANDLE", false to "ENTER ARENA").forEach { (signUpMode, label) ->
                    val selected = isSignUp == signUpMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RepDuelsShapes.Full)
                            .background(if (selected) colors.inverseSurface else Color.Transparent)
                            .clickable {
                                isSignUp = signUpMode
                                errorMessage = null
                            }
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MonoSmall,
                            color = if (selected) colors.inverseOnSurface else colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = isSignUp,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "authHeader"
            ) { signUp ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = buildAnnotatedString {
                            if (signUp) {
                                withStyle(SpanStyle(color = colors.onSurface)) { append("Claim your ") }
                                withStyle(SpanStyle(color = colors.primary, fontStyle = FontStyle.Italic)) { append("handle") }
                            } else {
                                withStyle(SpanStyle(color = colors.onSurface)) { append("Enter the ") }
                                withStyle(SpanStyle(color = colors.primary, fontStyle = FontStyle.Italic)) { append("arena") }
                            }
                        },
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = if (signUp) {
                            "Inscribe your athlete tag for Season 01 ranked matchmaking."
                        } else {
                            "Sign in to resume your active streak and ranked 1v1 matchmaking."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Travertine / EspressoSurface Form Card
        GalleryCard(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isSignUp) {
                    // Avatar Picker Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RepDuelsShapes.Circle)
                                .background(colors.background)
                                .border(1.5.dp, colors.primary.copy(alpha = 0.6f), RepDuelsShapes.Circle)
                                .clickable { imagePicker.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarUri != null) {
                                AsyncImage(
                                    model = avatarUri,
                                    contentDescription = "Selected avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AddAPhoto,
                                    contentDescription = "Pick avatar",
                                    tint = colors.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ATHLETE PORTRAIT",
                                style = MonoSmall,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = if (avatarUri != null) "Portrait selected — tap to change" else "Tap to upload optional avatar",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    // @HANDLE Field
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "@HANDLE",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = handle,
                            onValueChange = {
                                handle = it
                                errorMessage = null
                            },
                            placeholder = { Text("@YOUR_HANDLE", style = MonoMedium, color = colors.onSurfaceVariant) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Person, contentDescription = null)
                            },
                            singleLine = true,
                            textStyle = MonoMedium,
                            shape = RepDuelsShapes.Small,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // COUNTRY Field
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "COUNTRY / REGION",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = selectedCountry,
                                onValueChange = {},
                                readOnly = true,
                                leadingIcon = { Icon(Icons.Outlined.Public, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { countryMenuExpanded = true }) {
                                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select country")
                                    }
                                },
                                textStyle = MonoMedium,
                                shape = RepDuelsShapes.Small,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { countryMenuExpanded = true }
                            )
                            DropdownMenu(
                                expanded = countryMenuExpanded,
                                onDismissRequest = { countryMenuExpanded = false }
                            ) {
                                COUNTRIES.forEach { country ->
                                    DropdownMenuItem(
                                        text = { Text(country, style = MaterialTheme.typography.bodyMedium) },
                                        onClick = {
                                            selectedCountry = country
                                            countryMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // EMAIL Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "EMAIL",
                        style = MonoSmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            errorMessage = null
                        },
                        placeholder = { Text("athlete@repduels.io", style = MonoMedium, color = colors.onSurfaceVariant) },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        singleLine = true,
                        textStyle = MonoMedium,
                        shape = RepDuelsShapes.Small,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // PASSWORD Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "PASSWORD",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "MIN 6 CHARS",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        placeholder = { Text("••••••••", style = MonoMedium, color = colors.onSurfaceVariant) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        textStyle = MonoMedium,
                        shape = RepDuelsShapes.Small,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom Pill CTAs
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrimaryButton(
                label = if (isSignUp) "CLAIM YOUR HANDLE ↗" else "ENTER THE ARENA ↗",
                loading = isLoading,
                enabled = !anyLoading,
                onClick = {
                    val trimmedEmail = email.trim()
                    val cleanHandle = handle.trim().removePrefix("@")
                    when {
                        trimmedEmail.isBlank() || !trimmedEmail.contains("@") -> {
                            errorMessage = "Enter a valid email address."
                            return@PrimaryButton
                        }
                        password.length < 6 -> {
                            errorMessage = "Password must be at least 6 characters."
                            return@PrimaryButton
                        }
                        isSignUp && cleanHandle.isBlank() -> {
                            errorMessage = "Choose an athlete @handle."
                            return@PrimaryButton
                        }
                        !FirebaseRepository.isConfigured -> {
                            errorMessage = "Firebase keys not configured — use Continue as Guest for offline solo mode."
                            return@PrimaryButton
                        }
                    }

                    isLoading = true
                    errorMessage = null
                    scope.launch {
                        try {
                            val result = if (isSignUp) {
                                val avatarBytes = avatarUri?.let { uri ->
                                    withContext(Dispatchers.IO) {
                                        runCatching {
                                            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                        }.getOrNull()
                                    }
                                }
                                FirebaseRepository.signUpWithEmail(
                                    email = trimmedEmail,
                                    password = password,
                                    displayName = "@$cleanHandle",
                                    country = selectedCountry,
                                    avatarBytes = avatarBytes
                                )
                            } else {
                                FirebaseRepository.signInWithEmail(
                                    email = trimmedEmail,
                                    password = password
                                )
                            }

                            result.onSuccess {
                                onAuthSuccess()
                            }.onFailure { err ->
                                errorMessage = err.localizedMessage ?: "Authentication failed."
                            }
                        } finally {
                            isLoading = false
                        }
                    }
                },
                fullWidth = true
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) { MinimalDivider() }
                Text(text = "OR", style = MonoSmall, color = colors.onSurfaceVariant)
                Box(modifier = Modifier.weight(1f)) { MinimalDivider() }
            }

            OutlinedButton(
                onClick = {
                    val activity = context as? Activity
                    if (activity == null) {
                        errorMessage = "Unable to launch Google Sign-In from this screen."
                        return@OutlinedButton
                    }
                    if (!FirebaseRepository.isConfigured) {
                        errorMessage = "Firebase keys not configured — use Continue as Guest for offline solo mode."
                        return@OutlinedButton
                    }
                    isGoogleLoading = true
                    errorMessage = null
                    scope.launch {
                        try {
                            FirebaseRepository.signInWithGoogle(activity)
                                .onSuccess { onAuthSuccess() }
                                .onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Google sign-in failed."
                                }
                        } finally {
                            isGoogleLoading = false
                        }
                    }
                },
                enabled = !anyLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                shape = RepDuelsShapes.Full,
                border = BorderStroke(1.dp, colors.border),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.surfaceVariant,
                    contentColor = colors.onSurface,
                    disabledContainerColor = colors.surfaceVariant.copy(alpha = 0.5f),
                    disabledContentColor = colors.onSurfaceVariant.copy(alpha = 0.6f)
                )
            ) {
                if (isGoogleLoading) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RepDuelsShapes.Circle)
                                .background(colors.inverseSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.inverseOnSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Continue with Google",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            SecondaryButton(
                label = "Continue as Guest",
                enabled = !anyLoading,
                onClick = {
                    if (!FirebaseRepository.isConfigured) {
                        onGuestContinue()
                        return@SecondaryButton
                    }
                    isLoading = true
                    errorMessage = null
                    scope.launch {
                        try {
                            FirebaseRepository.signInAnonymously()
                        } finally {
                            isLoading = false
                            onGuestContinue()
                        }
                    }
                },
                fullWidth = true
            )

            TertiaryButton(
                label = if (isSignUp) "Already have a handle? Sign In" else "Need a handle? Claim One",
                enabled = !anyLoading,
                onClick = {
                    isSignUp = !isSignUp
                    errorMessage = null
                },
                fullWidth = true
            )
        }
    }
}
