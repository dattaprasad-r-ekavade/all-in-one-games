package com.datathecodie.witgrid.domain.monetisation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BannerReservationPolicyTest {
    @Test
    fun reservesOnlyWhenAllPlayConditionsAllowIt() {
        assertTrue(
            BannerReservationPolicy.shouldReserve(
                enabled = true,
                premium = false,
                online = true,
                landscape = false,
            ),
        )
        assertFalse(
            BannerReservationPolicy.shouldReserve(
                enabled = false,
                premium = false,
                online = true,
                landscape = false,
            ),
        )
        assertFalse(
            BannerReservationPolicy.shouldReserve(
                enabled = true,
                premium = true,
                online = true,
                landscape = false,
            ),
        )
        assertFalse(
            BannerReservationPolicy.shouldReserve(
                enabled = true,
                premium = false,
                online = false,
                landscape = false,
            ),
        )
        assertFalse(
            BannerReservationPolicy.shouldReserve(
                enabled = true,
                premium = false,
                online = true,
                landscape = true,
            ),
        )
    }
}
