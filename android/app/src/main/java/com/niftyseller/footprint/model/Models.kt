package com.niftyseller.footprint.model

import java.time.LocalDate

data class ReleaseAsset(val name: String, val size: Long, val downloadUrl: String)

data class DailyRelease(val date: LocalDate, val tag: String, val assets: List<ReleaseAsset>) {
    fun zipAsset(): ReleaseAsset? = assets.firstOrNull {
        it.name.startsWith(com.niftyseller.footprint.config.AppConfig.ASSET_NAME_PREFIX) &&
            it.name.endsWith(".zip", ignoreCase = true)
    }
}

data class StrikeSnapshot(
    val strike: Double,
    val oi: Long,
    val chgOi: Long,
    val close: Double,
    val prevClose: Double
)

data class SessionFootprint(
    val date: LocalDate,
    val calls: Map<Double, StrikeSnapshot>,
    val puts: Map<Double, StrikeSnapshot>,
    val totalCallOi: Long,
    val totalPutOi: Long,
    val pcr: Double,
    val topPutStrikes: List<StrikeSnapshot>,
    val topCallStrikes: List<StrikeSnapshot>,
    val maxPain: Double?
)

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Resolving(val message: String) : DownloadState
    data class Downloading(val done: Int, val total: Int, val currentDate: LocalDate) : DownloadState
    data class Filtering(val done: Int, val total: Int, val currentDate: LocalDate) : DownloadState
    data class Done(val sessions: List<SessionFootprint>, val skipped: List<String>) : DownloadState
    data class Error(val message: String) : DownloadState
}
