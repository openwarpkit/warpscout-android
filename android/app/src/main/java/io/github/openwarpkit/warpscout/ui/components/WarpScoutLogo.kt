package io.github.openwarpkit.warpscout.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.R

@Composable
internal fun WarpScoutLogo(width: Dp = 286.dp) {
    val cloud = painterResource(R.drawable.warpscout_cloud)
    Box(Modifier.size(width, width * (190f / 286f)), contentAlignment = Alignment.Center) {
        Image(cloud, null, Modifier.fillMaxSize().offset(y = width * (10f / 286f)),
            contentScale = ContentScale.FillWidth, colorFilter = ColorFilter.tint(Color(0xFF9D3800)))
        Image(cloud, null, Modifier.fillMaxSize().offset(y = width * (5f / 286f)),
            contentScale = ContentScale.FillWidth, colorFilter = ColorFilter.tint(Color(0xFFD95000)))
        Image(cloud, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillWidth)
    }
}
