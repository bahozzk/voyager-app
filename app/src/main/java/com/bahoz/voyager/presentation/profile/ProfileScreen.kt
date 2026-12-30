package com.bahoz.voyager.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.domain.models.AppTheme
import com.bahoz.voyager.domain.models.AuthState
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerTopBar

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateToAuth: () -> Unit = {},
    onNavigateToProfileDetails: () -> Unit = {},
    onNavigateToTravelRouting: () -> Unit = {},
    onNavigateToTheme: () -> Unit = {},
    onNavigateToLanguage: () -> Unit = {},
    onNavigateToPass: () -> Unit = {},
    onNavigateToOffline: () -> Unit = {},
    onNavigateToHelp: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val authState by viewModel.authState.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val settings by viewModel.userSettings.collectAsState()
    val palette = VoyagerTokens.Palette

    val isAuthenticated = authState is AuthState.Authenticated
    val authUser = (authState as? AuthState.Authenticated)?.user

    val defaultTravelerText = stringResource(R.string.profile_default_user)
    val guestTitleText = stringResource(R.string.profile_guest_title)
    val guestSubtitleText = stringResource(R.string.profile_guest_subtitle)
    val defaultPassText = stringResource(R.string.profile_default_pass)

    val userName = if (isAuthenticated) {
        userProfile?.displayName?.ifBlank { null }
            ?: authUser?.displayName?.ifBlank { null }
            ?: authUser?.email?.substringBefore("@")
            ?: defaultTravelerText
    } else {
        guestTitleText
    }

    val subtitle = if (isAuthenticated) {
        userProfile?.countryOfResidence?.ifBlank { null }
            ?: authUser?.email
            ?: defaultTravelerText
    } else {
        guestSubtitleText
    }

    val photoUrl = userProfile?.photoUrl ?: authUser?.photoUrl

    val themeSubtitle = "${settings.surfaceMode.localizedTitle()} · ${settings.accentTheme.localizedTitle()}"

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.profile_screen_title),
                onBack = null
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                ),
            contentPadding = PaddingValues(
                start = VoyagerTokens.Spacing.md,
                end = VoyagerTokens.Spacing.md,
                top = VoyagerTokens.Spacing.sm,
                bottom = VoyagerTokens.Spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.lg)
        ) {
            // Scenic window spacer for Alpine Twilight background & night train animation
            item {
                Spacer(modifier = Modifier.height(88.dp))
            }

            // 1. Elevated User Info Hero Card
            item {
                ElevatedProfileHeroCard(
                    userName = userName,
                    passSummary = subtitle,
                    photoUrl = photoUrl,
                    isGuest = !isAuthenticated,
                    onClick = {
                        if (isAuthenticated) onNavigateToProfileDetails()
                        else onNavigateToAuth()
                    }
                )
            }

            // 2. Preferences Section
            item {
                SettingsSectionGroup(title = stringResource(R.string.section_preferences)) {
                    UniformSettingRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.setting_theme),
                        subtitle = themeSubtitle,
                        onClick = onNavigateToTheme
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = palette.border.subtle.copy(alpha = 0.6f),
                        modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                    )
                    UniformSettingRow(
                        icon = Icons.Outlined.Translate,
                        title = stringResource(R.string.setting_language),
                        subtitle = stringResource(R.string.setting_language_subtitle),
                        onClick = onNavigateToLanguage
                    )
                }
            }

            // 3. Travel Settings Section
            item {
                SettingsSectionGroup(title = stringResource(R.string.section_travel)) {
                    UniformSettingRow(
                        icon = Icons.AutoMirrored.Outlined.AltRoute,
                        title = stringResource(R.string.section_travel_routing),
                        subtitle = stringResource(R.string.setting_travel_routing_summary),
                        onClick = onNavigateToTravelRouting
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = palette.border.subtle.copy(alpha = 0.6f),
                        modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                    )
                    UniformSettingRow(
                        icon = Icons.Outlined.CloudDownload,
                        title = stringResource(R.string.setting_offline),
                        subtitle = stringResource(R.string.setting_offline_subtitle),
                        onClick = onNavigateToOffline
                    )
                }
            }

            // 4. Support & About Section
            item {
                SettingsSectionGroup(title = stringResource(R.string.section_support)) {
                    UniformSettingRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = stringResource(R.string.setting_help),
                        subtitle = stringResource(R.string.setting_help_subtitle),
                        onClick = onNavigateToHelp
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = palette.border.subtle.copy(alpha = 0.6f),
                        modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                    )
                    UniformSettingRow(
                        icon = Icons.Outlined.Info,
                        title = stringResource(R.string.setting_about),
                        subtitle = stringResource(R.string.setting_about_subtitle),
                        onClick = onNavigateToAbout
                    )
                }
            }

            // 5. Account Section (Separated Destructive Action)
            item {
                SettingsSectionGroup(title = stringResource(R.string.section_account)) {
                    if (isAuthenticated) {
                        UniformSettingRow(
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            title = stringResource(R.string.action_sign_out),
                            subtitle = null,
                            onClick = {
                                viewModel.signOut()
                                onNavigateToAuth()
                            },
                            isDestructive = true
                        )
                    } else {
                        UniformSettingRow(
                            icon = Icons.AutoMirrored.Outlined.Login,
                            title = stringResource(R.string.action_sign_in),
                            subtitle = stringResource(R.string.profile_guest_subtitle),
                            onClick = onNavigateToAuth,
                            isDestructive = false
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Elevated Profile Hero Card
// ──────────────────────────────────────────────────────────────

@Composable
private fun ElevatedProfileHeroCard(
    userName: String,
    passSummary: String,
    photoUrl: String? = null,
    isGuest: Boolean = false,
    onClick: () -> Unit
) {
    val palette = VoyagerTokens.Palette

    VoyagerGlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Circular Avatar with brand border
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(palette.brand.c500.copy(alpha = 0.16f))
                        .border(1.5.dp, palette.brand.c500.copy(alpha = 0.50f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Avatar",
                            tint = palette.brand.c500,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.md))

                Column {
                    Text(
                        text = userName,
                        style = VoyagerTokens.Type.h3,
                        color = palette.text.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = passSummary,
                        style = VoyagerTokens.Type.caption,
                        color = if (isGuest) palette.brand.c500 else palette.text.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Profile Details",
                tint = palette.text.tertiary,
                modifier = Modifier.size(VoyagerTokens.IconSpec.sizeLg)
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Settings Section Group
// ──────────────────────────────────────────────────────────────

@Composable
private fun SettingsSectionGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = VoyagerTokens.Palette

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = VoyagerTokens.Type.micro,
            color = palette.text.tertiary,
            modifier = Modifier.padding(start = 6.dp, bottom = VoyagerTokens.Spacing.xs)
        )

        VoyagerGlassCard(
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Uniform Setting Row (Strict 56dp & Neutral Squircles)
// ──────────────────────────────────────────────────────────────

@Composable
private fun UniformSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    isDestructive: Boolean = false
) {
    val palette = VoyagerTokens.Palette
    val interactionSource = remember { MutableInteractionSource() }

    val chipBg = if (isDestructive) palette.semantic.dangerBg else Color.White.copy(alpha = 0.06f)
    val chipBorder = if (isDestructive) palette.semantic.dangerFg.copy(alpha = 0.25f) else palette.border.subtle
    val iconTint = if (isDestructive) palette.semantic.dangerFg else palette.text.secondary
    val textColor = if (isDestructive) palette.semantic.dangerFg else palette.text.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(VoyagerDimens.SettingsRowHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isDestructive) palette.semantic.dangerFg.copy(alpha = 0.15f) else palette.brand.c500.copy(alpha = 0.08f)),
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            // Standardized neutral squircle
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(chipBg)
                    .border(1.dp, chipBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = VoyagerTokens.Type.bodyBold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        style = VoyagerTokens.Type.caption,
                        color = palette.text.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = palette.text.tertiary,
            modifier = Modifier.size(VoyagerTokens.IconSpec.sizeMd)
        )
    }
}
