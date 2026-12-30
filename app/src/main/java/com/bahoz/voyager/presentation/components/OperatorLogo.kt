package com.bahoz.voyager.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.RailOperatorBrand

@Composable
fun OperatorLogoChip(
    brand: RailOperatorBrand,
    height: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (brand.assetFile != null) {
        val model = remember(brand.assetFile) {
            ImageRequest.Builder(context)
                .data("file:///android_asset/logos/${brand.assetFile}")
                .decoderFactory(SvgDecoder.Factory())
                .build()
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .height(height)
                .widthIn(min = 28.dp, max = 52.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            AsyncImage(
                model = model,
                contentDescription = brand.badgeText,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxHeight()
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .height(height)
                .clip(RoundedCornerShape(4.dp))
                .background(brand.bgColor)
                .padding(horizontal = 6.dp)
        ) {
            Text(
                text = brand.badgeText,
                style = VoyagerTokens.Type.micro.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.2.sp
                ),
                color = brand.fgColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// Trigger CI build
