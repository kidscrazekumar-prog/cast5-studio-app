package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.PreFlightDecisionService
import com.example.ai.PreFlightEvaluation
import com.example.appContainer
import com.example.data.local.AppLanguage
import com.example.data.local.ChannelEntity
import com.example.data.local.MetadataTemplateEntity
import com.example.data.local.SavedDraft
import com.example.data.local.UploadBatchEntity
import com.example.data.local.UploadBatchWithTasks
import com.example.data.local.UploadTaskStatus
import com.example.data.model.YouTubeChannel
import com.example.data.network.YouTubeApiException
import com.example.data.repository.PickedThumbnailMeta
import com.example.data.repository.PickedVideoMeta
import com.example.data.repository.StudioRepository
import com.example.ui.components.PlaylistPickerUiState
import com.example.ui.model.StudioText
import com.example.ui.util.formatScheduledDateTime
import com.example.util.NetworkErrorHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PreFlightUiState {
    data object Idle : PreFlightUiState
    data object Loading : PreFlightUiState
    data class Success(val evaluation: PreFlightEvaluation) : PreFlightUiState
    data class Error(val message: String) : PreFlightUiState
}

@Immutable
data class StudioUiState(
    val language: AppLanguage = AppLanguage.HINDI,
    val channels: List<ChannelEntity> = emptyList(),
    val selectedVideo: PickedVideoMeta? = null,
    val videoPreviewBitmap: Bitmap? = null,
    val selectedThumbnail: PickedThumbnailMeta? = null,
    val thumbnailPreviewBitmap: Bitmap? = null,
    val title: String = "",
    val description: String = "",
    val tagsCsv: String = "",
    val privacyStatus: String = "private",
    val scheduledAtEpochMs: Long? = null,
    val categoryId: String = "22",
    val madeForKids: Boolean = false,
    val isShortMode: Boolean = false,
    val scheduleFbReminderWithUpload: Boolean = true,
    val wifiOnlyUpload: Boolean = false,
    val templates: List<MetadataTemplateEntity> = emptyList(),
    val hasSavedDraftRestored: Boolean = false,
    val isCheckingTokens: Boolean = false,
    val expiredTokenChannels: List<YouTubeChannel> = emptyList(),
    val showDuplicateWarning: Boolean = false,
    val isStagingUpload: Boolean = false,
    val connectingSlot: Int? = null,
    val isVerifyingConnection: Boolean = false,
    val connectError: String? = null,
    val isSubmittingReport: Boolean = false,
    val reportErrorMessage: String? = null,
    val snackbarMessage: String? = null,
    val preFlightState: PreFlightUiState = PreFlightUiState.Idle,
    val playlistPicker: PlaylistPickerUiState = PlaylistPickerUiState()
)

private data class FormDraftState(
    val selectedVideo: PickedVideoMeta? = null,
    val videoPreviewBitmap: Bitmap? = null,
    val selectedThumbnail: PickedThumbnailMeta? = null,
    val thumbnailPreviewBitmap: Bitmap? = null,
    val title: String = "",
    val description: String = "",
    val tagsCsv: String = "",
    val privacyStatus: String = "private",
    val scheduledAtEpochMs: Long? = null,
    val categoryId: String = "22",
    val madeForKids: Boolean = false,
    val isShortMode: Boolean = false,
    val scheduleFbReminderWithUpload: Boolean = true,
    val hasSavedDraftRestored: Boolean = false,
    val isCheckingTokens: Boolean = false,
    val expiredTokenChannels: List<YouTubeChannel> = emptyList(),
    val showDuplicateWarning: Boolean = false,
    val isStagingUpload: Boolean = false,
    val connectingSlot: Int? = null,
    val isVerifyingConnection: Boolean = false,
    val connectError: String? = null,
    val isSubmittingReport: Boolean = false,
    val reportErrorMessage: String? = null,
    val snackbarMessage: String? = null,
    val preFlightState: PreFlightUiState = PreFlightUiState.Idle,
    val playlistPicker: PlaylistPickerUiState = PlaylistPickerUiState()
)

