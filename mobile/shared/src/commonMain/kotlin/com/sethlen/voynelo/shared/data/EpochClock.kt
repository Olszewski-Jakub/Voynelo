package com.sethlen.voynelo.shared.data // pragma: allowlist secret

fun interface EpochClock {
    fun now(): Long
}

expect fun platformEpochClock(): EpochClock
