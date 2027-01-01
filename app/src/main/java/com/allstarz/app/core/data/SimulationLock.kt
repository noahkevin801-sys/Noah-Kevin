package com.allstarz.app.core.data

import kotlinx.coroutines.sync.Mutex

/**
 * Process-wide mutex preventing concurrent Room read-modify-write races
 * between foreground ViewModel ticks and background WorkManager catch-up ticks.
 */
object SimulationLock {
    val mutex: Mutex = Mutex()
}
