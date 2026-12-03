package io.github.openwarpkit.warpscout.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.R
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun UpdateEmblem(progress: Float?, moving: Boolean = true, modifier: Modifier = Modifier) {
    val phase = if (moving) rememberInfiniteTransition(label = "download wave").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1800, easing = LinearEasing)),
        label = "wave phase"
    ) else null
    val colors = MaterialTheme.colorScheme
    val path = remember { Path() }
    val fraction = progress?.coerceIn(0f, 1f)
    val semantics = if (fraction == null) Modifier.progressSemantics() else Modifier.progressSemantics(fraction)
    Box(modifier.size(144.dp).then(semantics), contentAlignment = Alignment.Center) {
        Box(Modifier.size(106.dp).background(colors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.warpscout_cloud), null, Modifier.size(82.dp))
        }
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2 - 7.dp.toPx()
            val wave = 2.8.dp.toPx()
            val cycle = phase?.value ?: 0f
            val start = if (fraction == null) cycle * 360f - 90f else -90f
            val sweep = (fraction ?: .72f) * 360f
            if (sweep < 357f) {
                drawArc(colors.outlineVariant, start + sweep + 3f, (354f - sweep).coerceAtLeast(0f), false,
                    Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            }
            if (sweep > 0) {
                path.reset()
                val steps = ceil(sweep / 2).toInt().coerceAtLeast(1)
                for (i in 0..steps) {
                    val angle = (start + sweep * i / steps) * PI / 180
                    val radius = r + wave * sin(10 * angle - cycle * 2 * PI)
                    val x = center.x + (radius * cos(angle)).toFloat()
                    val y = center.y + (radius * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, colors.primary, style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
