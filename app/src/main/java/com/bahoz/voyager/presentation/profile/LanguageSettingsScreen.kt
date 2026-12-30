package com.bahoz.voyager.presentation.profile

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerTopBar

data class LanguageOption(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val flagEmoji: String
)

@Composable
fun LanguageSettingsScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val palette = VoyagerTokens.Palette
    val settings by viewModel.userSettings.collectAsState()

    val languages = remember {
        listOf(
            LanguageOption(code = "en", nativeName = "English", englishName = "English", flagEmoji = "🇬🇧"),
            LanguageOption(code = "fr", nativeName = "Français", englishName = "French", flagEmoji = "🇫🇷"),
            LanguageOption(code = "de", nativeName = "Deutsch", englishName = "German", flagEmoji = "🇩🇪"),
            LanguageOption(code = "es", nativeName = "Español", englishName = "Spanish", flagEmoji = "🇪🇸"),
            LanguageOption(code = "it", nativeName = "Italiano", englishName = "Italian", flagEmoji = "🇮🇹"),
            LanguageOption(code = "pl", nativeName = "Polski", englishName = "Polish", flagEmoji = "🇵🇱"),
            LanguageOption(code = "nl", nativeName = "Nederlands", englishName = "Dutch", flagEmoji = "🇳🇱")
        )
    }

    val currentCode = settings.language

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.language_title),
                onBack = onNavigateBack
            )
        },
        containerColor = palette.bg.base
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.md)
        ) {
            item {
                Text(
                    text = stringResource(R.string.language_select_header).uppercase(),
                    style = VoyagerTokens.Type.micro,
                    color = palette.text.tertiary,
                    modifier = Modifier.padding(start = VoyagerTokens.Spacing.xs)
                )
            }

            item {
                VoyagerGlassCard(
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 1. System Default Option
                    val isSystemSelected = currentCode == "system"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setLanguage("system")
                                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.md)
                        ) {
                            Text(
                                text = "🌐",
                                fontSize = 24.sp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xxs)) {
                                Text(
                                    text = stringResource(R.string.language_system_default),
                                    style = if (isSystemSelected) VoyagerTokens.Type.bodyBold else VoyagerTokens.Type.body,
                                    color = if (isSystemSelected) palette.brand.c500 else palette.text.primary
                                )
                                Text(
                                    text = stringResource(R.string.language_system_default_subtitle),
                                    style = VoyagerTokens.Type.caption,
                                    color = palette.text.secondary
                                )
                            }
                        }

                        if (isSystemSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = palette.brand.c500
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = palette.border.subtle.copy(alpha = 0.6f),
                        modifier = Modifier.padding(start = 56.dp, end = 16.dp)
                    )

                    // 2. Explicit Language Options
                    languages.forEachIndexed { index, lang ->
                        val isSelected = currentCode == lang.code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setLanguage(lang.code)
                                    val appLocale = LocaleListCompat.forLanguageTags(lang.code)
                                    AppCompatDelegate.setApplicationLocales(appLocale)
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.md)
                            ) {
                                Text(
                                    text = lang.flagEmoji,
                                    fontSize = 24.sp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xxs)) {
                                    Text(
                                        text = lang.nativeName,
                                        style = if (isSelected) VoyagerTokens.Type.bodyBold else VoyagerTokens.Type.body,
                                        color = if (isSelected) palette.brand.c500 else palette.text.primary
                                    )
                                    Text(
                                        text = lang.englishName,
                                        style = VoyagerTokens.Type.caption,
                                        color = palette.text.secondary
                                    )
                                }
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = palette.brand.c500
                                )
                            }
                        }

                        if (index < languages.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = palette.border.subtle.copy(alpha = 0.6f),
                                modifier = Modifier.padding(start = 56.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
