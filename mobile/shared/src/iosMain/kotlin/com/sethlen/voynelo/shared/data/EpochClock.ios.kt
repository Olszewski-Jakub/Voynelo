package com.sethlen.voynelo.shared.data // pragma: allowlist secret

import platform.Foundation.NSDate

actual fun platformEpochClock(): EpochClock =
    EpochClock { (NSDate().timeIntervalSince1970 * 1000.0).toLong() }
