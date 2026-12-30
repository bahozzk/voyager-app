package com.bahoz.voyager.presentation.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTheme
import com.bahoz.voyager.core.theme.VoyagerTokens

// ──────────────────────────────────────────────────────────────
// Component Previews (Light, Dark, OLED) (§4.9)
// ──────────────────────────────────────────────────────────────

@Preview(name = "Components - Dark", showBackground = true, backgroundColor = 0xFF0B0E14)
@Composable
private fun ComponentsDarkPreview() {
    VoyagerTheme(darkTheme = true, pureBlack = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatHero(value = "12", label = "Days Until Departure")
            VoyagerButton(label = "Book Ticket", onClick = {})
            RouteProgressBar(progress = 0.65f, startLabel = "Paris Gare de Lyon", endLabel = "Marseille St-Charles")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoyagerBadge(tone = BadgeTone.BRAND, label = "High-Speed")
                VoyagerBadge(tone = BadgeTone.INFO, label = "Rail Teal")
                VoyagerBadge(tone = BadgeTone.SUCCESS, label = "Direct")
            }
        }
    }
}

@Preview(name = "Components - Light", showBackground = true, backgroundColor = 0xFFF8F9FA)
@Composable
private fun ComponentsLightPreview() {
    VoyagerTheme(darkTheme = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatHero(value = "4 / 33", label = "Countries Explored")
            VoyagerButton(label = "Find Trains", onClick = {})
            RouteProgressBar(progress = 0.40f, startLabel = "Amsterdam", endLabel = "Berlin Hbf")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoyagerBadge(tone = BadgeTone.BRAND, label = "Fastest")
                VoyagerBadge(tone = BadgeTone.INFO, label = "Bus Connection")
            }
        }
    }
}

@Preview(name = "Components - OLED", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ComponentsOledPreview() {
    VoyagerTheme(darkTheme = true, pureBlack = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            VoyagerGlassCard(variant = VoyagerCardVariant.Featured) {
                Text("Featured Trip Card", style = VoyagerTokens.Type.h2, color = VoyagerTokens.Palette.text.primary)
                RouteProgressBar(progress = 0.8f, startLabel = "Zurich HB", endLabel = "Milano Centrale")
            }
            VoyagerButton(label = "Start Adventure", onClick = {})
        }
    }
}
