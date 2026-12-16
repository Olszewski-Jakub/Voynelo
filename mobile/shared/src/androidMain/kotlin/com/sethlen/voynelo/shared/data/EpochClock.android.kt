package com.sethlen.voynelo.shared.data // pragma: allowlist secret

actual fun platformEpochClock(): EpochClock = EpochClock { System.currentTimeMillis() }
