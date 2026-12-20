package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/**
 * Honest schedule labelling from published provider ids only.
 * No country-specific rules: `xx-*` and ids/names containing "synthetic" are demo packs.
 */
object ScheduleHonesty {
    fun looksSyntheticProvider(providerId: String): Boolean = looksSyntheticLabel(providerId)

    fun looksSyntheticLabel(vararg values: String?): Boolean =
        values.any { value ->
            val normalized = value?.trim()?.lowercase().orEmpty()
            normalized.contains("synthetic") || normalized.startsWith("xx-")
        }

    fun allSynthetic(providerIds: Collection<String>): Boolean =
        providerIds.isNotEmpty() && providerIds.all(::looksSyntheticProvider)

    fun anyPublishedOperator(providerIds: Collection<String>): Boolean =
        providerIds.any { !looksSyntheticProvider(it) }

    /**
     * Caption for a result set. Null when the set is empty — callers must not invent a source.
     */
    fun scheduleSourceNote(providerIds: Collection<String>): String? =
        when {
            providerIds.isEmpty() -> null
            allSynthetic(providerIds) ->
                "Labelled synthetic demo pack. Not a live operator feed."
            anyPublishedOperator(providerIds) && providerIds.any(::looksSyntheticProvider) ->
                "Mixed published sources. Synthetic demo rows stay labelled; operator rows are schedule only."
            else ->
                "Published operator schedule. Not live GPS and not a live NTA feed."
        }

    fun nearbyOriginNote(
        usingDeviceOrigin: Boolean,
        baseNote: String,
        providerIds: Collection<String>,
    ): String {
        if (usingDeviceOrigin) return baseNote
        val source = scheduleSourceNote(providerIds) ?: return baseNote
        return "$baseNote $source"
    }
}
