package com.datathecodie.witgrid.domain.monetisation

/** Decides whether a portrait puzzle keeps a banner strip for its full lifetime. */
object BannerReservationPolicy {
    fun shouldReserve(enabled: Boolean, premium: Boolean, online: Boolean, landscape: Boolean): Boolean =
        enabled && !premium && online && !landscape
}
