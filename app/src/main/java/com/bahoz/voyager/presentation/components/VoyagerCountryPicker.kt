package com.bahoz.voyager.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerPalette
import com.bahoz.voyager.core.theme.VoyagerTokens

data class CountryOption(
    val code: String,
    val name: String,
    val flagEmoji: String,
    val isEuropean: Boolean = true
)

object VoyagerCountryCatalog {
    val allCountries: List<CountryOption> = listOf(
        // EU Member States (27)
        CountryOption("AT", "Austria", "🇦🇹"),
        CountryOption("BE", "Belgium", "🇧🇪"),
        CountryOption("BG", "Bulgaria", "🇧🇬"),
        CountryOption("HR", "Croatia", "🇭🇷"),
        CountryOption("CY", "Cyprus", "🇨🇾"),
        CountryOption("CZ", "Czech Republic", "🇨🇿"),
        CountryOption("DK", "Denmark", "🇩🇰"),
        CountryOption("EE", "Estonia", "🇪🇪"),
        CountryOption("FI", "Finland", "🇫🇮"),
        CountryOption("FR", "France", "🇫🇷"),
        CountryOption("DE", "Germany", "🇩🇪"),
        CountryOption("GR", "Greece", "🇬🇷"),
        CountryOption("HU", "Hungary", "🇭🇺"),
        CountryOption("IE", "Ireland", "🇮🇪"),
        CountryOption("IT", "Italy", "🇮🇹"),
        CountryOption("LV", "Latvia", "🇱🇻"),
        CountryOption("LT", "Lithuania", "🇱🇹"),
        CountryOption("LU", "Luxembourg", "🇱🇺"),
        CountryOption("MT", "Malta", "🇲🇹"),
        CountryOption("NL", "Netherlands", "🇳🇱"),
        CountryOption("PL", "Poland", "🇵🇱"),
        CountryOption("PT", "Portugal", "🇵🇹"),
        CountryOption("RO", "Romania", "🇷🇴"),
        CountryOption("SK", "Slovakia", "🇸🇰"),
        CountryOption("SI", "Slovenia", "🇸🇮"),
        CountryOption("ES", "Spain", "🇪🇸"),
        CountryOption("SE", "Sweden", "🇸🇪"),

        // Erasmus+ & European Associated Countries
        CountryOption("AL", "Albania", "🇦🇱"),
        CountryOption("AD", "Andorra", "🇦🇩"),
        CountryOption("BA", "Bosnia and Herzegovina", "🇧🇦"),
        CountryOption("GE", "Georgia", "🇬🇪"),
        CountryOption("IS", "Iceland", "🇮🇸"),
        CountryOption("LI", "Liechtenstein", "🇱🇮"),
        CountryOption("MD", "Moldova", "🇲🇩"),
        CountryOption("MC", "Monaco", "🇲🇨"),
        CountryOption("ME", "Montenegro", "🇲🇪"),
        CountryOption("MK", "North Macedonia", "🇲🇰"),
        CountryOption("NO", "Norway", "🇳🇴"),
        CountryOption("SM", "San Marino", "🇸🇲"),
        CountryOption("RS", "Serbia", "🇷🇸"),
        CountryOption("CH", "Switzerland", "🇨🇭"),
        CountryOption("TR", "Türkiye", "🇹🇷"),
        CountryOption("UA", "Ukraine", "🇺🇦"),
        CountryOption("GB", "United Kingdom", "🇬🇧"),
        CountryOption("VA", "Vatican City", "🇻🇦"),

        // Global / Other
        CountryOption("AR", "Argentina", "🇦🇷", isEuropean = false),
        CountryOption("AU", "Australia", "🇦🇺", isEuropean = false),
        CountryOption("BR", "Brazil", "🇧🇷", isEuropean = false),
        CountryOption("CA", "Canada", "🇨🇦", isEuropean = false),
        CountryOption("CL", "Chile", "🇨🇱", isEuropean = false),
        CountryOption("CN", "China", "🇨🇳", isEuropean = false),
        CountryOption("CO", "Colombia", "🇨🇴", isEuropean = false),
        CountryOption("EG", "Egypt", "🇪🇬", isEuropean = false),
        CountryOption("IN", "India", "🇮🇳", isEuropean = false),
        CountryOption("ID", "Indonesia", "🇮🇩", isEuropean = false),
        CountryOption("IL", "Israel", "🇮🇱", isEuropean = false),
        CountryOption("JP", "Japan", "🇯🇵", isEuropean = false),
        CountryOption("MX", "Mexico", "🇲🇽", isEuropean = false),
        CountryOption("MA", "Morocco", "🇲🇦", isEuropean = false),
        CountryOption("NZ", "New Zealand", "🇳🇿", isEuropean = false),
        CountryOption("SG", "Singapore", "🇸🇬", isEuropean = false),
        CountryOption("ZA", "South Africa", "🇿🇦", isEuropean = false),
        CountryOption("KR", "South Korea", "🇰🇷", isEuropean = false),
        CountryOption("TH", "Thailand", "🇹🇭", isEuropean = false),
        CountryOption("US", "United States", "🇺🇸", isEuropean = false),
        CountryOption("VN", "Vietnam", "🇻🇳", isEuropean = false)
    ).sortedBy { it.name }
}

