package com.bahoz.voyager.core.update

import android.content.Intent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class UpdateRelease(
    val buildNumber: Int,
    val tagName: String,
    val assetName: String,
    val downloadUrl: String,
    val fileSizeBytes: Long,
    val commitSummary: String?
)

sealed interface UpdateUiState {
    data object Hidden : UpdateUiState
    data class Available(val release: UpdateRelease) : UpdateUiState
    data class Downloading(val release: UpdateRelease, val progressPercent: Int) : UpdateUiState
    data class AwaitingPermission(val release: UpdateRelease) : UpdateUiState
    data class Installing(val release: UpdateRelease) : UpdateUiState
    data class Failed(val release: UpdateRelease, val message: String, val hasCachedApk: Boolean) : UpdateUiState
}

sealed interface UpdateOneShotEvent {
    data object OpenUnknownSourcesSettings : UpdateOneShotEvent
    data class LaunchInstallerConfirm(val intent: Intent) : UpdateOneShotEvent
}

sealed interface UpdateInstallResult {
    data class PendingUserAction(val intent: Intent) : UpdateInstallResult
    data object Success : UpdateInstallResult
    data class Failed(val message: String) : UpdateInstallResult
}

object UpdateEventBus {
    private val _results = MutableSharedFlow<UpdateInstallResult>(extraBufferCapacity = 8)
    val results: SharedFlow<UpdateInstallResult> = _results.asSharedFlow()
    fun emit(event: UpdateInstallResult) { _results.tryEmit(event) }
}
