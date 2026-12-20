package com.example.abhayhealth.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.abhayhealth.core.designsystem.theme.BodyFontFamily
import com.example.abhayhealth.core.designsystem.theme.DisplayFontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.abhayhealth.R

/**
 * Official JeevaSutra Master Brand Logo Component.
 * Pixel-perfect implementation matching official brand asset specification.
 */
@Composable
fun AbhayHealthBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    shape: Shape = CircleShape,
    elevation: Dp = 2.dp,
    showText: Boolean = false,
    showTagline: Boolean = false,
    textColor: Color = MaterialTheme.colorScheme.onBackground
) {
    if (showText) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LogoIconBox(size = size, shape = shape, elevation = elevation)
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "JeevaSutra",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                color = textColor,
                textAlign = TextAlign.Center
            )
            
            if (showTagline) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = BodyFontFamily,
                        fontSize = 11.sp
                    ),
                    color = textColor.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LogoIconBox(
            modifier = modifier,
            size = size,
            shape = shape,
            elevation = elevation
        )
    }
}

@Composable
private fun LogoIconBox(
    size: Dp,
    shape: Shape,
    elevation: Dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = true,
                ambientColor = Color(0xFF12A39A).copy(alpha = 0.28f),
                spotColor = Color(0xFF061325).copy(alpha = 0.4f)
            ),
        shape = shape,
        color = Color(0xFF061325),
        border = BorderStroke(
            width = 1.dp,
            color = Color(0xFF12A39A).copy(alpha = 0.6f)
        )
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_abhay_logo),
            contentDescription = stringResource(id = R.string.app_name),
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Full Horizontal Master Brand Logo Banner.
 */
@Composable
fun JeevaSutraFullBrandBanner(
    modifier: Modifier = Modifier,
    height: Dp = 60.dp
) {
    Image(
        painter = painterResource(id = R.drawable.ic_abhay_logo),
        contentDescription = "JeevaSutra Master Brand Logo",
        contentScale = ContentScale.Fit,
        alignment = Alignment.Center,
        modifier = modifier.height(height)
    )
}

/**
 * Compact horizontal badge for TopAppBars and Section Headers.
 */
@Composable
fun AbhayHealthHeaderBadge(
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    title: String = stringResource(id = R.string.app_name),
    subtitle: String? = null
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AbhayHealthBrandLogo(
            size = iconSize,
            shape = CircleShape,
            elevation = 1.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
