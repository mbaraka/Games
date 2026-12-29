package com.baraka.game.legionlanes.systems
import com.baraka.game.legionlanes.model.Campaign
fun main(args: Array<String>) {
    if (args.contains("calibrate")) { for ((lv, m) in calibrate()) println("${lv.label} max casual hpMult = $m") }
    else if (args.size >= 1 && args[0].contains("-")) { RunLog.on = true; val lv = Campaign.all.first { it.label.endsWith(args[0]) }; LevelSim.playDebug(lv, args.getOrNull(1)?.toFloat() ?: 0.2f) }
    else for (r in LevelSim.runAll()) println(LevelSim.format(r))
}
