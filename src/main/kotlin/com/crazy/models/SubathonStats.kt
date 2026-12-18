package com.crazy.models

import and kotlinx.serialization.Serializable

@Serializable
data class SubathonStats(
    val startTime: String?,
    val isActive: Boolean,
    val durationFormatted: String,
    val totalSubs: Int,
    val totalBits: Double,
    val totalDonations: Double,
    val top5Subs: List<ChatterStat>,
    val top5Bits: List<ChatterStat>,
    val top5Donations: List<ChatterStat>
)

@Serializable
data class ChatterStat(
    val name: String,
    val value: Double
)
