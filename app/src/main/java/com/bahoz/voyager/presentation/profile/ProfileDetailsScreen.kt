package com.bahoz.voyager.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.domain.models.AuthState
import com.bahoz.voyager.presentation.components.VoyagerButton
import com.bahoz.voyager.presentation.components.VoyagerCountryCatalog
import com.bahoz.voyager.presentation.components.VoyagerCountryPickerDialog
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerTopBar
import kotlinx.coroutines.flow.collectLatest

@Composable
fun ProfileDetailsScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val palette = VoyagerTokens.Palette
    val authState by viewModel.authState.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val isProviderEmail = viewModel.isProviderManagedEmail

    val authUser = (authState as? AuthState.Authenticated)?.user

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Populate initial state from Firestore profile or Auth User
    LaunchedEffect(userProfile, authUser) {
        if (userProfile != null) {
            name = userProfile?.displayName ?: ""
            email = userProfile?.email ?: (authUser?.email ?: "")
            country = userProfile?.countryOfResidence ?: ""
        } else if (authUser != null) {
            name = authUser.displayName ?: ""
            email = authUser.email ?: ""
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is ProfileUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is ProfileUiEvent.SaveSuccess -> {
                    onNavigateBack()
                }
                is ProfileUiEvent.AccountDeleted -> {
                    onNavigateBack()
                }
            }
        }
    }

    val photoUrl = userProfile?.photoUrl ?: authUser?.photoUrl

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.profile_edit_title),
                onBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = palette.bg.base
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(palette.bg.base)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.lg)
        ) {
            // Avatar with Coil AsyncImage
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(palette.surface.sunken)
                    .border(2.dp, palette.brand.c500.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = stringResource(R.string.profile_full_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = "Avatar",
                        tint = palette.brand.c500,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            // Information Form Card
            VoyagerGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.md)
                ) {
                    val textFieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.brand.c500,
                        unfocusedBorderColor = palette.border.subtle,
                        focusedLabelColor = palette.brand.c500,
                        unfocusedLabelColor = palette.text.secondary,
                        cursorColor = palette.brand.c500,
                        focusedTextColor = palette.text.primary,
                        unfocusedTextColor = palette.text.primary,
                        focusedContainerColor = palette.surface.sunken,
                        unfocusedContainerColor = palette.surface.sunken,
                        disabledContainerColor = palette.surface.sunken.copy(alpha = 0.5f),
                        disabledTextColor = palette.text.secondary,
                        disabledBorderColor = palette.border.subtle.copy(alpha = 0.5f),
                        disabledLabelColor = palette.text.tertiary
                    )

                    // Full Name
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.profile_full_name)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = palette.brand.c500
                            )
                        },
                        colors = textFieldColors,
                        shape = RoundedCornerShape(VoyagerTokens.Radius.md),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Email Address
                    OutlinedTextField(
                        value = email,
                        onValueChange = { if (!isProviderEmail) email = it },
                        label = { Text(stringResource(R.string.auth_email)) },
                        enabled = !isProviderEmail,
                        readOnly = isProviderEmail,
                        supportingText = if (isProviderEmail) {
                            {
                                Text(
                                    text = stringResource(R.string.profile_email_provider_notice),
                                    style = VoyagerTokens.Type.micro,
                                    color = palette.text.tertiary
                                )
                            }
                        } else null,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = palette.brand.c500
                            )
                        },
                        colors = textFieldColors,
                        shape = RoundedCornerShape(VoyagerTokens.Radius.md),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Country of Residence Selector Field
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCountryPicker = true }
                    ) {
                        OutlinedTextField(
                            value = country,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text(stringResource(R.string.profile_country)) },
                            placeholder = { Text(stringResource(R.string.profile_select_country)) },
                            leadingIcon = {
                                val flagEmoji = remember(country) {
                                    VoyagerCountryCatalog.allCountries
                                        .firstOrNull { it.name.equals(country, ignoreCase = true) || it.code.equals(country, ignoreCase = true) }
                                        ?.flagEmoji
                                }
                                if (flagEmoji != null) {
                                    Text(text = flagEmoji, fontSize = 20.sp, modifier = Modifier.padding(start = 4.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Public,
                                        contentDescription = null,
                                        tint = palette.brand.c500
                                    )
                                }
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "Select country",
                                    tint = palette.text.secondary
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.brand.c500,
                                unfocusedBorderColor = palette.border.subtle,
                                focusedLabelColor = palette.brand.c500,
                                unfocusedLabelColor = palette.text.secondary,
                                focusedTextColor = palette.text.primary,
                                unfocusedTextColor = palette.text.primary,
                                focusedContainerColor = palette.surface.sunken,
                                unfocusedContainerColor = palette.surface.sunken,
                                disabledContainerColor = palette.surface.sunken,
                                disabledTextColor = palette.text.primary,
                                disabledBorderColor = palette.border.subtle,
                                disabledLabelColor = palette.text.secondary,
                                disabledLeadingIconColor = palette.brand.c500,
                                disabledTrailingIconColor = palette.text.secondary
                            ),
                            shape = RoundedCornerShape(VoyagerTokens.Radius.md),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Save Changes Button
            VoyagerButton(
                label = stringResource(R.string.profile_save_changes),
                onClick = {
                    viewModel.saveUserProfile(
                        displayName = name,
                        countryOfResidence = country
                    )
                },
                loading = isSaving,
                modifier = Modifier.fillMaxWidth()
            )

            // Subtle Delete Account Action
            if (authUser != null && !authUser.isAnonymous) {
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isSaving,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = palette.semantic.dangerFg.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Delete Account",
                            style = VoyagerTokens.Type.caption,
                            color = palette.semantic.dangerFg.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }

    if (showCountryPicker) {
        VoyagerCountryPickerDialog(
            selectedCountry = country,
            onCountrySelected = { country = it },
            onDismissRequest = { showCountryPicker = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.bg.elevated,
            titleContentColor = palette.text.primary,
            textContentColor = palette.text.secondary,
            title = {
                Text(
                    text = "Delete Account?",
                    style = VoyagerTokens.Type.h3
                )
            },
            text = {
                Text(
                    text = "This action is permanent. Your account and saved travel preferences will be permanently deleted.",
                    style = VoyagerTokens.Type.body
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount()
                    }
                ) {
                    Text(
                        text = "Delete",
                        style = VoyagerTokens.Type.bodyBold,
                        color = palette.semantic.dangerFg
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = "Cancel",
                        style = VoyagerTokens.Type.body,
                        color = palette.text.secondary
                    )
                }
            }
        )
    }
}
