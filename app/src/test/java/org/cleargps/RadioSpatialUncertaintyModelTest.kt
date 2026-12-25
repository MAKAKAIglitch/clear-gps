package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioSpatialUncertaintyModelTest {
    @Test
    fun reportedCoverageRadiusContributesToUncertaintySeparatelyFromCoordinateError() {
        val small = RadioSpatialUncertaintyModel.estimateCoverageUncertainty(
            listOf(
                RadioSpatialUncertaintyModel.CoverageSample(
                    latitude = 51.5, longitude = -0.1,
                    coverageRadiusMeters = 500.0,
                    coordinateUncertaintyMeters = 5_000.0,
                    weight = 1.0
                )
            ),
            minimumUncertaintyMeters = 5_000.0
        )
        val large = RadioSpatialUncertaintyModel.estimateCoverageUncertainty(
            listOf(
                RadioSpatialUncertaintyModel.CoverageSample(
                    latitude = 51.5, longitude = -0.1,
                    coverageRadiusMeters = 20_000.0,
                    coordinateUncertaintyMeters = 5_000.0,
                    weight = 1.0
                )
            ),
            minimumUncertaintyMeters = 5_000.0
        )

        assertNotNull(small)
        assertNotNull(large)
        assertTrue(large!!.uncertaintyMeters > small!!.uncertaintyMeters)
        assertEquals(20_000.0, large.representativeCoverageRadiusMeters, 0.0)
    }

    @Test
    fun elongatedAnchorGeometryReceivesLargerCoveragePenaltyThanBalancedGeometry() {
        fun sample(latitude: Double, longitude: Double) =
            RadioSpatialUncertaintyModel.CoverageSample(
                latitude = latitude,
                longitude = longitude,
                coverageRadiusMeters = 2_000.0,
                coordinateUncertaintyMeters = 100.0,
                weight = 1.0
            )

        val line = RadioSpatialUncertaintyModel.estimateCoverageUncertainty(
            listOf(sample(0.0, -0.01), sample(0.0, 0.0), sample(0.0, 0.01)),
            minimumUncertaintyMeters = 1.0
        )
        val balanced = RadioSpatialUncertaintyModel.estimateCoverageUncertainty(
            listOf(
                sample(-0.01, -0.01), sample(-0.01, 0.01),
                sample(0.01, -0.01), sample(0.01, 0.01)
            ),
            minimumUncertaintyMeters = 1.0
        )

        assertNotNull(line)
        assertNotNull(balanced)
        assertTrue(line!!.geometryFactor > balanced!!.geometryFactor)
        assertTrue(line.uncertaintyMeters > balanced.uncertaintyMeters)
    }

    @Test
    fun fusionGeometryPenalizesLineLikeSourceDistribution() {
        val line = listOf(
            Triple(-100.0, 0.0, 1.0),
            Triple(0.0, 0.0, 1.0),
            Triple(100.0, 0.0, 1.0)
        )
        val balanced = listOf(
            Triple(-70.7, -70.7, 1.0),
            Triple(-70.7, 70.7, 1.0),
            Triple(70.7, -70.7, 1.0),
            Triple(70.7, 70.7, 1.0)
        )

        assertTrue(
            RadioSpatialUncertaintyModel.fusionSpreadRadiusMeters(line) >
                RadioSpatialUncertaintyModel.fusionSpreadRadiusMeters(balanced)
        )
    }

    @Test
    fun invalidCoverageEvidenceIsRejected() {
        assertEquals(
            null,
            RadioSpatialUncertaintyModel.estimateCoverageUncertainty(
                listOf(
                    RadioSpatialUncertaintyModel.CoverageSample(
                        latitude = 91.0, longitude = 0.0,
                        coverageRadiusMeters = 1_000.0,
                        coordinateUncertaintyMeters = 100.0,
                        weight = 1.0
                    )
                ),
                minimumUncertaintyMeters = 10.0
            )
        )
    }
}
