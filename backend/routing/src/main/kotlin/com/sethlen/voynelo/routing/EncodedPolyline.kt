package com.sethlen.voynelo.routing // pragma: allowlist secret

/**
 * Decodes an OTP/Google encoded polyline into lat/lon points.
 * Invalid or truncated encodings return an empty list; the caller must not
 * invent a straight line from the leg endpoints.
 */
object EncodedPolyline {
    const val MAX_ENCODED_CHARS: Int = 200_000

    fun decodeBounded(
        encoded: String?,
        maxPoints: Int,
    ): BoundedGeometry {
        if (encoded.isNullOrBlank() || maxPoints < 2) {
            return BoundedGeometry(emptyList(), truncated = false) // pragma: allowlist secret
        }
        if (encoded.length > MAX_ENCODED_CHARS) {
            return BoundedGeometry(emptyList(), truncated = false) // pragma: allowlist secret
        }
        val decoded =
            try {
                decode(encoded)
            } catch (_: IllegalArgumentException) {
                return BoundedGeometry(emptyList(), truncated = false) // pragma: allowlist secret
            }
        val valid =
            decoded.filter { point ->
                point.lat.isFinite() &&
                    point.lon.isFinite() &&
                    point.lat in -90.0..90.0 &&
                    point.lon in -180.0..180.0
            }
        if (valid.size <= maxPoints) {
            return BoundedGeometry(valid, truncated = false) // pragma: allowlist secret
        }
        val kept = valid.take(maxPoints - 1) + valid.last()
        return BoundedGeometry(kept, truncated = true)
    }

    internal fun decode(encoded: String): List<JourneyGeometryPoint> {
        val points = mutableListOf<JourneyGeometryPoint>()
        var index = 0
        var lat = 0
        var lon = 0
        while (index < encoded.length) {
            lat += nextDelta(encoded, index).also { index = it.nextIndex }.delta
            lon += nextDelta(encoded, index).also { index = it.nextIndex }.delta
            points += JourneyGeometryPoint(lat / 1e5, lon / 1e5)
        }
        return points
    }

    private fun nextDelta(
        encoded: String,
        start: Int,
    ): Delta {
        var index = start
        var result = 0
        var shift = 0
        while (true) {
            if (index >= encoded.length) {
                throw IllegalArgumentException("truncated polyline")
            }
            val value = encoded[index].code - 63
            index += 1
            if (value < 0) {
                throw IllegalArgumentException("invalid polyline character")
            }
            result = result or ((value and 0x1f) shl shift)
            shift += 5
            if (value < 0x20) {
                break
            }
            if (shift > 30) {
                throw IllegalArgumentException("polyline chunk too long")
            }
        }
        val delta = if (result and 1 != 0) (result shr 1).inv() else result shr 1
        return Delta(delta, index)
    }

    private data class Delta(
        val delta: Int,
        val nextIndex: Int,
    )
}

data class BoundedGeometry(
    val points: List<JourneyGeometryPoint>,
    val truncated: Boolean,
)
