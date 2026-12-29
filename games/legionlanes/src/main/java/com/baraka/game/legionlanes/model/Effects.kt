package com.baraka.game.legionlanes.model

object Fx {
    const val SPARK = 0 
    const val PUFF = 1
    const val RING = 2
    const val CHUNK = 3
    const val SOUL = 4
}

/** Fixed-capacity particle pool (struct of arrays). Oldest particle is recycled when full. */
class Particles(val capacity: Int) {
    val kind = IntArray(capacity)
    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    /** Height above the ground in lane units. */
    val z = FloatArray(capacity)
    val vx = FloatArray(capacity)
    val vy = FloatArray(capacity)
    val vz = FloatArray(capacity)
    val life = FloatArray(capacity)
    val maxLife = FloatArray(capacity)
    val size = FloatArray(capacity)
    val color = IntArray(capacity)
    private var head = 0
    var highWater = 0
        private set

    fun add(kind: Int, x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float, life: Float, size: Float, color: Int) {
        val i = head
        head = (head + 1) % capacity
        if (i >= highWater) highWater = i + 1
        this.kind[i] = kind; this.x[i] = x; this.y[i] = y; this.z[i] = z
        this.vx[i] = vx; this.vy[i] = vy; this.vz[i] = vz
        this.life[i] = life; this.maxLife[i] = life; this.size[i] = size; this.color[i] = color
    }

    fun update(dt: Float) {
        for (i in 0 until highWater) {
            if (life[i] <= 0f) continue
            life[i] -= dt
            x[i] += vx[i] * dt
            y[i] += vy[i] * dt
            z[i] += vz[i] * dt
            if (kind[i] == Fx.CHUNK) {
                vz[i] -= 2.6f * dt
                if (z[i] < 0f) { z[i] = 0f; vz[i] = -vz[i] * 0.3f }
            }
        }
    }

    fun clear() { for (i in 0 until capacity) life[i] = 0f }
}

/** Floating labels (damage numbers, +1, ...). Fixed capacity, oldest recycled. */
class FloatTexts(val capacity: Int) {
    val text = Array(capacity) { "" }
    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val z = FloatArray(capacity)
    val life = FloatArray(capacity)
    val maxLife = FloatArray(capacity)
    val color = IntArray(capacity)
    val scale = FloatArray(capacity)
    private var head = 0

    fun add(s: String, x: Float, y: Float, color: Int, scale: Float = 1f, life: Float = 0.8f) {
        val i = head
        head = (head + 1) % capacity
        text[i] = s; this.x[i] = x; this.y[i] = y; z[i] = 0.35f
        this.life[i] = life; maxLife[i] = life; this.color[i] = color; this.scale[i] = scale
    }

    fun update(dt: Float) {
        for (i in 0 until capacity) {
            if (life[i] <= 0f) continue
            life[i] -= dt
            z[i] += 0.55f * dt
        }
    }

    fun clear() { for (i in 0 until capacity) life[i] = 0f }
}
