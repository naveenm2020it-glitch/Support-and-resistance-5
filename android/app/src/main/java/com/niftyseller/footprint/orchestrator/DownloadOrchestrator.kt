package com.niftyseller.footprint.orchestrator

import com.niftyseller.footprint.config.AppConfig
import com.niftyseller.footprint.filter.FootprintFilter
import com.niftyseller.footprint.model.DownloadState
import com.niftyseller.footprint.model.SessionFootprint
import com.niftyseller.footprint.network.GitHubClient
import com.niftyseller.footprint.session.SessionResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class DownloadOrchestrator(private val client: GitHubClient = GitHubClient()) {
    suspend fun run(
        endDate: LocalDate,
        expiry: LocalDate,
        sessions: Int = AppConfig.DEFAULT_SESSIONS,
        emit: (DownloadState) -> Unit
    ): DownloadState = withContext(Dispatchers.IO) {
        try {
            emit(DownloadState.Resolving("Listing published Stage 1 Releases…"))
            val releases = client.listStage1Releases()
            val selected = SessionResolver.resolve(releases, endDate, sessions)
            if (selected.isEmpty()) return@withContext fail("No nse-stage1-* Releases found at or before $endDate.", emit)
            if (selected.size < sessions) return@withContext fail(
                "Only ${selected.size} verified dated Releases exist; ${sessions} requested. Run the backfill workflow first.", emit
            )

            val footprints = mutableListOf<SessionFootprint>()
            val skipped = mutableListOf<String>()
            selected.forEachIndexed { index, release ->
                emit(DownloadState.Downloading(index, selected.size, release.date))
                val asset = release.zipAsset()
                if (asset == null) {
                    skipped += "${release.date}: expected ZIP asset missing"
                    return@forEachIndexed
                }
                if (asset.size !in 1..AppConfig.MAX_ASSET_BYTES) {
                    skipped += "${release.date}: ZIP asset size invalid or exceeds safety limit"
                    return@forEachIndexed
                }
                val bytes = try { client.downloadAsset(asset.downloadUrl) }
                    catch (exception: Exception) {
                        skipped += "${release.date}: ${exception.message ?: "download failed"}"
                        return@forEachIndexed
                    }
                emit(DownloadState.Filtering(index, selected.size, release.date))
                val footprint = FootprintFilter.extractSession(bytes, expiry)
                if (footprint == null) skipped += "${release.date}: no NIFTY contracts for expiry $expiry"
                else footprints += footprint.copy(date = release.date)
            }
            if (skipped.isNotEmpty() || footprints.size != sessions) {
                return@withContext fail(
                    "Incomplete history: analyzed ${footprints.size}/$sessions sessions. " +
                        skipped.take(5).joinToString("; "),
                    emit
                )
            }
            val result = DownloadState.Done(footprints.sortedBy { it.date }, emptyList())
            emit(result)
            result
        } catch (exception: Exception) {
            fail(exception.message ?: "Unknown download error", emit)
        }
    }

    private fun fail(message: String, emit: (DownloadState) -> Unit): DownloadState =
        DownloadState.Error(message).also(emit)
}
