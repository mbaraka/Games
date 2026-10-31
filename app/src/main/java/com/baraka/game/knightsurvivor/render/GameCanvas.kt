package com.baraka.game.knightsurvivor.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.baraka.game.knightsurvivor.model.GameState
import com.baraka.game.knightsurvivor.model.KnightDesign

/**
 * Renders one frame of [state], layering arena -> gems -> weapon effects -> enemies ->
 * projectiles -> hit/death particles -> player(s). Reports its measured size in dp (not raw
 * device pixels) via [onSizeMeasured], so the simulation (speeds/radii in GameTunables,
 * tuned assuming roughly a 400x640 reference) plays out at the same relative scale on every
 * device instead of shrinking on high-density phones - a 1080x2400 screen at 3x density has
 * nearly 3x the raw pixels of what those numbers were tuned against, which is why enemies and
 * movement read as small/slow on a real phone (see docs/feedback-backlog.md F10). Draws are
 * scaled back up from that dp-ish world space to the canvas's actual pixels by [density].
 *
 * [knightDesign] and [partnerKnightDesign] are passed in separately from [state] rather
 * than living on [GameState]: they're purely cosmetic (see model/KnightDesign.kt's KDoc)
 * and never need to reach systems/, so they stay UI-level state in
 * ui/KnightSurvivorScreen.kt instead of polluting the gameplay model. [partnerKnightDesign]
 * is only drawn when [GameState.partner] is non-null (a co-op run).
 */
@Composable
fun GameCanvas(
    state: GameState,
    knightDesign: KnightDesign,
    partnerKnightDesign: KnightDesign = KnightDesign.SWORN_BLADE,
    onSizeMeasured: (widthDp: Float, heightDp: Float) -> Unit
) {
    val density = LocalDensity.current
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size -> onSizeMeasured(size.width / density.density, size.height / density.density) }
    ) {
        scale(density.density, Offset.Zero) {
            drawArena(state.arenaSize)
            drawXpGems(state.xpGems)
            drawHealthPickups(state.healthPickups)
            drawWeaponActivationEffects(state.recentWeaponActivations, state.elapsedMs)
            drawEnemies(state.enemies, state.elapsedMs)
            drawProjectiles(state.projectiles)
            drawEnemyProjectiles(state.enemyProjectiles)
            drawParticles(state.particles)
            drawPlayers(state.player, state.partner, knightDesign, partnerKnightDesign, state.elapsedMs)
        }
    }
}
