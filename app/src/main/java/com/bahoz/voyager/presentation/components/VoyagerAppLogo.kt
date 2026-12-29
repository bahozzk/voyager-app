package com.bahoz.voyager.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.bahoz.voyager.R

@Composable
fun VoyagerAppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    cornerRadius: Dp = 20.dp
) {
    val context = LocalContext.current
    val appIconBitmap = remember(context) {
        context.packageManager
            .getApplicationIcon(context.packageName)
            .toBitmap(width = 256, height = 256)
            .asImageBitmap()
    }

    Image(
        bitmap = appIconBitmap,
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
    )
}
