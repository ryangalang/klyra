package com.music.bitchord.desktop

import app.klyra.shared.HttpApi
import app.klyra.shared.KlyraReleases
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

internal object DesktopUpdateChecker {
    data class UpdateInfo(
        val version: String,
        val releaseUrl: String,
        val downloadUrl: String?,
        val notes: String?,
        val asset: KlyraReleases.Asset,
    )

    sealed class CheckStatus {
        data object Idle : CheckStatus()
        data object Checking : CheckStatus()
        data object UpToDate : CheckStatus()
        data class Available(val version: String) : CheckStatus()
        data class Error(val message: String) : CheckStatus()
    }

    val currentVersion: String = System.getProperty("bitchord.version") ?: "1.8-klyra.13"
    internal val client = HttpApi().client

    private val _checkStatus = MutableStateFlow<CheckStatus>(CheckStatus.Idle)
    val checkStatus: StateFlow<CheckStatus> = _checkStatus.asStateFlow()

    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available: StateFlow<UpdateInfo?> = _available.asStateFlow()

    suspend fun check(userInitiated: Boolean = false): UpdateInfo? = withContext(Dispatchers.IO) {
        if (userInitiated || _checkStatus.value is CheckStatus.Idle) {
            _checkStatus.value = CheckStatus.Checking
        }
        try {
            val release = KlyraReleases.fetch(client)
            if (release == null || !KlyraReleases.newer(release.version, currentVersion)) {
                _available.value = null
                _checkStatus.value = CheckStatus.UpToDate
                return@withContext null
            }
            val asset = release.assets.firstOrNull { it.name == "Klyra-Windows-x64-setup.exe" }
                ?: run {
                    _available.value = null
                    _checkStatus.value = if (userInitiated) {
                        CheckStatus.Error("Release ${release.version} has no Windows installer yet.")
                    } else {
                        CheckStatus.UpToDate
                    }
                    return@withContext null
                }
            val info = UpdateInfo(release.version, KlyraReleases.PAGE, asset.url, release.notes, asset)
            _available.value = info
            _checkStatus.value = CheckStatus.Available(release.version)
            info
        } catch (t: Throwable) {
            if (userInitiated) {
                _checkStatus.value = CheckStatus.Error(t.message ?: "Could not check for updates.")
            }
            null
        }
    }
}
