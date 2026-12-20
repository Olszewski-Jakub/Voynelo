package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeZoneWithName

internal actual fun formatEpochMs(
    epochMs: Long,
    zoneId: String,
): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd HH:mm:ss"
    formatter.timeZone = NSTimeZone.timeZoneWithName(zoneId) ?: NSTimeZone.timeZoneWithName("UTC")!!
    val date = NSDate.dateWithTimeIntervalSince1970(epochMs / 1000.0)
    return formatter.stringFromDate(date)
}
