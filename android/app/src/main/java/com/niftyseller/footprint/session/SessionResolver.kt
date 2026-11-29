package com.niftyseller.footprint.session

import com.niftyseller.footprint.model.DailyRelease
import java.time.LocalDate

object SessionResolver {
    fun resolve(releases: List<DailyRelease>, endDate: LocalDate, count: Int): List<DailyRelease> {
        require(count in 1..100) { "Session count must be between 1 and 100" }
        return releases.filter { !it.date.isAfter(endDate) }
            .distinctBy { it.date }
            .sortedByDescending { it.date }
            .take(count)
            .sortedBy { it.date }
    }
}
