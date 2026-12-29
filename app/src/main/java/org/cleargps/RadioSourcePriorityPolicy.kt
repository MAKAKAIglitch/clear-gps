package org.cleargps

/**
 * Selects radio families by usable coordinate evidence, not by the number of
 * advertisements or access points visible to the phone.
 */
internal object RadioSourcePriorityPolicy {
    fun shouldUseCellFallback(preferredWifiBleEstimateAvailable: Boolean): Boolean =
        !preferredWifiBleEstimateAvailable

    fun shouldUseCellSiteCatalogue(
        preferredWifiBleEstimateAvailable: Boolean,
        preferredBeaconDbEstimateAvailable: Boolean,
        primaryEstimateAlreadyUsesCells: Boolean
    ): Boolean =
        !preferredWifiBleEstimateAvailable &&
            !preferredBeaconDbEstimateAvailable &&
            !primaryEstimateAlreadyUsesCells

    fun shouldIncludeCellOnlyBeaconDb(
        preferredWifiBleEstimateAvailable: Boolean
    ): Boolean = !preferredWifiBleEstimateAvailable
}
