package com.baraka.game.legionlanes.systems

import android.util.Log

/**
 * Run diagnostics for balance investigations. Debuggable builds only (nothing is logged in release).
 * Pull with:  adb logcat -d -s LegionLanes:I
 * Lines are "t=<seconds> <event> ..." so a whole run reads as a timeline.
 */
internal object RunLog {
    private const val TAG = "LegionLanes"
    /** Set once from the screen: true only for debuggable builds. */
    @JvmField var on: Boolean = false
    fun i(msg: String) { if (on) Log.i(TAG, msg) }
}