@OptIn(FlowPreview::class)
class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val container = application.appContainer()
    private val repository: StudioRepository = container.studioRepository
    private val userFirebaseRepository by lazy { container.userFirebaseRepository }
    private val preFlightService by lazy { PreFlightDecisionService() }
    private val draftState = MutableStateFlow(FormDraftState())

    val languageFlow: StateFlow<AppLanguage> = repository.languageFlow
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppLanguage.HINDI
        )

    val linkedChannelCountFlow: StateFlow<Int> = repository.channelsFlow
        .map { it.size }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val batchesFlow: StateFlow<List<UploadBatchWithTasks>> = repository.batchesFlow
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activeUploadCountFlow: StateFlow<Int> = batchesFlow
        .map { batches ->
            batches.sumOf { batch ->
                batch.tasks.count {
                    it.status == UploadTaskStatus.QUEUED.name ||
                        it.status == UploadTaskStatus.INITIALIZING.name ||
                        it.status == UploadTaskStatus.UPLOADING.name
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val uiState: StateFlow<StudioUiState> = combine(
        languageFlow,
        repository.channelsFlow.distinctUntilChanged(),
        repository.wifiOnlyUploadFlow.distinctUntilChanged(),
        repository.templatesFlow.distinctUntilChanged(),
        draftState
    ) { lang, channels, wifiOnly, templates, draft ->
        StudioUiState(
            language = lang,
            channels = channels,
            selectedVideo = draft.selectedVideo,
            videoPreviewBitmap = draft.videoPreviewBitmap,
            selectedThumbnail = draft.selectedThumbnail,
            thumbnailPreviewBitmap = draft.thumbnailPreviewBitmap,
            title = draft.title,
            description = draft.description,
            tagsCsv = draft.tagsCsv,
            privacyStatus = draft.privacyStatus,
            scheduledAtEpochMs = draft.scheduledAtEpochMs,
            categoryId = draft.categoryId,
            madeForKids = draft.madeForKids,
            isShortMode = draft.isShortMode,
            scheduleFbReminderWithUpload = draft.scheduleFbReminderWithUpload,
            wifiOnlyUpload = wifiOnly,
            templates = templates,
            hasSavedDraftRestored = draft.hasSavedDraftRestored,
            isCheckingTokens = draft.isCheckingTokens,
            expiredTokenChannels = draft.expiredTokenChannels,
            showDuplicateWarning = draft.showDuplicateWarning,
            isStagingUpload = draft.isStagingUpload,
            connectingSlot = draft.connectingSlot,
            isVerifyingConnection = draft.isVerifyingConnection,
            connectError = draft.connectError,
            isSubmittingReport = draft.isSubmittingReport,
            reportErrorMessage = draft.reportErrorMessage,
            snackbarMessage = draft.snackbarMessage,
            preFlightState = draft.preFlightState,
            playlistPicker = draft.playlistPicker
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState()
    )

    init {
        viewModelScope.launch {
            // Restore last auto-saved draft cleanly before starting debounced draft saving
            val defaultPrivacy = runCatching { repository.defaultPrivacyFlow.first() }.getOrDefault("private")
            val saved = runCatching { repository.readSavedDraft() }.getOrDefault(SavedDraft())
            if (saved.hasContent) {
                val restoredVideoUri = saved.videoUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
                val restoredVideo = restoredVideoUri?.let {
                    repository.inspectVideoUri(it).getOrNull()
                }
                val restoredVideoBmp = if (restoredVideo != null) {
                    extractScaledVideoPreview(restoredVideo.uri)
                } else null

                val restoredThumbUri = saved.thumbnailUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
                val restoredThumb = restoredThumbUri?.let {
                    repository.inspectThumbnailUri(it).getOrNull()
                }
                val restoredThumbBmp = if (restoredThumb != null) {
                    extractScaledImagePreview(restoredThumb.uri)
                } else null

                draftState.update { current ->
                    current.copy(
                        selectedVideo = current.selectedVideo ?: restoredVideo,
                        videoPreviewBitmap = current.videoPreviewBitmap ?: restoredVideoBmp,
                        selectedThumbnail = current.selectedThumbnail ?: restoredThumb,
                        thumbnailPreviewBitmap = current.thumbnailPreviewBitmap ?: restoredThumbBmp,
                        title = current.title.ifBlank { saved.title },
                        description = current.description.ifBlank { saved.description },
                        tagsCsv = current.tagsCsv.ifBlank { saved.tagsCsv },
                        categoryId = saved.categoryId,
                        privacyStatus = saved.privacyStatus,
                        madeForKids = saved.madeForKids,
                        isShortMode = saved.isShortMode,
                        hasSavedDraftRestored = true
                    )
                }
            } else {
                draftState.update { current ->
                    if (!current.hasSavedDraftRestored && current.title.isBlank() && current.selectedVideo == null) {
                        current.copy(privacyStatus = defaultPrivacy)
                    } else current
                }
            }

            // Auto-save active draft after brief typing settle (450ms)
            draftState
                .drop(1)
                .map { d ->
                    SavedDraft(
                        title = d.title,
                        description = d.description,
                        tagsCsv = d.tagsCsv,
                        categoryId = d.categoryId,
                        privacyStatus = if (d.privacyStatus == "scheduled") "private" else d.privacyStatus,
                        madeForKids = d.madeForKids,
                        isShortMode = d.isShortMode,
                        videoUriString = d.selectedVideo?.uri?.toString(),
                        thumbnailUriString = d.selectedThumbnail?.uri?.toString()
                    )
                }
                .distinctUntilChanged()
                .debounce(450L)
                .collect { draftToSave ->
                    if (draftToSave.hasContent) {
                        repository.saveDraft(draftToSave)
                    } else {
                        repository.clearDraft()
                    }
                }
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (languageFlow.value == AppLanguage.HINDI) {
                AppLanguage.ENGLISH
            } else {
                AppLanguage.HINDI
            }
            repository.setLanguage(next)
        }
    }

    fun toggleWifiOnlyUpload(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWifiOnlyUpload(enabled)
        }
    }

    fun onVideoPicked(uri: Uri, fromShareSheet: Boolean = false) {
        val text = StudioText(uiState.value.language)
        viewModelScope.launch {
            val result = repository.inspectVideoUri(uri)
            result.onSuccess { meta ->
                val thumb = extractScaledVideoPreview(uri)
                val autoTitle = meta.displayName
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .take(100)
                draftState.update { current ->
                    current.copy(
                        selectedVideo = meta,
                        videoPreviewBitmap = thumb,
                        title = current.title.ifBlank { autoTitle },
                        isShortMode = meta.isAutoShortEligible || current.isShortMode,
                        showDuplicateWarning = false,
                        snackbarMessage = if (fromShareSheet) text.sharedVideoLoadedMsg else current.snackbarMessage
                    )
                }
            }.onFailure { err ->
                showMessage(err.message ?: "Failed to read selected video.")
            }
        }
    }

    fun onThumbnailPicked(uri: Uri) {
        viewModelScope.launch {
            val result = repository.inspectThumbnailUri(uri)
            result.onSuccess { meta ->
                val preview = extractScaledImagePreview(uri)
                draftState.update {
                    it.copy(
                        selectedThumbnail = meta,
                        thumbnailPreviewBitmap = preview
                    )
                }
            }.onFailure { err ->
                showMessage(err.message ?: "Failed to load selected thumbnail.")
            }
        }
    }

    fun clearThumbnail() {
        draftState.update {
            it.copy(
                selectedThumbnail = null,
                thumbnailPreviewBitmap = null
            )
        }
    }

    fun clearDraft() {
        viewModelScope.launch {
            val defaultPrivacy = runCatching { repository.defaultPrivacyFlow.first() }.getOrDefault("private")
            repository.clearDraft()
            draftState.update {
                FormDraftState(
                    privacyStatus = defaultPrivacy,
                    connectingSlot = it.connectingSlot,
                    isVerifyingConnection = it.isVerifyingConnection,
                    connectError = it.connectError
                )
            }
        }
    }

    fun saveCurrentAsTemplate(templateName: String) {
        val s = uiState.value
        val text = StudioText(s.language)
        if (templateName.isBlank()) return
        viewModelScope.launch {
            repository.saveMetadataTemplate(
                name = templateName,
                titlePrefix = s.title,
                descriptionTemplate = s.description,
                tagsCsv = s.tagsCsv,
                categoryId = s.categoryId,
                isShort = s.isShortMode
            )
            showMessage(text.templateSavedMsg)
        }
    }

    fun applyTemplate(template: MetadataTemplateEntity) {
        val text = StudioText(uiState.value.language)
        draftState.update { current ->
            current.copy(
                title = if (current.title.isBlank() && template.titlePrefix.isNotBlank()) {
                    template.titlePrefix.take(100)
                } else current.title,
                description = template.descriptionTemplate.take(5000),
                tagsCsv = template.tagsCsv.take(500),
                categoryId = template.categoryId,
                isShortMode = template.isShort,
                snackbarMessage = text.templateAppliedMsg
            )
        }
    }

    fun deleteTemplate(id: String) {
        viewModelScope.launch {
            repository.deleteMetadataTemplate(id)
        }
    }

    private suspend fun extractScaledVideoPreview(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(getApplication(), uri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        1_000_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        480,
                        320
                    ) ?: retriever.getScaledFrameAtTime(
                        0L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        480,
                        320
                    )
                } else {
                    val raw = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                    raw?.let { downscaleBitmap(it, 480, 320) }
                }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()
    }

    private suspend fun extractScaledImagePreview(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val cr = getApplication<Application>().contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 360) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            decoded?.let { downscaleBitmap(it, 480, 270) }
        }.getOrNull()
    }

    private fun downscaleBitmap(bitmap: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val scale = minOf(
            maxW.toFloat() / bitmap.width.coerceAtLeast(1),
            maxH.toFloat() / bitmap.height.coerceAtLeast(1),
            1f
        )
        if (scale >= 0.99f) return bitmap
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    fun updateTitle(value: String) {
        draftState.update { it.copy(title = value.take(100)) }
    }

    fun updateDescription(value: String) {
        draftState.update { it.copy(description = value.take(5000)) }
    }

    fun updateTags(value: String) {
        draftState.update { it.copy(tagsCsv = value.take(500)) }
    }

    fun updatePrivacy(status: String) {
        draftState.update { current ->
            val defaultSchedule = current.scheduledAtEpochMs
                ?: (System.currentTimeMillis() + 2 * 60 * 60 * 1000L)
            current.copy(
                privacyStatus = status,
                scheduledAtEpochMs = if (status == "scheduled") defaultSchedule else current.scheduledAtEpochMs
            )
        }
    }

    fun updateScheduledAt(epochMs: Long) {
        draftState.update {
            it.copy(
                privacyStatus = "scheduled",
                scheduledAtEpochMs = epochMs
            )
        }
    }

    fun updateCategory(categoryId: String) {
        draftState.update { it.copy(categoryId = categoryId) }
    }

    fun updateMadeForKids(value: Boolean) {
        draftState.update { it.copy(madeForKids = value) }
    }

    fun updateShortMode(isShort: Boolean) {
        draftState.update { it.copy(isShortMode = isShort) }
    }

    fun updateScheduleFbReminderWithUpload(enabled: Boolean) {
        draftState.update { it.copy(scheduleFbReminderWithUpload = enabled) }
    }

    fun scheduleFacebookReminderOnly() {
        val state = uiState.value
        val text = StudioText(state.language)
        val video = state.selectedVideo
        if (video == null) {
            showMessage(text.msgNeedVideo)
            return
        }
        val scheduledAt = state.scheduledAtEpochMs
        if (scheduledAt == null || scheduledAt <= System.currentTimeMillis() + 60_000L) {
            showMessage(text.msgScheduleMustBeFuture)
            return
        }
        viewModelScope.launch {
            draftState.update { it.copy(isStagingUpload = true) }
            val res = repository.scheduleStandaloneFacebookReminder(
                videoMeta = video,
                publishAtEpochMs = scheduledAt,
                title = state.title,
                description = state.description,
                tagsCsv = state.tagsCsv,
                isShort = state.isShortMode
            )
            res.fold(
                onSuccess = {
                    val whenLabel = formatScheduledDateTime(scheduledAt)
                    draftState.update {
                        it.copy(
                            isStagingUpload = false,
                            snackbarMessage = text.fbReminderScheduledMsg(whenLabel)
                        )
                    }
                },
                onFailure = { err ->
                    draftState.update {
                        it.copy(
                            isStagingUpload = false,
                            snackbarMessage = err.message ?: "Failed to schedule Facebook reminder."
                        )
                    }
                }
            )
        }
    }

    fun scheduleBatchFacebookReminder(batch: UploadBatchEntity) {
        val state = uiState.value
        val text = StudioText(state.language)
        val publishAt = batch.publishAtEpochMs ?: return
        if (publishAt <= System.currentTimeMillis() + 60_000L) {
            showMessage(text.msgScheduleMustBeFuture)
            return
        }
        viewModelScope.launch {
            repository.scheduleFacebookReminderForBatch(
                batchId = batch.batchId,
                publishAtEpochMs = publishAt,
                title = batch.title,
                description = batch.description,
                tagsCsv = batch.tagsCsv,
                mimeType = batch.mimeType,
                isShort = batch.isShort
            ).fold(
                onSuccess = {
                    showMessage(text.fbReminderScheduledMsg(formatScheduledDateTime(publishAt)))
                },
                onFailure = {
                    showMessage(text.fbFileMissingMsg)
                }
            )
        }
    }

    fun dismissDuplicateWarning() {
        draftState.update { it.copy(showDuplicateWarning = false) }
    }

    fun dismissExpiredTokenDialog() {
        draftState.update { it.copy(expiredTokenChannels = emptyList()) }
    }

    fun startBroadcastUpload(
        bypassDuplicateCheck: Boolean = false,
        onNavigateToQueue: () -> Unit
    ) {
        val state = uiState.value
        val text = StudioText(state.language)
        val video = state.selectedVideo
        if (video == null) {
            showMessage(text.msgNeedVideo)
            return
        }
        if (state.title.isBlank()) {
            showMessage(text.msgNeedTitle)
            return
        }
        val targetSlots = state.channels.filter { it.isEnabledForUpload }.map { it.slotIndex }
        if (targetSlots.isEmpty()) {
            showMessage(text.msgNeedChannel)
            return
        }

        val isScheduled = state.privacyStatus == "scheduled"
        val scheduledAt = state.scheduledAtEpochMs
        if (isScheduled && (scheduledAt == null || scheduledAt <= System.currentTimeMillis() + 2 * 60_000L)) {
            showMessage(text.msgScheduleMustBeFuture)
            return
        }
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            showMessage(NetworkErrorHelper.offlineMessage(state.language))
            return
        }

        // Duplicate Broadcast Guard
        if (!bypassDuplicateCheck) {
            val cleanTitle = state.title.trim()
            val isDuplicate = batchesFlow.value.any { existing ->
                existing.batch.originalFileName == video.displayName &&
                    existing.batch.title.trim().equals(cleanTitle, ignoreCase = true)
            }
            if (isDuplicate) {
                draftState.update { it.copy(showDuplicateWarning = true) }
                return
            }
        }

        val effectivePrivacy = if (isScheduled) "private" else state.privacyStatus
        val publishAtEpochMs = if (isScheduled) scheduledAt else null

        viewModelScope.launch {
            // Pre-upload OAuth token health check before copying large video files
            draftState.update {
                it.copy(
                    showDuplicateWarning = false,
                    isCheckingTokens = true,
                    expiredTokenChannels = emptyList()
                )
            }
            val expired = runCatching { repository.verifyAndRefreshTokens(targetSlots) }
                .getOrDefault(emptyList())
            if (expired.isNotEmpty()) {
                draftState.update {
                    it.copy(
                        isCheckingTokens = false,
                        expiredTokenChannels = expired
                    )
                }
                return@launch
            }

            draftState.update { it.copy(isCheckingTokens = false, isStagingUpload = true) }
            val res = repository.startMultiChannelUpload(
                videoMeta = video,
                thumbnailMeta = state.selectedThumbnail,
                title = state.title,
                description = state.description,
                tagsCsv = state.tagsCsv,
                privacyStatus = effectivePrivacy,
                categoryId = state.categoryId,
                madeForKids = state.madeForKids,
                targetSlotIndices = targetSlots,
                publishAtEpochMs = publishAtEpochMs,
                isShort = state.isShortMode
            )
            res.fold(
                onSuccess = { batchId ->
                    if (isScheduled && scheduledAt != null && state.scheduleFbReminderWithUpload) {
                        repository.scheduleFacebookReminderForBatch(
                            batchId = batchId,
                            publishAtEpochMs = scheduledAt,
                            title = state.title,
                            description = state.description,
                            tagsCsv = state.tagsCsv,
                            mimeType = video.mimeType,
                            isShort = state.isShortMode
                        )
                    }
                    val defaultPrivacy = runCatching { repository.defaultPrivacyFlow.first() }.getOrDefault("private")
                    repository.clearDraft()
                    draftState.update {
                        it.copy(
                            isStagingUpload = false,
                            selectedVideo = null,
                            videoPreviewBitmap = null,
                            selectedThumbnail = null,
                            thumbnailPreviewBitmap = null,
                            title = "",
                            description = "",
                            tagsCsv = "",
                            scheduledAtEpochMs = null,
                            isShortMode = false,
                            hasSavedDraftRestored = false,
                            privacyStatus = defaultPrivacy,
                            snackbarMessage = text.msgUploadStarted
                        )
                    }
                    onNavigateToQueue()
                },
                onFailure = { err ->
                    draftState.update {
                        it.copy(
                            isStagingUpload = false,
                            snackbarMessage = err.message ?: "Failed to queue upload."
                        )
                    }
                }
            )
        }
    }

    fun retryTask(taskId: String) {
        viewModelScope.launch {
            repository.retryTask(taskId)
        }
    }

    fun retryThumbnailOnly(taskId: String) {
        val text = StudioText(uiState.value.language)
        viewModelScope.launch {
            repository.retryThumbnailOnly(taskId)
            showMessage(text.thumbRetryingMsg)
        }
    }

    fun retryPlaylistOnly(taskId: String) {
        val text = StudioText(uiState.value.language)
        viewModelScope.launch {
            repository.retryPlaylistOnly(taskId)
            showMessage(text.playlistRetryingMsg)
        }
    }

    fun cancelTask(taskId: String) {
        val text = StudioText(uiState.value.language)
        viewModelScope.launch {
            repository.cancelTask(taskId)
            showMessage(text.uploadCancelledMsg)
        }
    }

    fun cancelBatch(batchId: String) {
        val text = StudioText(uiState.value.language)
        viewModelScope.launch {
            repository.cancelBatch(batchId)
            showMessage(text.uploadCancelledMsg)
        }
    }

    fun deleteBatch(batchId: String) {
        viewModelScope.launch {
            repository.deleteBatch(batchId)
        }
    }

    fun clearCompletedBatches() {
        viewModelScope.launch {
            repository.clearCompletedBatches()
        }
    }

    fun clearSnackbar() {
        draftState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        draftState.update { it.copy(snackbarMessage = msg) }
    }

    fun runPreFlightCheck() {
        val state = uiState.value
        val text = StudioText(state.language)
        if (state.title.isBlank() && state.description.isBlank() && state.tagsCsv.isBlank()) {
            showMessage(text.msgNeedTitle)
            return
        }
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draftState.update {
                it.copy(preFlightState = PreFlightUiState.Error(NetworkErrorHelper.offlineMessage(state.language)))
            }
            return
        }
        if (state.preFlightState is PreFlightUiState.Loading) {
            return
        }

        viewModelScope.launch {
            draftState.update { it.copy(preFlightState = PreFlightUiState.Loading) }
            try {
                val evaluation = preFlightService.evaluateDraft(
                    title = state.title,
                    description = state.description,
                    tagsCsv = state.tagsCsv,
                    currentPrivacy = state.privacyStatus,
                    channels = state.channels.map { it.toDomain() },
                    language = state.language
                )
                draftState.update { it.copy(preFlightState = PreFlightUiState.Success(evaluation)) }
            } catch (e: TimeoutCancellationException) {
                Log.e("StudioViewModel", "Pre-flight AI check timed out after fallback", e)
                draftState.update {
                    it.copy(
                        preFlightState = PreFlightUiState.Error(
                            NetworkErrorHelper.toFriendlyErrorMessage(e, state.language)
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Pre-flight AI check failed", e)
                draftState.update {
                    it.copy(
                        preFlightState = PreFlightUiState.Error(
                            NetworkErrorHelper.toFriendlyErrorMessage(e, state.language)
                        )
                    )
                }
            }
        }
    }

    fun applyAiSuggestions(evaluation: PreFlightEvaluation) {
        val text = StudioText(uiState.value.language)
        val validPrivacy = setOf("public", "unlisted", "private")
        draftState.update { current ->
            current.copy(
                title = evaluation.improvedTitle.ifBlank { current.title }.take(100),
                tagsCsv = if (evaluation.suggestedTags.isNotEmpty()) {
                    evaluation.suggestedTags.joinToString(", ")
                } else {
                    current.tagsCsv
                },
                privacyStatus = if (evaluation.recommendedPrivacy in validPrivacy) {
                    evaluation.recommendedPrivacy
                } else {
                    current.privacyStatus
                },
                snackbarMessage = text.aiSuggestionsAppliedMsg
            )
        }
    }

    fun toggleChannelUpload(slotIndex: Int, enabled: Boolean) {
        viewModelScope.launch {
            repository.setChannelEnabled(slotIndex, enabled)
        }
    }

    fun openPlaylistPicker(slotIndex: Int) {
        val channel = uiState.value.channels.firstOrNull { it.slotIndex == slotIndex } ?: return
        draftState.update {
            it.copy(
                playlistPicker = PlaylistPickerUiState(
                    slotIndex = slotIndex,
                    channelTitle = channel.channelTitle,
                    selectedPlaylistId = channel.defaultPlaylistId,
                    isLoading = true,
                    playlists = emptyList(),
                    errorMessage = null
                )
            )
        }
        refreshPlaylistsForSlot(slotIndex)
    }

    fun refreshPlaylistsForSlot(slotIndex: Int) {
        val lang = uiState.value.language
        val text = StudioText(lang)
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draftState.update { current ->
                current.copy(
                    playlistPicker = current.playlistPicker.copy(
                        isLoading = false,
                        errorMessage = NetworkErrorHelper.offlineMessage(lang)
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            draftState.update { current ->
                current.copy(
                    playlistPicker = current.playlistPicker.copy(
                        isLoading = true,
                        errorMessage = null
                    )
                )
            }
            repository.fetchChannelPlaylists(slotIndex).fold(
                onSuccess = { playlists ->
                    draftState.update { current ->
                        current.copy(
                            playlistPicker = current.playlistPicker.copy(
                                isLoading = false,
                                playlists = playlists,
                                errorMessage = null
                            )
                        )
                    }
                },
                onFailure = { err ->
                    val friendly = if (err is YouTubeApiException && err.httpCode == 403) {
                        text.playlistScopeErrorHint
                    } else {
                        NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                    }
                    draftState.update { current ->
                        current.copy(
                            playlistPicker = current.playlistPicker.copy(
                                isLoading = false,
                                errorMessage = friendly
                            )
                        )
                    }
                }
            )
        }
    }

    fun selectPlaylistForSlot(slotIndex: Int, playlistId: String, playlistTitle: String) {
        val text = StudioText(uiState.value.language)
        viewModelScope.launch {
            repository.updateDefaultPlaylist(slotIndex, playlistId, playlistTitle)
            draftState.update { current ->
                current.copy(
                    playlistPicker = PlaylistPickerUiState(),
                    snackbarMessage = if (playlistId.isBlank()) {
                        text.playlistClearedMsg
                    } else {
                        text.playlistSelectedMsg(playlistTitle)
                    }
                )
            }
        }
    }

    fun closePlaylistPicker() {
        draftState.update { it.copy(playlistPicker = PlaylistPickerUiState()) }
    }

    fun openConnectSlot(slotIndex: Int) {
        draftState.update {
            it.copy(
                connectingSlot = slotIndex,
                connectError = null,
                isVerifyingConnection = false
            )
        }
    }

    fun closeConnectSlot() {
        draftState.update {
            it.copy(
                connectingSlot = null,
                connectError = null,
                isVerifyingConnection = false
            )
        }
    }

    fun setVerifyingConnection(verifying: Boolean) {
        draftState.update {
            it.copy(
                isVerifyingConnection = verifying,
                connectError = if (verifying) null else it.connectError
            )
        }
    }

    fun setConnectError(message: String) {
        draftState.update {
            it.copy(
                isVerifyingConnection = false,
                connectError = message
            )
        }
    }

    fun linkChannelWithToken(
        slotIndex: Int,
        accountEmail: String,
        accessToken: String,
        connectionMethod: String
    ) {
        val lang = uiState.value.language
        val text = StudioText(lang)
        if (accessToken.isBlank()) {
            setConnectError("Access token cannot be empty.")
            return
        }
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            setConnectError(NetworkErrorHelper.offlineMessage(lang))
            return
        }
        viewModelScope.launch {
            draftState.update { it.copy(isVerifyingConnection = true, connectError = null) }
            repository.linkChannelWithToken(
                slotIndex = slotIndex,
                accountEmail = accountEmail,
                accessToken = accessToken,
                connectionMethod = connectionMethod
            ).fold(
                onSuccess = { channel ->
                    draftState.update {
                        it.copy(
                            isVerifyingConnection = false,
                            connectingSlot = null,
                            connectError = null,
                            snackbarMessage = text.msgChannelLinked(channel.title)
                        )
                    }
                },
                onFailure = { err ->
                    draftState.update {
                        it.copy(
                            isVerifyingConnection = false,
                            connectError = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
    }

    fun clearReportError() {
        draftState.update { it.copy(reportErrorMessage = null) }
    }

    fun submitAiReport(
        source: String,
        reason: String,
        contentExcerpt: String,
        details: String,
        onReported: () -> Unit
    ) {
        val lang = uiState.value.language
        val hi = lang == AppLanguage.HINDI
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draftState.update {
                it.copy(reportErrorMessage = NetworkErrorHelper.offlineMessage(lang))
            }
            return
        }

        viewModelScope.launch {
            draftState.update { it.copy(isSubmittingReport = true, reportErrorMessage = null) }
            val result = userFirebaseRepository.submitAiReport(
                source = source,
                reason = reason,
                contentExcerpt = contentExcerpt,
                details = details
            )
            result.fold(
                onSuccess = {
                    val msg = if (hi) {
                        "रिपोर्ट सहेजी गई — आपके फ़ीडबैक के लिए धन्यवाद।"
                    } else {
                        "Report saved — thank you for flagging this response."
                    }
                    draftState.update {
                        it.copy(
                            isSubmittingReport = false,
                            reportErrorMessage = null,
                            snackbarMessage = msg
                        )
                    }
                    onReported()
                },
                onFailure = { err ->
                    draftState.update {
                        it.copy(
                            isSubmittingReport = false,
                            reportErrorMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
    }
}
