package org.cleargps

/**
 * Selects radio families by usable coordinate evidence, not by the number of
 * advertisements or access points visible to the phone.
 */
internal object RadioSourcePriorityPolicy {
    fun shouldUseCellFallback(preferredNonCellEstimateAvailable: Boolean): Boolean =
        !preferredNonCellEstimateAvailable

    fun shouldUseCellSiteCatalogue(
        preferredNonCellEstimateAvailable: Boolean,
        preferredExternalEstimateAvailable: Boolean,
        primaryEstimateAlreadyUsesCells: Boolean
    ): Boolean =
        !preferredNonCellEstimateAvailable &&
            !preferredExternalEstimateAvailable &&
            !primaryEstimateAlreadyUsesCells

    fun shouldIncludeCellOnlyBeaconDb(
        preferredNonCellEstimateAvailable: Boolean,
        anotherCellEstimateAvailable: Boolean
    ): Boolean =
        !preferredNonCellEstimateAvailable && !anotherCellEstimateAvailable
}