/**
 * Chic Voyager Country Picker Modal Dialog
 * Aerodynamic surface, live search filter, emoji flags, and rapid selection.
 */
@Composable
fun VoyagerCountryPickerDialog(
    selectedCountry: String,
    onCountrySelected: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    val palette = LocalVoyagerPalette.current
    val haptic = LocalHapticFeedback.current

    var searchQuery by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    val filteredCountries = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            VoyagerCountryCatalog.allCountries
        } else {
            val q = searchQuery.trim().lowercase()
            VoyagerCountryCatalog.allCountries.filter {
                it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 400.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            color = palette.bg.elevated,
            border = BorderStroke(1.dp, palette.border.subtle),
            tonalElevation = 8.dp,
            shadowElevation = palette.shadow.cardElevation
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Eyebrow badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        tint = palette.brand.c500,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.country_picker_badge),
                        style = VoyagerTokens.Type.micro,
                        color = palette.brand.c500,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.profile_country),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.text.primary
                )
                Text(
                    text = stringResource(R.string.country_picker_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.text.secondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Sunken live search bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
                        .background(palette.surface.sunken)
                        .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.md))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.text.secondary,
                            modifier = Modifier.size(20.dp)
                        )

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = palette.text.primary,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(palette.brand.c500),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {}),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.country_picker_search_placeholder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.text.tertiary
                                    )
                                }
                                innerTextField()
                            }
                        )

                        AnimatedVisibility(
                            visible = searchQuery.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.country_picker_clear_search),
                                    tint = palette.text.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Filtered List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (filteredCountries.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.country_picker_no_results),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.text.tertiary
                                )
                            }
                        }
                    } else {
                        items(filteredCountries, key = { it.code }) { country ->
                            val isSelected = selectedCountry.equals(country.name, ignoreCase = true) ||
                                    selectedCountry.equals(country.code, ignoreCase = true)

                            CountryRowItem(
                                country = country,
                                isSelected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCountrySelected(country.name)
                                    onDismissRequest()
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.border.subtle)
                Spacer(modifier = Modifier.height(12.dp))

                // Close / Cancel Button
                TextButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        color = palette.text.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryRowItem(
    country: CountryOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalVoyagerPalette.current

    val itemBg = if (isSelected) {
        palette.brand.c500.copy(alpha = 0.12f)
    } else {
        palette.surface.card
    }

    val itemBorder = if (isSelected) {
        BorderStroke(1.dp, palette.brand.c500.copy(alpha = 0.45f))
    } else {
        BorderStroke(0.5.dp, palette.border.subtle.copy(alpha = 0.4f))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VoyagerTokens.Radius.sm))
            .background(itemBg)
            .border(itemBorder, RoundedCornerShape(VoyagerTokens.Radius.sm))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = palette.brand.c500.copy(alpha = 0.2f)),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Flag emoji
            Text(
                text = country.flagEmoji,
                fontSize = 20.sp
            )

            // Country Name
            Text(
                text = country.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isSelected) palette.brand.c500 else palette.text.primary
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Code pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.surface.sunken)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = country.code,
                    style = VoyagerTokens.Type.micro,
                    color = palette.text.tertiary
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(palette.brand.c500),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Selected",
                        tint = palette.text.inverse,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
