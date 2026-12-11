package com.ahlalquran.app.update

import kotlinx.serialization.Serializable

/** Response of GET /api/v1/app-releases/latest. */
@Serializable
data class ReleaseInfo(
    val id: String,
    val versionCode: Long,
    val versionName: String,
    val forceUpdate: Boolean = false,
    val minSupportedCode: Long = 0,
    val notes: String = "",
    val sha256: String,
    val size: Long = 0,
    val downloadPath: String,
)

/**
 * Pure policy, no Android deps (easy to unit test).
 * - outdated: server has a newer build
 * - belowFloor: installed build is under the tenant's minimum supported code -> must update
 */
object UpdatePolicy {
    fun isOutdated(installed: Long, r: ReleaseInfo) = r.versionCode > installed
    fun isBelowFloor(installed: Long, r: ReleaseInfo) = r.minSupportedCode > 0 && installed < r.minSupportedCode
    fun isForced(installed: Long, r: ReleaseInfo) = r.forceUpdate || isBelowFloor(installed, r)
    fun needsPrompt(installed: Long, r: ReleaseInfo) = isOutdated(installed, r) || isBelowFloor(installed, r)
}
