package it.arcanum

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.arcanum.domain.Profile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val MagicGold = Color(0xFFEAC88D)
internal val MagicTeal = Color(0xFF81E4D6)
internal val MagicInk = Color(0xFF0C121E)
internal val MagicAsh = Color(0xFFC1CCDB)
internal val MagicFlame = Color(0xFFFFB355)
internal val MagicIce = Color(0xFF81DAFF)
internal val MagicRose = Color(0xFFFF9299)

/** The illustrated relic floats above the mortar. The clock drives drawing, not screen recomposition. */
@Composable
private fun EnchantedRelic(
    kind: RelicKind, tint: Color, reduced: Boolean, change: Any, modifier: Modifier
) {
    val clock = if (reduced) rememberUpdatedState(0f) else {
        val orbit = rememberInfiniteTransition(label = "Luce nel mortaio")
        orbit.animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "Scintille")
    }
    val wave = remember { Animatable(1f) }
    LaunchedEffect(change, reduced) {
        if (reduced) wave.snapTo(1f) else {
            wave.snapTo(0f)
            wave.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val t = clock.value
            val radius = size.minDimension / 2f
            val pulse = cos(2 * PI * t).toFloat()
            val intensity = .64f + .08f * pulse + .27f * (1f - wave.value)
            drawCircle(
                Brush.radialGradient(listOf(tint.copy(intensity), tint.copy(.26f), Color.Transparent),
                    center, radius), radius
            )
            if (!reduced) {
                repeat(22) { i ->
                    val age = (2 * t + i * .38197f) % 1f
                    val angle = age * PI * 2 + i * 4.5
                    val sway = (.48f + age * .43f) * radius
                    val x = center.x + sin(angle).toFloat() * sway
                    val y = center.y + radius * (.86f - 1.8f * age)
                    val light = if (i % 3 == 0) MagicGold else tint
                    val alpha = sin(PI * age).toFloat().coerceIn(0f, 1f)
                    drawCircle(light.copy(alpha * .18f), radius * .046f, Offset(x, y))
                    drawCircle(light.copy(alpha), radius * .015f, Offset(x, y))
                }
            }
        }
        Relic(kind, Modifier.fillMaxSize(.68f).graphicsLayer {
            translationY = if (reduced) 0f else 4.dp.toPx() * sin(clock.value * PI * 2).toFloat()
            scaleX = .85f + .15f * wave.value
            scaleY = scaleX
        })
    }
}

@Composable
internal fun LabHero(
    profile: Profile, relic: RelicKind, tint: Color, change: Any, reduced: Boolean
) {
    Box(Modifier.fillMaxWidth().height(223.dp)) {
        Painting(R.drawable.laboratorio, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to MagicInk.copy(.9f), .31f to MagicInk.copy(.14f), .58f to Color.Transparent,
            .80f to MagicInk.copy(.72f), 1f to MagicInk
        )))
        Atmosphere(Modifier.matchParentSize(), reduced)
        EnchantedRelic(relic, tint, reduced, change, Modifier.align(Alignment.Center).size(145.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("MAGIA", Modifier.weight(1f), color = MagicGold, letterSpacing = 3.sp,
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Relic(RelicKind.GOLD, Modifier.size(26.dp), "Oro")
            Text(profile.gold.toString(), color = MagicGold, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(6.dp))
            Relic(RelicKind.ESSENCE, Modifier.size(26.dp), "Essenza")
            Text(profile.essence.toString(), color = Color(0xFFE6CCFF), fontWeight = FontWeight.SemiBold)
        }
        Text("Laboratorio", Modifier.align(Alignment.BottomCenter).semantics { heading() },
            color = Color(0xFFFFEDCC), fontFamily = Titles, style = MaterialTheme.typography.headlineLarge)
    }
}

@Composable
internal fun RunicRule(ink: Color = MagicGold) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(
        listOf(Color.Transparent, ink.copy(alpha = .52f), Color.Transparent)
    )))
}

@Composable
internal fun LabHeading(label: String) {
    Text(label, style = MaterialTheme.typography.titleLarge, fontFamily = Titles, textAlign = TextAlign.Center,
        color = MagicGold, modifier = Modifier.fillMaxWidth().semantics { heading() })
}

@Composable
internal fun LabHint(label: String, tint: Color = MagicAsh) {
    Text(label, color = tint, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth())
}

/** A chosen ingredient has a lit inscription, a gilded underline and a spoken selected state. */
@Composable
internal fun RowScope.LabChoice(
    selected: Boolean, label: String, kind: RelicKind, tint: Color, detail: String,
    reduced: Boolean, select: () -> Unit
) {
    val glow = animateFloatAsState(
        if (selected) 1f else 0f,
        animationSpec = tween(if (reduced) 0 else 210), label = "Scelta della runa"
    )
    Row(
        Modifier.weight(1f).heightIn(min = 60.dp)
            .selectable(selected, role = Role.RadioButton, onClick = select)
            .drawBehind {
                val alpha = glow.value
                if (alpha > 0) {
                    drawRect(Brush.verticalGradient(listOf(
                        Color.Transparent, tint.copy(alpha = .14f * alpha)
                    )))
                    drawLine(Brush.horizontalGradient(listOf(
                        Color.Transparent, tint.copy(alpha = alpha), Color.Transparent
                    )), Offset(0f, size.height), Offset(size.width, size.height), 1.5.dp.toPx())
                }
            }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Relic(kind, Modifier.size(42.dp).graphicsLayer { this.alpha = .7f + .3f * glow.value })
        Column(Modifier.weight(1f)) {
            Text(label, color = if (selected) tint else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, fontSize = 15.sp)
            Text(detail, color = MagicAsh, style = MaterialTheme.typography.labelMedium)
        }
    }
}
