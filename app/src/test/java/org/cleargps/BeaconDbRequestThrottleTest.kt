package org.cleargps

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BeaconDbRequestThrottleTest {
    private val context by lazy { RuntimeEnvironment.getApplication() }

    @After
    fun tearDown() {
        BeaconDbRequestThrottle.clearForTests(context)
    }

    @Test
    fun permitsFourRequestsInRollingMinuteAndBlocksFifthUntilWindowOpens() {
        val start = 1_800_000_000_000L
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start).allowed)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 15_000L).allowed)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 30_000L).allowed)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 45_000L).allowed)

        val blocked = BeaconDbRequestThrottle.tryAcquire(context, start + 59_999L)
        assertFalse(blocked.allowed)
        assertEquals(1L, blocked.retryAfterMillis)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 60_000L).allowed)
    }

    @Test
    fun enforcesMinimumFifteenSecondSpacing() {
        val start = 1_800_000_000_000L
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start).allowed)
        val blocked = BeaconDbRequestThrottle.tryAcquire(context, start + 14_999L)
        assertFalse(blocked.allowed)
        assertEquals(1L, blocked.retryAfterMillis)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 15_000L).allowed)
    }

    @Test
    fun honorsRetryAfterDeltaSecondsAndPersistsCooldown() {
        val start = 1_800_000_000_000L
        BeaconDbRequestThrottle.recordRateLimit(context, "120", start)
        assertFalse(BeaconDbRequestThrottle.tryAcquire(context, start + 119_999L).allowed)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 120_000L).allowed)
    }

    @Test
    fun parsesRetryAfterHttpDate() {
        val now = Instant.parse("2027-01-01T00:00:00Z").toEpochMilli()
        val target = Instant.parse("2027-01-01T00:02:00Z").atZone(ZoneOffset.UTC)
        val header = DateTimeFormatter.RFC_1123_DATE_TIME.format(target)
        assertEquals(120_000L, BeaconDbRequestThrottle.parseRetryAfterMillis(header, now))
        assertNull(BeaconDbRequestThrottle.parseRetryAfterMillis("not-a-date", now))
    }

    @Test
    fun missingRetryAfterUsesOneFiveAndFifteenMinuteBackoff() {
        val start = 1_800_000_000_000L
        BeaconDbRequestThrottle.recordRateLimit(context, null, start)
        assertFalse(BeaconDbRequestThrottle.tryAcquire(context, start + 59_999L).allowed)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 60_000L).allowed)

        BeaconDbRequestThrottle.recordRateLimit(context, null, start + 60_000L)
        assertFalse(BeaconDbRequestThrottle.tryAcquire(context, start + 60_000L + 299_999L).allowed)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 60_000L + 300_000L).allowed)

        BeaconDbRequestThrottle.recordRateLimit(context, null, start + 360_000L)
        assertFalse(BeaconDbRequestThrottle.tryAcquire(context, start + 360_000L + 899_999L).allowed)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 360_000L + 900_000L).allowed)
    }

    @Test
    fun transientFailuresUseBoundedBackoffAndSuccessResetsIt() {
        val start = 1_800_000_000_000L
        BeaconDbRequestThrottle.recordTransientFailure(context, start)
        assertFalse(BeaconDbRequestThrottle.tryAcquire(context, start + 59_999L).allowed)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 60_000L).allowed)

        BeaconDbRequestThrottle.recordTransientFailure(context, start + 60_000L)
        assertFalse(BeaconDbRequestThrottle.tryAcquire(context, start + 60_001L).allowed)
        BeaconDbRequestThrottle.recordSuccess(context)
        assertTrue(BeaconDbRequestThrottle.tryAcquire(context, start + 75_000L).allowed)
    }
}
