package com.ahlalquran.app.update

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class Phase { IDLE, AVAILABLE, DOWNLOADING, READY, FAILED }

data class UpdateState(
    val phase: Phase = Phase.IDLE,
    val release: ReleaseInfo? = null,
    val force: Boolean = false,
    val progress: Float? = 0f,
    val error: String? = null,
    val file: File? = null,
)

/**
 * Soft update: dialog, "Later" hides it until the app is started again.
 * Force update (release flag or installed < minSupportedCode): blocking screen, no skip.
 * Checks on start, on every resume (call [check] from onResume) and every 6h while the app is alive.
 */
class UpdateViewModel(app: Application) : AndroidViewModel(app) {
    private var snoozedId: String? = null // in memory only: a fresh start asks again
    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()
    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            while (true) {
                check()
                delay(PERIOD_MS)
            }
        }
    }

    private fun installedCode(): Long {
        val ctx = getApplication<Application>()
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
    }

    fun check() {
        if (_state.value.phase == Phase.DOWNLOADING) return
        viewModelScope.launch {
            val r = UpdateRepository.latest() ?: return@launch
            val installed = installedCode()
            if (!UpdatePolicy.needsPrompt(installed, r)) {
                _state.value = UpdateState()
                return@launch
            }
            val force = UpdatePolicy.isForced(installed, r)
            if (!force && r.id == snoozedId) return@launch
            val cur = _state.value
            // keep a finished download / failure for the same release instead of resetting the UI
            if (cur.release?.id == r.id && cur.phase != Phase.IDLE && cur.phase != Phase.AVAILABLE) {
                _state.update { it.copy(force = force) }
            } else {
                _state.value = UpdateState(Phase.AVAILABLE, r, force)
            }
        }
    }

    /** Soft only: hide until the next start. */
    fun later() {
        if (_state.value.force) return
        snoozedId = _state.value.release?.id
        _state.value = UpdateState()
    }

    fun startUpdate() {
        val s = _state.value
        val r = s.release ?: return
        if (s.phase == Phase.DOWNLOADING) return
        if (s.phase == Phase.READY && s.file != null) { install(s.file); return }
        _state.update { it.copy(phase = Phase.DOWNLOADING, progress = 0f, error = null) }
        downloadJob = viewModelScope.launch {
            val app = getApplication<Application>()
            try {
                val file = ApkDownloader.download(
                    url = UpdateRepository.absoluteUrl(r.downloadPath),
                    dir = File(app.filesDir, "apk_updates"),
                    release = r,
                ) { p -> _state.update { it.copy(progress = p) } }
                _state.update { it.copy(phase = Phase.READY, file = file, progress = 1f) }
                install(file)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(phase = Phase.FAILED, error = e.message ?: "download failed") }
            }
        }
    }

    fun install(file: File) {
        ApkInstaller.install(getApplication(), file)
    }

    companion object {
        private const val PERIOD_MS = 6L * 60 * 60 * 1000
    }
}
