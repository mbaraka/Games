package com.baraka.game.legionlanes.systems

import com.baraka.game.legionlanes.model.BannerEvent
import com.baraka.game.legionlanes.model.Fx
import com.baraka.game.legionlanes.model.Level
import com.baraka.game.legionlanes.model.SpawnGateEvent
import com.baraka.game.legionlanes.model.SpawnMonsterEvent
import com.baraka.game.legionlanes.model.FloatTexts
import com.baraka.game.legionlanes.model.Gate
import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.GateKind
import com.baraka.game.legionlanes.model.Monster
import com.baraka.game.legionlanes.model.MonsterType
import com.baraka.game.legionlanes.model.Particles
import com.baraka.game.legionlanes.model.Shot
import com.baraka.game.legionlanes.model.Wall
import com.baraka.game.legionlanes.model.Weapon
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Event bits set during [LaneGame.update]; the screen reads and clears them to play sounds/haptics. */
object Ev {
    const val SHOOT = 1
    const val HIT = 2
    const val KILL = 4
    const val GATE_WARRIOR = 8
    const val GATE_WEAPON = 16
    const val WALL_HIT = 32
    const val WALL_BREAK = 64
    const val BITE = 128
    const val WAVE = 256
    const val BOSS = 512
    const val OVER = 1024
    const val GATE_MISSED = 2048
}

/**
 * The whole simulation: no drawing, no Android. The renderer reads the public pools; the screen feeds
 * [targetX] from touch and calls [update] once per frame.
 *
 * World: x in lane units (lanes at -1, 0, +1), y = depth (0 = the squad's line, 1 = horizon).
 * Gates and walls ride the ground ([GROUND_SPEED]); monsters walk towards the squad on their own speed.
 *
 * @param demo attract mode for the menu backdrop: the squad cannot die and nothing is saved.
 */
