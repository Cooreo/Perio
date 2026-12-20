package com.perio.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.perio.app.data.PerioRepository
import com.perio.app.data.StoredAppState
import com.perio.app.data.update.UpdateCheckResult
import com.perio.app.data.update.UpdateDownloadResult
import com.perio.app.data.update.UpdateManager
import com.perio.app.ui.theme.ThemeMode
import com.perio.app.ui.update.UpdateUiState
import com.perio.domain.model.CyclePrediction
import com.perio.domain.model.FlowLevel
import com.perio.domain.model.PeriodRecord
import com.perio.domain.prediction.CyclePredictor
import com.perio.domain.update.UpdateInfo
import com.perio.domain.update.UpdateVersionComparator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class PerioUiState(
    val stored: StoredAppState = StoredAppState(),
    val today: LocalDate = LocalDate.now(),
    val prediction: CyclePrediction = CyclePredictor.predict(emptyList(), LocalDate.now()),
)

class PerioViewModel(
    private val repository: PerioRepository,
    val updateManager: UpdateManager,
) : ViewModel() {

    private val _today = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<PerioUiState> = combine(
        repository.stateFlow,
        _today,
    ) { stored, today ->
        val prediction = CyclePredictor.predict(
            records = stored.records,
            today = today,
            manualCycleLength = stored.manualCycleLength,
        )
        PerioUiState(
            stored = stored,
            today = today,
            prediction = prediction,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PerioUiState(),
    )

    private val _showPeriodPrompt = MutableStateFlow(false)
    val showPeriodPrompt: StateFlow<Boolean> = _showPeriodPrompt.asStateFlow()

    private val _updateUiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Hidden)
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private val _updateCheckMessage = MutableStateFlow<String?>(null)
    val updateCheckMessage: StateFlow<String?> = _updateCheckMessage.asStateFlow()

    private var launchUpdateCheckStarted = false
    private var promptEvaluatedForGeneration = -1

    fun refreshToday() {
        val now = LocalDate.now()
        if (_today.value != now) {
            _today.value = now
        }
        if (uiState.value.stored.isLoaded) {
            viewModelScope.launch {
                repository.reconcilePeriods(now, uiState.value.prediction.averagePeriodLength)
            }
        }
    }

    fun reconcilePeriods(today: LocalDate, averagePeriodLength: Int) {
        viewModelScope.launch { repository.reconcilePeriods(today, averagePeriodLength) }
    }

    fun onHomeIntroFinished(introGeneration: Int) {
        if (promptEvaluatedForGeneration == introGeneration) return
        val current = uiState.value
        if (!current.stored.isLoaded || !current.stored.onboardingCompleted) return
        promptEvaluatedForGeneration = introGeneration

        val active = current.prediction.activePeriod
        val activeDay = active?.let { java.time.temporal.ChronoUnit.DAYS.between(it.startDate, current.today).toInt() + 1 }
        val checkInDue = current.stored.periodPromptEnabled && activeDay != null && activeDay in 2..10 && current.stored.lastPromptDate != current.today
        val shouldShow = checkInDue || CyclePredictor.shouldShowPeriodPrompt(
            prediction = current.prediction,
            today = current.today,
            promptEnabled = current.stored.periodPromptEnabled,
            lastPromptDate = current.stored.lastPromptDate,
            lastConfirmedDate = current.stored.lastConfirmedDate,
        )

        if (shouldShow) {
            _showPeriodPrompt.value = true
            viewModelScope.launch {
                repository.recordPromptShown(current.today)
            }
        }

        runLaunchUpdateCheckIfDue(current)
    }

    private fun runLaunchUpdateCheckIfDue(current: PerioUiState) {
        if (launchUpdateCheckStarted) return
        launchUpdateCheckStarted = true

        val todayEpoch = current.today.toEpochDay()
        if (!UpdateVersionComparator.shouldCheckForUpdate(current.stored.lastUpdateCheckEpochDay, todayEpoch)) {
            return
        }

        viewModelScope.launch {
            repository.recordUpdateChecked(todayEpoch)
            when (val result = updateManager.fetchLatestUpdate()) {
                is UpdateCheckResult.Available -> {
                    // Only surface update overlay when period prompt isn't taking focus
                    if (!_showPeriodPrompt.value) {
                        _updateUiState.value = UpdateUiState.Available(result.info)
                    }
                }
                UpdateCheckResult.UpToDate, UpdateCheckResult.Failed -> {
                    // Fail silently on launch; never block usage.
                }
            }
        }
    }

    fun manualCheckForUpdates() {
        if (_isCheckingUpdates.value) return
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            _updateCheckMessage.value = null
            val todayEpoch = _today.value.toEpochDay()
            repository.recordUpdateChecked(todayEpoch)

            when (val result = updateManager.fetchLatestUpdate()) {
                is UpdateCheckResult.Available -> {
                    _updateCheckMessage.value = "Version ${result.info.versionName} is available"
                    _updateUiState.value = UpdateUiState.Available(result.info)
                }
                UpdateCheckResult.UpToDate -> {
                    _updateCheckMessage.value = "You're up to date"
                }
                UpdateCheckResult.Failed -> {
                    _updateCheckMessage.value = "Couldn't check right now"
                }
            }
            _isCheckingUpdates.value = false
        }
    }

    fun confirmUpdate(info: UpdateInfo) {
        if (!updateManager.canRequestPackageInstalls()) {
            _updateUiState.value = UpdateUiState.NeedsPermission(
                info = info,
                permissionDeniedPreviously = false,
            )
            return
        }
        startUpdateDownload(info)
    }

    fun onInstallPermissionReturned(info: UpdateInfo) {
        if (updateManager.canRequestPackageInstalls()) {
            startUpdateDownload(info)
        } else {
            _updateUiState.value = UpdateUiState.NeedsPermission(
                info = info,
                permissionDeniedPreviously = true,
            )
        }
    }

    private fun startUpdateDownload(info: UpdateInfo) {
        viewModelScope.launch {
            _updateUiState.value = UpdateUiState.Downloading(info = info, progress = 0f)
            val result = updateManager.downloadAndVerifyApk(
                info = info,
                onProgress = { pct ->
                    _updateUiState.value = UpdateUiState.Downloading(info = info, progress = pct)
                },
            )
            when (result) {
                is UpdateDownloadResult.ReadyToInstall -> {
                    val launched = updateManager.launchSystemInstaller(result.apkFile)
                    if (launched) {
                        _updateUiState.value = UpdateUiState.Hidden
                    } else {
                        _updateUiState.value = UpdateUiState.Error(
                            info = info,
                            message = "Could not open the Android installer.",
                        )
                    }
                }
                is UpdateDownloadResult.Error -> {
                    _updateUiState.value = UpdateUiState.Error(
                        info = info,
                        message = result.message,
                    )
                }
            }
        }
    }

    fun dismissUpdateOverlay() {
        _updateUiState.value = UpdateUiState.Hidden
    }

    // ---- Period prompt actions ----

    fun answerPromptStartedToday() {
        _showPeriodPrompt.value = false
        val today = _today.value
        viewModelScope.launch {
            repository.logPeriodStart(today, today)
        }
    }

    fun answerPromptStartedEarlier(date: LocalDate) {
        _showPeriodPrompt.value = false
        val today = _today.value
        viewModelScope.launch {
            repository.logPeriodStart(date, today)
        }
    }

    fun answerPromptContinued() {
        _showPeriodPrompt.value = false
        val today = _today.value
        viewModelScope.launch { repository.recordPeriodConfirmed(today) }
    }

    fun answerPromptEnded(endDate: LocalDate) {
        _showPeriodPrompt.value = false
        val today = _today.value
        viewModelScope.launch {
            repository.logPeriodEnd(endDate, today)
            repository.recordPeriodConfirmed(today)
        }
    }

    fun dismissPeriodPrompt() {
        _showPeriodPrompt.value = false
    }

    // ---- Onboarding actions ----

    fun skipOnboardingWithDefaults() {
        viewModelScope.launch {
            repository.skipOnboardingWithDefaults()
        }
    }

    fun completeOnboarding(
        userName: String,
        pastPeriods: List<Pair<LocalDate, LocalDate?>>,
        activePeriodStart: LocalDate?,
    ) {
        val today = _today.value
        viewModelScope.launch {
            repository.completeOnboarding(
                userName = userName,
                pastPeriods = pastPeriods,
                activePeriodStart = activePeriodStart,
                today = today,
            )
        }
    }

    // ---- Logging & Calendar actions ----

    fun toggleMainPeriodAction() {
        val current = uiState.value
        viewModelScope.launch {
            if (current.prediction.isCurrentlyOnPeriod) {
                repository.endActivePeriod(current.today)
            } else {
                repository.logPeriodStart(current.today, current.today)
            }
        }
    }

    fun logPeriodStart(startDate: LocalDate) {
        val today = _today.value
        viewModelScope.launch {
            repository.logPeriodStart(startDate, today)
        }
    }

    fun logPeriodEnd(endDate: LocalDate) {
        val today = _today.value
        viewModelScope.launch {
            repository.logPeriodEnd(endDate, today)
        }
    }

    fun addPeriodRange(start: LocalDate, end: LocalDate) {
        val current = uiState.value
        viewModelScope.launch {
            repository.addPeriodRange(start, end, current.today, current.prediction.averagePeriodLength)
        }
    }

    fun toggleCalendarDay(date: LocalDate) {
        val current = uiState.value
        viewModelScope.launch {
            repository.toggleDay(
                date = date,
                today = current.today,
                averagePeriodLength = current.prediction.averagePeriodLength,
            )
        }
    }

    fun undoLastPeriodChange() {
        viewModelScope.launch { repository.undoLastPeriodChange() }
    }

    fun setDayFlow(date: LocalDate, flow: FlowLevel?) {
        viewModelScope.launch { repository.setDayFlow(date, flow) }
    }

    fun upsertRecord(record: PeriodRecord) {
        viewModelScope.launch {
            repository.upsertRecord(record)
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteRecord(id)
        }
    }

    // ---- Settings actions ----

    fun setManualCycleLength(days: Int?) {
        viewModelScope.launch {
            repository.setManualCycleLength(days)
        }
    }

    fun setPeriodPromptEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPeriodPromptEnabled(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    suspend fun exportDataJson(): String = repository.exportDataJson()

    fun deleteAllData() {
        _showPeriodPrompt.value = false
        promptEvaluatedForGeneration = -1
        viewModelScope.launch {
            repository.deleteAllData()
        }
    }

    class Factory(
        private val repository: PerioRepository,
        private val updateManager: UpdateManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PerioViewModel(repository, updateManager) as T
        }
    }
}
