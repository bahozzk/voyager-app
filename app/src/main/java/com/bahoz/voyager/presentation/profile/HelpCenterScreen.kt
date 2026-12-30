package com.bahoz.voyager.presentation.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerTopBar

data class FaqItem(val question: String, val answer: String)

@Composable
fun HelpCenterScreen(
    onNavigateBack: () -> Unit
) {
    val palette = VoyagerTokens.Palette
    val faqs = listOf(
        FaqItem(
            question = stringResource(R.string.help_faq_1_q),
            answer = stringResource(R.string.help_faq_1_a)
        ),
        FaqItem(
            question = stringResource(R.string.help_faq_delay_q),
            answer = stringResource(R.string.help_faq_delay_a)
        ),
        FaqItem(
            question = stringResource(R.string.help_faq_3_q),
            answer = stringResource(R.string.help_faq_3_a)
        ),
        FaqItem(
            question = stringResource(R.string.help_faq_offline_q),
            answer = stringResource(R.string.help_faq_offline_a)
        )
    )

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.help_screen_title),
                onBack = onNavigateBack
            )
        },
        containerColor = palette.bg.base
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(palette.bg.base),
            contentPadding = PaddingValues(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.md)
        ) {
            item {
                Text(
                    text = stringResource(R.string.help_faq_header),
                    style = VoyagerTokens.Type.micro,
                    color = palette.text.tertiary,
                    modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                )
            }

            items(
                count = faqs.size,
                key = { it },
                contentType = { "faq" }
            ) { index ->
                FaqExpandableCard(faq = faqs[index])
            }
        }
    }
}

@Composable
private fun FaqExpandableCard(faq: FaqItem) {
    var expanded by remember { mutableStateOf(false) }
    val palette = VoyagerTokens.Palette

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = VoyagerTokens.Motion.fastMs),
        label = "faqChevron"
    )

    VoyagerGlassCard(
        onClick = { expanded = !expanded },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = faq.question,
                style = VoyagerTokens.Type.bodyBold,
                color = palette.text.primary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.brand.c500,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))
                Text(
                    text = faq.answer,
                    style = VoyagerTokens.Type.caption,
                    color = palette.text.secondary,
                    lineHeight = 20.sp
                )
            }
        }
    }
}
