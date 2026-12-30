package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Test

class RadioObservationQualityPolicyTest {
    private fun s(id:Long,day:Int,lat:Double)=RadioObservationQualitySample(id,day*86_400_000L+12_000,lat,0.0,8.0)
    @Test fun isolatedDistantObservationIsOutlierAfterMultiDayMainCluster() {
        val data=listOf(s(1,1,51.0),s(2,1,51.0001),s(3,2,51.00005),s(4,2,51.00008),s(5,3,51.00002),s(6,3,52.0))
        val r=RadioObservationQualityPolicy.classify("wifi",data).associateBy{it.observationId}
        assertEquals(RadioObservationQualityStatus.OUTLIER,r.getValue(6).status)
    }
    @Test fun distantClusterSeenOnDifferentDaysIsKeptSeparately() {
        val data=listOf(s(1,1,51.0),s(2,2,51.0001),s(3,3,51.00005),s(4,4,51.00008),s(5,5,51.00002),s(6,1,52.0),s(7,3,52.0001))
        val r=RadioObservationQualityPolicy.classify("wifi",data).associateBy{it.observationId}
        assertEquals(RadioObservationQualityStatus.SECONDARY_CLUSTER,r.getValue(6).status)
    }
    @Test fun unlocatedRowsArePreserved() {
        val data=listOf(RadioObservationQualitySample(1,1,null,null,null))
        assertEquals(RadioObservationQualityStatus.UNLOCATED,RadioObservationQualityPolicy.classify("wifi",data).single().status)
    }
}
