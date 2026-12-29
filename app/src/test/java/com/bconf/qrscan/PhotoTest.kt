package com.bconf.qrscan

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoTest {
    @Test
    fun sampleStartsAtOneAndKeepsTheLongSideWithin2048Pixels() {
        for ((edge, sample) in listOf(
            1 to 1, 512 to 1, 2048 to 1, 2049 to 2, 4096 to 2, 4097 to 4, Int.MAX_VALUE to 1048576,
        )) {
            assertEquals("edge $edge", sample, photoSampleSize(edge))
        }
    }
}
