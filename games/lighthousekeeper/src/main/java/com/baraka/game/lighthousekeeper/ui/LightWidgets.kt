package com.baraka.game.lighthousekeeper.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Every colour used by Lighthouse Keeper's own screens, decided before any screen was built. */
internal object LightColors {
    val Bg = Color(0xFF0A1420)
    val Card = Color(0xFF142334)
    val Bar = Color(0xFF0E1C2B)
    val Water = Color(0xFF0D2A40)
    val WaterDeep = Color(0xFF071622)
    val Wall = Color(0xFF1C2E40)
    val Beam = Color(0xFFFFD75E)
    val BeamDim = Color(0xFF5A6B52)
    val Mirror = Color(0xFFBFD8E8)
    val MirrorFixed = Color(0xFF7A6250)
    val Source = Color(0xFFE8B23A)
    val TargetLit = Color(0xFF6FE3A6)
    val TargetUnlit = Color(0xFF3C5E6E)
    val Accent = Color(0xFFFFD75E)
    val OnAccent = Color(0xFF231B06)
    val Text = Color.White
    val Muted = Color(0xFFA9BBCB)
    val Good = Color(0xFF6FE3A6)
    val Bad = Color(0xFFFF6E6E)
    val Danger = Color(0xFFB3261E)
    val Locked = Color(0xFF3A4654)

    // Rescue (pin-pull) level tokens.
    val StoneLedge = Color(0xFF52606E)
    val StoneLedgeDark = Color(0xFF384450)
    val Fire = Color(0xFFFF8A3D)
    val WaterHazard = Color(0xFF4FC3F7)
    val Plank = Color(0xFFB8864A)
    val PlankDark = Color(0xFF7A5428)
    val PinRing = Color(0xFFDDE3E8)
    val Hero = Color(0xFFE05353)
    val Shaft = Color(0xFF0C1824)
}

/**
 * The one button used on Lighthouse Keeper screens. Colours are always explicit - Material would
 * otherwise pick a black label for our dark custom containers.
 */
@Composable
internal fun LightButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val container = when {
        danger -> LightColors.Danger
        primary -> LightColors.Accent
        else -> Color(0xFF233247)
    }
    val content = if (primary) LightColors.OnAccent else Color.White
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = 0.4f),
            disabledContentColor = content.copy(alpha = 0.4f)
        )
    ) {
        Text(text, color = if (enabled) content else content.copy(alpha = 0.6f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
