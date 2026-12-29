package org.cleargps

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InertialNavigationTrailStoreTest {
    @After
    fun clearStore() {
        InertialNavigationTrailStore.clear()
    }

    @Test
    fun acceptsValidPointsInChronologicalOrder() {
        InertialNavigationTrailStore.append(60.0, 24.0, 1_000_000_000L)
        InertialNavigationTrailStore.append(60.00002, 24.0, 2_000_000_000L)

        val points = InertialNavigationTrailStore.snapshot()
        assertEquals(2, points.size)
        assertEquals(60.0, points.first().latitude, 0.0)
        assertEquals(2_000_000_000L, points.last().elapsedRealtimeNanos)
    }

    @Test
    fun rejectsInvalidAndOutOfOrderPoints() {
        InertialNavigationTrailStore.append(60.0, 24.0, 2_000_000_000L)
        InertialNavigationTrailStore.append(Double.NaN, 24.0, 3_000_000_000L)
        InertialNavigationTrailStore.append(60.0, 24.0, 1_000_000_000L)
        assertEquals(1, InertialNavigationTrailStore.snapshot().size)
    }

    @Test
    fun clearsTrailAcrossLargeDiscontinuity() {
        InertialNavigationTrailStore.append(60.0, 24.0, 1_000_000_000L)
        InertialNavigationTrailStore.append(60.01, 24.0, 2_000_000_000L)

        val points = InertialNavigationTrailStore.snapshot()
        assertEquals(1, points.size)
        assertTrue(points.single().latitude > 60.0)
    }

    @Test
    fun keepsOnlyBoundedRecentHistory() {
        for (index in 0 until 100) {
            InertialNavigationTrailStore.append(
                60.0 + index * 0.00002,
                24.0,
                (index + 1L) * 1_000_000_000L
            )
        }

        val points = InertialNavigationTrailStore.snapshot()
        assertTrue(points.size <= 80)
        assertTrue(points.last().elapsedRealtimeNanos == 100_000_000_000L)
    }
}