class LaneGame(
    val demo: Boolean = false,
    val hero: Hero = Hero.LEGIONNAIRE,
    seed: Long = System.nanoTime(),
    /** A campaign level: scripted spawns, a goal and stars instead of endless waves. */
    val level: Level? = null
) {

    enum class Phase { PLAYING, DYING, OVER }

    private val rng = Random(seed)

    val monsters = Array(MAX_MONSTERS) { Monster() }
    val shots = Array(MAX_SHOTS) { Shot() }
    val walls = Array(MAX_WALLS) { Wall() }
    val gates = Array(MAX_GATES) { Gate() }
    val fx = Particles(MAX_PARTICLES)
    val texts = FloatTexts(MAX_TEXTS)

    var phase = Phase.PLAYING; private set
    var time = 0f; private set
    var wave = 0; private set
    var score = 0; private set
    var kills = 0; private set

    var warriors = level?.startWarriors ?: hero.startWarriors; private set
    var weapon = level?.startWeapon ?: Weapon.SLING; private set
    /** Extra damage levels earned from gates once the weapon ladder is maxed (+15% each). */
    var power = 0; private set

    /** Squad world x (smoothed towards [targetX]). */
    var squadX = 0f; private set
    var targetX = 0f

    /** Bits from [Ev] raised since the screen last cleared them. */
    var events = 0
    var shake = 0f; private set
    /** Red flash when bitten, 1 -> 0. */
    var hurt = 0f; private set
    var squadRecoil = 0f; private set

    var bannerText = ""; private set
    var bannerTimer = 0f; private set
    var bannerBoss = false; private set

    var godMode = false
    var showDamageNumbers = true

    /** The strongest live boss, for the boss bar (null when none). */
    var boss: Monster? = null; private set

    private var uidSeq = 1
    private var groupSeq = 1
    private var fireTimer = 0.3f
    private var spawnLeft = 0
    private var spawnTimer = 0f
    private var spawnInterval = 1.4f
    private var bossPending = false
    private var gapTimer = 1.5f
    private var recruitTimer = 3.2f
    private var armouryTimer = 6.5f
    private var dyingTimer = 0f

    // Level mode bookkeeping
    private var evIndex = 0
    private var finishTimer = -1f
    /** Level mode: 0 running, 1 cleared, 2 goal missed / squad lost. */
    var levelResult = 0; private set
    /** Stars earned (0-3), valid once [levelResult] is set. */
    var stars = 0; private set
    /** Length of the script in seconds, so the HUD can show progress. */
    val levelLength: Float = level?.events?.lastOrNull()?.t ?: 0f

    init {
        if (level == null) startWave(1)
        else {
            wave = level.tier; banner(level.name.uppercase(), false)
            RunLog.i("LEVEL START ${level.label} '${level.name}' hero=${hero.name} warriors=$warriors weapon=${weapon.shortName} goal=${level.goalWarriors} hpMult=${level.hpMult}")
        }
    }

    // ---------------------------------------------------------------- public queries

    /** -1 / 0 / +1: the lane the squad currently stands in. */
    fun squadLane(): Int = if (squadX < -0.5f) -1 else if (squadX > 0.5f) 1 else 0

    fun liveMonsters(): Int {
        var n = 0
        for (i in monsters.indices) if (monsters[i].active && monsters[i].dying <= 0f) n++
        return n
    }

    /** Warriors that actually fire (the rest add bonus damage). */
    fun shooters(): Int = min(warriors, MAX_SHOOTERS)

    fun damageMultiplier(): Float =
        (1f + EXTRA_WARRIOR_BONUS * (warriors - shooters())) * (1f + POWER_BONUS * power) * hero.damage

    // ---------------------------------------------------------------- main update

    fun update(dt: Float) {
        if (dt <= 0f) return
        time += dt
        shake = max(0f, shake - dt * 2.4f)
        hurt = max(0f, hurt - dt * 2.2f)
        squadRecoil = max(0f, squadRecoil - dt * 7f)
        if (bannerTimer > 0f) bannerTimer -= dt
        fx.update(dt)
        texts.update(dt)

        if (phase == Phase.OVER) { updateMonsters(dt, false); return }
        if (phase == Phase.DYING) {
            dyingTimer -= dt
            updateMonsters(dt, false)
            if (dyingTimer <= 0f) { phase = Phase.OVER; events = events or Ev.OVER; if (level != null) { levelResult = 2; stars = 0 } }
            return
        }

        squadX += (clampX(targetX) - squadX) * min(1f, 14f * dt)
        if (level == null) { updateWaves(dt); updateGateDirector(dt) } else updateLevel(dt)
        updateFire(dt)
        updateShots(dt)
        updateMonsters(dt, true)
        updateGroundObjects(dt)
        boss = findBoss()
        logStatus(dt)
    }

    // Balance metrics, read by the log and the simulator
    /** Bites that landed on the squad (blocked bites not counted). */
    var bites = 0; private set
    var warriorsLost = 0; private set
    /** Smallest depth any live monster reached this run: 1 = never left the horizon, 0.03 = reached the line. */
    var closestMonsterY = 2f; private set
    var gatesTaken = 0; private set

    private var statusTimer = 0f

    private fun t1(): String = (Math.round(time * 10f) / 10f).toString()

    /** One-line state snapshot every 2 s so a run can be replayed from the log. */
    private fun logStatus(dt: Float) {
        if (!RunLog.on) return
        statusTimer -= dt
        if (statusTimer > 0f) return
        statusTimer = 2f
        var mid = 0; var close = 0
        for (i in monsters.indices) { val m = monsters[i]; if (m.active && m.dying <= 0f) { mid++; if (m.y < 0.4f) close++ } }
        var gt = 0; var wl = 0
        for (i in gates.indices) if (gates[i].active && gates[i].state == 0) gt++
        for (i in walls.indices) if (walls[i].active && walls[i].crumble <= 0f) wl++
        RunLog.i("t=${t1()} STATUS lane=${squadLane()} warriors=$warriors weapon=${weapon.shortName} monsters=$mid (near $close) gates=$gt walls=$wl kills=$kills")
    }

    private fun clampX(x: Float) = if (x < -1.25f) -1.25f else if (x > 1.25f) 1.25f else x

    // ---------------------------------------------------------------- waves

    private fun hpScale(w: Int): Float = 1f + 0.22f * (w - 1) + 0.012f * (w - 1) * (w - 1)

    private fun startWave(w: Int) {
        wave = w
        spawnLeft = min(6 + 2 * w, 36)
        spawnInterval = max(0.45f, 1.5f - 0.06f * w)
        spawnTimer = 1.0f
        bossPending = w % 5 == 0
        banner(if (bossPending) "WAVE $w  -  BOSS" else "WAVE $w", bossPending)
        events = events or Ev.WAVE
    }

    private fun updateWaves(dt: Float) {
        if (spawnLeft > 0) {
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                spawnMonster(pickType(wave))
                spawnLeft--
                spawnTimer = spawnInterval * (0.7f + rng.nextFloat() * 0.6f)
                if (spawnLeft == 0) gapTimer = if (bossPending) 2.2f else 4.5f
            }
        } else if (bossPending) {
            gapTimer -= dt
            if (gapTimer <= 0f) {
                bossPending = false
                spawnMonster(if ((wave / 5) % 2 == 1) MonsterType.OGRE_CHIEF else MonsterType.DEMON_LORD)
                events = events or Ev.BOSS
                gapTimer = 9f
            }
        } else {
            gapTimer -= dt
            if (gapTimer <= 0f) startWave(wave + 1)
        }
    }

    // ---------------------------------------------------------------- campaign level director

    private fun updateLevel(dt: Float) {
        val lv = level ?: return
        val ev = lv.events
        while (evIndex < ev.size && ev[evIndex].t <= time) {
            val e = ev[evIndex]
            val done = when (e) {
                is SpawnMonsterEvent -> {
                    val m = spawnMonster(e.type)
                    if (m != null) {
                        if (!e.type.boss) { m.baseX = e.x; m.x = e.x }
                        if (e.type.boss) events = events or Ev.BOSS
                    }
                    m != null
                }
                is SpawnGateEvent -> spawnLevelGate(e)
                is BannerEvent -> { banner(e.text, e.text.contains("OGRE") || e.text.contains("DEMON")); true }
            }
            if (!done) break        // pool full: retry next frame
            evIndex++
        }
        if (evIndex >= ev.size && finishTimer < 0f && groundIsClear()) finishTimer = 0.9f
        if (finishTimer >= 0f) {
            finishTimer -= dt
            if (finishTimer <= 0f) finishLevel(lv)
        }
    }

    private fun groundIsClear(): Boolean {
        for (i in monsters.indices) if (monsters[i].active && monsters[i].dying <= 0f) return false
        for (i in gates.indices) if (gates[i].active && gates[i].state == 0) return false
        for (i in walls.indices) if (walls[i].active && walls[i].crumble <= 0f) return false
        return true
    }

    private fun spawnLevelGate(e: SpawnGateEvent): Boolean {
        var g: Gate? = null
        for (i in gates.indices) if (!gates[i].active) { g = gates[i]; break }
        if (g == null) return false
        var w: Wall? = null
        if (e.wallHits > 0) {
            for (i in walls.indices) if (!walls[i].active) { w = walls[i]; break }
            if (w == null) return false
        }
        val group = groupSeq++
        g.active = true; g.group = group; g.lane = e.lane; g.state = 0; g.anim = 0f; g.stateTime = 0f
        g.kind = e.kind; g.amount = e.amount
        if (RunLog.on) RunLog.i("t=${t1()} GATE SPAWN ${e.kind} x${e.amount} lane=${e.lane} wallHits=${e.wallHits}")
        if (w != null) {
            g.y = 1.04f + WALL_GATE_GAP
            w.active = true; w.uid = uidSeq++; w.group = group; w.lane = e.lane
            w.y = 1.04f
            w.maxHits = e.wallHits; w.hits = e.wallHits
            w.flash = 0f; w.crumble = 0f
        } else g.y = 1.04f
        return true
    }

    private fun finishLevel(lv: Level) {
        val goalOk = warriors >= lv.goalWarriors && (lv.goalWeapon == null || weapon.ordinal >= lv.goalWeapon.ordinal)
        levelResult = if (goalOk) 1 else 2
        stars = if (!goalOk) 0 else if (warriors >= lv.star3) 3 else if (warriors >= lv.star2) 2 else 1
        phase = Phase.OVER
        events = events or Ev.OVER
        RunLog.i("t=${t1()} LEVEL END ${lv.label} result=${if (levelResult == 1) "CLEARED" else "GOAL MISSED"} stars=$stars warriors=$warriors need=${lv.goalWarriors} weapon=${weapon.shortName} kills=$kills")
    }

    private fun pickType(w: Int): MonsterType {
        var total = 0f
        val all = MonsterType.entries
        for (i in all.indices) {
            val t = all[i]
            if (t.weight > 0f && w >= t.minWave) total += weightFor(t, w)
        }
        var r = rng.nextFloat() * total
        for (i in all.indices) {
            val t = all[i]
            if (t.weight <= 0f || w < t.minWave) continue
            r -= weightFor(t, w)
            if (r <= 0f) return t
        }
        return MonsterType.SLIME
    }

    private fun weightFor(t: MonsterType, w: Int): Float =
        if (t == MonsterType.BRUTE) min(t.weight + (w - 7) * 0.3f, 6f) else t.weight

    /** Public so the debug panel can spawn any type on demand. */
    fun spawnMonster(type: MonsterType): Monster? {
        var m: Monster? = null
        for (i in monsters.indices) if (!monsters[i].active) { m = monsters[i]; break }
        if (m == null) return null
        m.active = true
        m.uid = uidSeq++
        m.type = type
        m.baseX = if (type.boss) 0f else (rng.nextFloat() - 0.5f) * 0.66f
        m.x = m.baseX
        m.y = 1.04f
        m.maxHp = type.hp * hpScale(wave) * (if (level != null) level.hpMult * LEVEL_DIFFICULTY else HP_MULT)
        m.hp = m.maxHp
        m.flash = 0f
        m.phase = rng.nextFloat() * 6.28f
        m.biteTimer = 0.4f
        m.lunge = 0f
        m.dying = 0f
        m.atLine = false
        if (RunLog.on) RunLog.i("t=${t1()} SPAWN ${type.label} hp=${m.maxHp.toInt()} x=${m.x}")
        return m
    }

    private fun findBoss(): Monster? {
        var best: Monster? = null
        for (i in monsters.indices) {
            val m = monsters[i]
            if (m.active && m.dying <= 0f && m.type.boss && (best == null || m.maxHp > best.maxHp)) best = m
        }
        return best
    }

    // ---------------------------------------------------------------- gates and walls

    private fun updateGateDirector(dt: Float) {
        recruitTimer -= dt
        armouryTimer -= dt
        if (recruitTimer <= 0f) { spawnGatePair(-1); recruitTimer = 6.5f + rng.nextFloat() * 2.5f }
        if (armouryTimer <= 0f) { spawnGatePair(1); armouryTimer = 9.5f + rng.nextFloat() * 3f }
    }

    private fun laneBusy(lane: Int): Boolean {
        for (i in gates.indices) if (gates[i].active && gates[i].lane == lane && gates[i].y > 0.55f) return true
        for (i in walls.indices) if (walls[i].active && walls[i].lane == lane && walls[i].y > 0.45f) return true
        return false
    }

    /** Spawns a gate in [lane] (-1 recruit, +1 armoury), sometimes with a wall in front of it. */
    fun spawnGatePair(lane: Int, forceWall: Boolean? = null) {
        if (laneBusy(lane)) return
        var g: Gate? = null
        for (i in gates.indices) if (!gates[i].active) { g = gates[i]; break }
        if (g == null) return
        val recruit = lane < 0
        var amount = 1
        if (recruit) {
            val r = rng.nextFloat()
            if (wave >= 6 && r < 0.10f) amount = 3 else if (wave >= 3 && r < 0.30f) amount = 2
        }
        val group = groupSeq++
        g.active = true; g.group = group; g.lane = lane; g.state = 0; g.anim = 0f; g.stateTime = 0f
        g.kind = if (recruit) GateKind.RECRUIT else GateKind.WEAPON
        g.amount = amount
        g.y = 1.04f + WALL_GATE_GAP

        val wantWall = forceWall ?: (wave >= 2 && rng.nextFloat() < min(0.85f, 0.35f + 0.04f * wave))
        if (wantWall) {
            for (i in walls.indices) if (!walls[i].active) {
                val w = walls[i]
                var hits = (5f + 2.2f * wave) * (if (amount > 1) 1.5f else 1f) * (if (recruit) 1f else 1.3f)
                hits *= 0.85f + rng.nextFloat() * 0.3f
                w.active = true; w.uid = uidSeq++; w.group = group; w.lane = lane
                w.y = 1.04f
                w.maxHits = min(hits.toInt(), 90).coerceAtLeast(3)
                w.hits = w.maxHits
                w.flash = 0f; w.crumble = 0f
                break
            }
        } else {
            g.y = 1.04f
        }
    }

    private fun updateGroundObjects(dt: Float) {
        val step = GROUND_SPEED * dt
        for (i in walls.indices) {
            val w = walls[i]
            if (!w.active) continue
            w.flash = max(0f, w.flash - dt * 6f)
            if (w.crumble > 0f) {
                w.crumble += dt
                if (w.crumble > 0.5f) w.active = false
                continue
            }
            w.y -= step
            if (w.y <= WALL_LINE_Y) {
                // The wall reached the squad: it crumbles and seals the gate behind it.
                w.crumble = 0.001f
                for (j in gates.indices) if (gates[j].active && gates[j].group == w.group && gates[j].state == 0) { gates[j].state = 3; gates[j].stateTime = 0f }
                if (RunLog.on) RunLog.i("t=${t1()} WALL REACHED LINE lane=${w.lane} hitsLeft=${w.hits}/${w.maxHits} -> gate sealed")
                crumbleEffect(w.lane.toFloat(), 0.05f)
                events = events or Ev.WALL_BREAK
            }
        }
        for (i in gates.indices) {
            val g = gates[i]
            if (!g.active) continue
            g.anim += dt
            if (g.state != 0) g.stateTime += dt
            g.y -= step
            if (g.state == 0 && g.y <= 0.02f) resolveGate(g)
            if (g.y < -0.3f) g.active = false
        }
    }

    private fun resolveGate(g: Gate) {
        if (RunLog.on) RunLog.i("t=${t1()} GATE REACHED ${g.kind} x${g.amount} lane=${g.lane} squadLane=${squadLane()} -> ${if (squadLane() == g.lane) "TAKEN" else "MISSED"} (warriors=$warriors)")
        if (squadLane() == g.lane) {
            gatesTaken++
            g.state = 1
            g.stateTime = 0f
            if (g.kind == GateKind.MULTIPLY) {
                val extra = warriors * (g.amount - 1)
                addWarriors(extra)
                events = events or Ev.GATE_WARRIOR
                texts.add("x${g.amount}", g.lane.toFloat(), 0.12f, 0xFFC79BFF.toInt(), 1.8f, 1.3f)
                ring(g.lane.toFloat(), 0.04f, 0xFFB07CFF.toInt())
            } else if (g.kind == GateKind.PENALTY) {
                events = events or Ev.BITE
                hurt = 1f
                texts.add("-${g.amount}", g.lane.toFloat(), 0.12f, 0xFFFF6B6B.toInt(), 1.8f, 1.3f)
                ring(g.lane.toFloat(), 0.04f, 0xFFFF4A4A.toInt())
                loseWarriors(g.amount)
            } else if (g.kind == GateKind.RECRUIT) {
                addWarriors(g.amount)
                events = events or Ev.GATE_WARRIOR
                texts.add("+${g.amount}", g.lane.toFloat(), 0.12f, 0xFF7CCBFF.toInt(), 1.6f, 1.1f)
                ring(g.lane.toFloat(), 0.04f, 0xFF58B8FF.toInt())
            } else {
                val next = weapon.next
                if (next != null) {
                    weapon = next
                    banner(next.label.uppercase(), false)
                    texts.add("UPGRADE", g.lane.toFloat(), 0.12f, 0xFFFFC23D.toInt(), 1.4f, 1.1f)
                } else {
                    power++
                    texts.add("POWER +15%", g.lane.toFloat(), 0.12f, 0xFFFFC23D.toInt(), 1.2f, 1.1f)
                }
                events = events or Ev.GATE_WEAPON
                ring(g.lane.toFloat(), 0.04f, 0xFFFFC23D.toInt())
            }
            score += 25
        } else {
            g.state = 2
            g.stateTime = 0f
            if (g.kind != GateKind.PENALTY) events = events or Ev.GATE_MISSED
        }
    }

    // ---------------------------------------------------------------- squad and shots

    private fun updateFire(dt: Float) {
        fireTimer -= dt
        if (fireTimer > 0f || warriors <= 0) return
        fireTimer += weapon.interval / hero.fireRate
        if (fireTimer < 0f) fireTimer = 0f
        val n = shooters()
        val dmg = weapon.damage * damageMultiplier()
        for (i in 0 until n) {
            var s: Shot? = null
            for (k in shots.indices) if (!shots[k].active) { s = shots[k]; break }
            if (s == null) break
            s.active = true
            s.x = squadX + slotX(i, warriors)
            s.y = 0.04f + slotY(i)
            s.vy = weapon.speed
            s.damage = dmg
            s.pierceLeft = weapon.pierce
            s.weapon = weapon
            s.age = 0f
            s.spin = rng.nextFloat() * 6.28f
            s.hitCount = 0
        }
        squadRecoil = 1f
        events = events or Ev.SHOOT
    }

    private fun updateShots(dt: Float) {
        for (i in shots.indices) {
            val s = shots[i]
            if (!s.active) continue
            s.age += dt
            val oldY = s.y
            val newY = oldY + s.vy * dt
            s.y = newY
            var from = oldY
            var guard = 0
            while (s.active && guard < 4) {
                guard++
                // Find the nearest thing ahead of the shot that it overlaps this step.
                var hitMonster: Monster? = null
                var hitWall: Wall? = null
                var bestY = Float.MAX_VALUE
                val radius = s.weapon.hitRadius
                for (k in monsters.indices) {
                    val m = monsters[k]
                    if (!m.active || m.dying > 0f) continue
                    if (alreadyHit(s, m.uid)) continue
                    val halfDepth = 0.035f + m.type.radius * 0.35f
                    if (abs(m.x - s.x) < m.type.radius + radius &&
                        m.y + halfDepth >= from && m.y - halfDepth <= newY && m.y < bestY
                    ) { bestY = m.y; hitMonster = m; hitWall = null }
                }
                for (k in walls.indices) {
                    val w = walls[k]
                    if (!w.active || w.crumble > 0f) continue
                    if (abs(w.lane - s.x) < 0.48f + radius * 0.5f &&
                        w.y + 0.05f >= from && w.y - 0.05f <= newY && w.y < bestY
                    ) { bestY = w.y; hitWall = w; hitMonster = null }
                }
                if (hitWall != null) {
                    damageWall(hitWall, s)
                    s.active = false
                } else if (hitMonster != null) {
                    hitMonsterWith(hitMonster, s)
                    if (s.hitCount < s.hitIds.size) s.hitIds[s.hitCount++] = hitMonster.uid
                    s.pierceLeft--
                    if (s.pierceLeft <= 0) s.active = false
                    from = max(from, bestY)
                } else break
            }
            if (s.active && s.y > 1.12f) s.active = false
        }
    }

    private fun alreadyHit(s: Shot, uid: Int): Boolean {
        for (i in 0 until s.hitCount) if (s.hitIds[i] == uid) return true
        return false
    }

    private fun damageWall(w: Wall, s: Shot) {
        w.hits--
        w.flash = 1f
        sparks(s.x, w.y, 0.18f, 0xFFD8D2F0.toInt(), 3)
        events = events or Ev.WALL_HIT
        if (w.hits <= 0) {
            w.crumble = 0.001f
            crumbleEffect(w.lane.toFloat(), w.y)
            events = events or Ev.WALL_BREAK
            score += 10
        }
    }

    private fun hitMonsterWith(m: Monster, s: Shot) {
        strike(m, s.damage, s.x)
        events = events or Ev.HIT
        val sp = s.weapon.splash
        if (sp > 0f) {
            ring(m.x, m.y, 0xFFFF9A2E.toInt())
            for (k in monsters.indices) {
                val o = monsters[k]
                if (o === m || !o.active || o.dying > 0f) continue
                val dx = o.x - m.x
                val dy = (o.y - m.y) * 1.4f
                if (dx * dx + dy * dy < sp * sp) strike(o, s.damage * 0.6f, o.x, false)
            }
        }
    }

    private fun strike(m: Monster, dmg: Float, hitX: Float, number: Boolean = true) {
        m.hp -= dmg
        m.flash = 1f
        m.y = min(1.1f, m.y + 0.004f)
        sparks(hitX, m.y, 0.22f, 0xFFFFE9A8.toInt(), 3)
        if (number && showDamageNumbers && time - lastNumberTime > 0.05f) {
            texts.add(num(dmg.toInt()), m.x, m.y, 0xFFFFFFFF.toInt(), 0.9f, 0.6f)
            lastNumberTime = time
        }
        if (m.hp <= 0f) kill(m)
    }

    private var lastNumberTime = 0f

    private fun kill(m: Monster) {
        if (RunLog.on) RunLog.i("t=${t1()} KILL ${m.type.label} y=${m.y} warriors=$warriors")
        m.dying = 0.35f
        kills++
        score += (m.type.score * (1f + 0.05f * wave)).toInt()
        events = events or Ev.KILL
        val n = if (m.type.boss) 22 else 8
        for (i in 0 until n) {
            val a = rng.nextFloat() * 6.28f
            val sp = 0.25f + rng.nextFloat() * 0.5f
            fx.add(Fx.PUFF, m.x, m.y, 0.15f, cos(a) * sp * 0.4f, sin(a) * sp * 0.15f, 0.2f + rng.nextFloat() * 0.3f, 0.5f + rng.nextFloat() * 0.3f, 0.07f + m.type.size * 0.1f, PUFF_COLORS[m.type.ordinal % PUFF_COLORS.size])
        }
        fx.add(Fx.SOUL, m.x, m.y, 0.2f, 0f, 0f, 0.5f, 0.8f, 0.09f, 0xFFFFFFFF.toInt())
        if (m.type.boss) {
            shake = 1f
            ring(m.x, m.y, 0xFFFFC23D.toInt())
        }
    }

    // ---------------------------------------------------------------- monsters

    private fun updateMonsters(dt: Float, alive: Boolean) {
        for (i in monsters.indices) {
            val m = monsters[i]
            if (!m.active) continue
            m.flash = max(0f, m.flash - dt * 7f)
            m.lunge = max(0f, m.lunge - dt * 4f)
            m.phase += dt
            if (m.dying > 0f) {
                m.dying -= dt
                if (m.dying <= 0f) m.active = false
                continue
            }
            if (!alive) continue
            if (m.y < closestMonsterY) closestMonsterY = m.y
            if (m.type.sway > 0f) m.x = m.baseX + sin(m.phase * 3f) * m.type.sway
            if (!m.atLine) {
                m.y -= m.type.speed * dt
                if (m.y <= LINE_Y) { m.y = LINE_Y; m.atLine = true; m.biteTimer = 0.35f }
            } else {
                m.biteTimer -= dt
                if (m.biteTimer <= 0f) {
                    m.biteTimer = if (m.type.boss) 1.2f else 1.0f
                    m.lunge = 1f
                    bite(m)
                    if (phase != Phase.PLAYING) return
                }
            }
        }
    }

    private fun bite(m: Monster) {
        events = events or Ev.BITE
        hurt = 1f
        shake = max(shake, if (m.type.boss) 0.9f else 0.45f)
        if (RunLog.on) RunLog.i("t=${t1()} BITE ${m.type.label} bite=${m.type.bite} warriors=$warriors")
        if (demo || godMode) return
        if (hero.blockChance > 0f && rng.nextFloat() < hero.blockChance) {
            texts.add("BLOCK", squadX, 0.1f, 0xFFFFE27A.toInt(), 1.1f, 0.8f)
            return
        }
        bites++
        loseWarriors(m.type.bite)
    }

    private fun loseWarriors(n: Int) {
        val lost = min(n, warriors)
        warriorsLost += lost
        for (i in 0 until lost) {
            val idx = warriors - 1 - i
            fx.add(Fx.SOUL, squadX + slotX(idx, warriors), slotY(idx), 0.25f, 0f, 0f, 0.5f, 0.9f, 0.08f, 0xFFBFE6FF.toInt())
        }
        warriors -= lost
        if (warriors <= 0) {
            warriors = 0
            phase = Phase.DYING
            dyingTimer = 1.0f
            RunLog.i("t=${t1()} SQUAD WIPED level=${level?.label ?: "endless"} wave=$wave kills=$kills weapon=${weapon.shortName}")
            shake = 1f
        }
    }

    // ---------------------------------------------------------------- effects helpers

    private fun sparks(x: Float, y: Float, z: Float, color: Int, n: Int) {
        for (i in 0 until n) {
            val a = rng.nextFloat() * 6.28f
            fx.add(Fx.SPARK, x, y, z, cos(a) * 0.5f, 0.3f + rng.nextFloat() * 0.3f, 0.3f + rng.nextFloat() * 0.5f, 0.22f + rng.nextFloat() * 0.15f, 0.025f, color)
        }
    }

    private fun ring(x: Float, y: Float, color: Int) {
        fx.add(Fx.RING, x, y, 0.02f, 0f, 0f, 0f, 0.5f, 0.1f, color)
    }

    private fun crumbleEffect(lane: Float, y: Float) {
        for (i in 0 until 14) {
            val a = rng.nextFloat() * 6.28f
            fx.add(Fx.CHUNK, lane + (rng.nextFloat() - 0.5f) * 0.7f, y, 0.15f, cos(a) * 0.5f, 0.15f + rng.nextFloat() * 0.3f, 0.6f + rng.nextFloat() * 0.8f, 0.8f, 0.045f, 0xFF8C86A3.toInt())
        }
        for (i in 0 until 6) fx.add(Fx.PUFF, lane + (rng.nextFloat() - 0.5f) * 0.8f, y, 0.1f, 0f, 0.05f, 0.2f, 0.7f, 0.12f, 0xFFB7B0C8.toInt())
    }

    private fun banner(text: String, boss: Boolean) {
        bannerText = text; bannerTimer = 2.0f; bannerBoss = boss
    }

    // ---------------------------------------------------------------- commands (also used by debug tools)

    fun addWarriors(n: Int) {
        val before = warriors
        warriors = (warriors + n).coerceIn(0, MAX_WARRIORS)
        for (i in before until warriors) {
            fx.add(Fx.SPARK, squadX + slotX(i, warriors), slotY(i), 0.3f, 0f, 0f, 0.4f, 0.35f, 0.04f, 0xFF9AD7FF.toInt())
        }
    }

    fun setWeapon(w: Weapon) { weapon = w }
    fun addPower(n: Int) { power = max(0, power + n) }

    fun killAll(spareBoss: Boolean = false) {
        for (i in monsters.indices) {
            val m = monsters[i]
            if (m.active && m.dying <= 0f && !(spareBoss && m.type.boss)) kill(m)
        }
    }

    /** Jump forward [n] waves (debug): clears the field and starts that wave. */
    fun skipWaves(n: Int) {
        killAll()
        for (i in walls.indices) walls[i].active = false
        for (i in gates.indices) gates[i].active = false
        startWave(wave + n)
    }

    /** Removes every wall and gate (debug). */
    fun clearGround() {
        for (i in walls.indices) walls[i].active = false
        for (i in gates.indices) gates[i].active = false
    }

    fun spawnBossNow() {
        spawnMonster(if ((wave / 5) % 2 == 1) MonsterType.OGRE_CHIEF else MonsterType.DEMON_LORD)
        events = events or Ev.BOSS
    }

    companion object {
        /** Global toughness of every monster: raises the number of hits needed everywhere. */
        const val HP_MULT = 3f
        /** Campaign levels are short and scripted, so monsters are softer than in endless. */
        const val LEVEL_HP_MULT = 1.5f
        /** One knob over every campaign level's calibrated toughness: raise it if levels are too easy, lower if too hard. */
        const val LEVEL_DIFFICULTY = 1.0f
        const val MAX_MONSTERS = 64
        const val MAX_SHOTS = 220
        const val MAX_WALLS = 6
        const val MAX_GATES = 6
        const val MAX_PARTICLES = 320
        const val MAX_TEXTS = 24

        const val MAX_WARRIORS = 40
        const val MAX_SHOOTERS = 8
        const val EXTRA_WARRIOR_BONUS = 0.06f
        const val POWER_BONUS = 0.15f

        const val GROUND_SPEED = 0.085f
        const val LINE_Y = 0.03f
        const val WALL_LINE_Y = 0.0f
        /** How far behind its wall a gate rides, in depth units. */
        const val WALL_GATE_GAP = 0.17f

        private val PUFF_COLORS = intArrayOf(
            0xFF5BE88A.toInt(), 0xFF8A5CC8.toInt(), 0xFF7CD65A.toInt(), 0xFFE8DFC0.toInt(),
            0xFF8FA070.toInt(), 0xFFD6283A.toInt(), 0xFFFF5A3C.toInt()
        )

        private val NUMS = Array(1000) { it.toString() }
        private fun num(v: Int): String = if (v in 0..999) NUMS[v] else v.toString()

        /** Formation slot offsets, shared with the renderer so shots leave from the warriors' hands. */
        fun slotX(i: Int, n: Int): Float {
            val row = i / 6
            val rowCount = min(6, n - row * 6)
            val col = i % 6
            return (col - (rowCount - 1) / 2f) * 0.17f + (row % 2) * 0.03f
        }

        fun slotY(i: Int): Float = -(i / 6) * 0.07f
    }
}
