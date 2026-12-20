package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

internal actual fun formatEpochMs(
    epochMs: Long,
    zoneId: String,
): String = Instant.ofEpochMilli(epochMs).atZone(ZoneId.of(zoneId)).format(FORMAT)
