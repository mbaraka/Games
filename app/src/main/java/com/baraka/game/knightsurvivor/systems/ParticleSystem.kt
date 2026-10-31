package com.baraka.game.knightsurvivor.systems

import com.baraka.game.knightsurvivor.model.EntityIdGenerator
import com.baraka.game.knightsurvivor.model.Particle
import com.baraka.game.knightsurvivor.model.Vec2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Moves/ages/prunes decorative [Particle]s, and knows how to build the two burst shapes
 * this game currently uses: a small spark for a hit, a bigger one for a death. Both are
 * "shoot particles outward in random directions" — only the count/speed/size/lifetime
 * differ — so a future third burst type (e.g. a level-up sparkle) is just another small
 * function here, not a new concept.
 */
object ParticleSystem {

    fun step(particles: List<Particle>, dtMs: Long, dtSeconds: Float): List<Particle> =
        particles.mapNotNull { particle ->
            val newAgeMs = particle.ageMs + dtMs
            if (newAgeMs >= particle.lifeMs) {
                null
            } else {
                particle.copy(position = particle.position + particle.velocity * dtSeconds, ageMs = newAgeMs)
            }
        }

    /** A handful of quick, short-lived sparks — feedback for a weapon landing a hit. */
    fun hitSpark(position: Vec2, colorArgb: Long, random: Random = Random.Default): List<Particle> =
        burst(position, count = 5, speedRange = 60f..140f, lifeMs = 220L, sizeRange = 2f..4f, random = random) { colorArgb }

    /**
     * A kill deserves a small explosion, not just a bigger version of a hit spark: warm
     * fire-toned shrapnel (regardless of the enemy's own color, like the reference video's
     * orange bursts) plus one bright, stationary flash particle for the initial "pop".
     */
    fun deathBurst(position: Vec2, colorArgb: Long, random: Random = Random.Default): List<Particle> {
        val shrapnel = burst(position, count = 14, speedRange = 90f..260f, lifeMs = 420L, sizeRange = 3f..7f, random = random) {
            FIRE_COLORS[random.nextInt(FIRE_COLORS.size)]
        }
        val flash = Particle(
            id = EntityIdGenerator.next(),
            position = position,
            velocity = Vec2.ZERO,
            colorArgb = 0xFFFFF9C4,
            size = 26f,
            lifeMs = 140L
        )
        return shrapnel + flash
    }

    private val FIRE_COLORS = longArrayOf(0xFFFFEB3B, 0xFFFFC107, 0xFFFF9800, 0xFFFF5722, 0xFFF44336)

    private fun burst(
        position: Vec2,
        count: Int,
        speedRange: ClosedFloatingPointRange<Float>,
        lifeMs: Long,
        sizeRange: ClosedFloatingPointRange<Float>,
        random: Random,
        color: () -> Long
    ): List<Particle> = (0 until count).map {
        val angle = random.nextFloat() * (2f * Math.PI.toFloat())
        val speed = lerp(speedRange, random.nextFloat())
        val velocity = Vec2(cos(angle) * speed, sin(angle) * speed)

        Particle(
            id = EntityIdGenerator.next(),
            position = position,
            velocity = velocity,
            colorArgb = color(),
            size = lerp(sizeRange, random.nextFloat()),
            lifeMs = lifeMs
        )
    }

    private fun lerp(range: ClosedFloatingPointRange<Float>, fraction: Float): Float =
        range.start + fraction * (range.endInclusive - range.start)
}
