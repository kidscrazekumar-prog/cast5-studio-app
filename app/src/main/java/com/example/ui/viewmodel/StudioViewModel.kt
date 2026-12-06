package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.example.ai.PreFlightDecisionService
import com.example.ai.PreFlightEvaluation
import com.example.data.local.AppLanguage
import com.example.data.local.ChannelEntity
import com.example.data.local.UploadBatchWithTasks
import com.example.data.repository.PickedVideoMeta
import com.example.data.repository.StudioRepository
import com.example.ui.model.StudioText
import com.example.util.NetworkErrorHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

data class StudioUiState(
    val language: AppLanguage = AppLanguage.HINDI,
    val channels: List<ChannelEntity> = emptyList(),
    val batches: List<UploadBatchWithTasks> = emptyList(),
    val selectedVideo: PickedVideoMeta? = null,
    val videoPreviewBitmap: Bitmap? = null,
    val title: String = "",
    val description: String = "",
    val tagsCsv: String = "",
    val privacyStatus: String = "private",
    val scheduledAtEpochMs: Long? = null,
    val categoryId: String = "22",
    val madeForKids: Boolean = false,
    val isStagingUpload: Boolean = false,
    val connectingSlot: Int? = null,
    val isVerifyingConnection: Boolean = false,
    val connectError: String? = null,
    val snackbarMessage: String? = null,
    val preFlightState: PreFlightUiState = PreFlightUiState.Idle
)

private data class FormDraftState(
    val selectedVideo: PickedVideoMeta? = null,
    val videoPreviewBitmap: Bitmap? = null,
    val title: String = "",
    val description: String = "",
    val tagsCsv: String = "",
    val privacyStatus: String = "private",
    val scheduledAtEpochMs: Long? = null,
    val categoryId: String = "22",
    val madeForKids: Boolean = false,
    val isStagingUpload: Boolean = false,
    val connectingSlot: Int? = null,
    val isVerifyingConnection: Boolean = false,
    val connectError: String? = null,
    val snackbarMessage: String? = null,
    val preFlightState: PreFlightUiState = PreFlightUiState.Idle
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudioRepository(application)
    private val preFlightService = PreFlightDecisionService()
    private val draftState = MutableStateFlow(FormDraftState())

    val uiState: StateFlow<StudioUiState> = combine(
        repository.languageFlow,
        repository.channelsFlow,
        repository.batchesFlow,
        draftState
    ) { lang, channels, batches, draft ->
        StudioUiState(
            language = lang,
            channels = channels,
            batches = batches,
            selectedVideo = draft.selectedVideo,
            videoPreviewBitmap = draft.videoPreviewBitmap,
            title = draft.title,
            description = draft.description,
            tagsCsv = draft.tagsCsv,
            privacyStatus = draft.privacyStatus,
            scheduledAtEpochMs = draft.scheduledAtEpochMs,
            categoryId = draft.categoryId,
            madeForKids = draft.madeForKids,
            isStagingUpload = draft.isStagingUpload,
            connectingSlot = draft.connectingSlot,
            isVerifyingConnection = draft.isVerifyingConnection,
            connectError = draft.connectError,
            snackbarMessage = draft.snackbarMessage,
            preFlightState = draft.preFlightState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState()
    )

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (uiState.value.language == AppLanguage.HINDI) {
                AppLanguage.ENGLISH
            } else {
                AppLanguage.HINDI
            }
            repository.setLanguage(next)
        }
    }

    fun onVideoPicked(uri: Uri) {
        viewModelScope.launch {
            val result = repository.inspectVideoUri(uri)
            result.onSuccess { meta ->
                val thumb = extractThumbnail(uri)
                val autoTitle = meta.displayName
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .take(100)
                draftState.update { current ->
                    current.copy(
                        selectedVideo = meta,
                        videoPreviewBitmap = thumb,
                        title = current.title.ifBlank { autoTitle }
                    )
                }
            }.onFailure { err ->
                showMessage(err.message ?: "Failed to read selected video.")
            }
        }
    }

    private suspend fun extractThumbnail(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(getApplication(), uri)
            val bmp = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            retriever.release()
            bmp
        }.getOrNull()
    }

    fun updateTitle(value: String) {
        draftState.update { it.copy(title = value.take(100)) }
    }

    fun updateDescription(value: String) {
        draftState.update { it.copy(description = value.take(5000)) }
    }

    fun updateTags(value: String) {
        draftState.update { it.copy(tagsCsv = value) }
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

    fun toggleChannelEnabled(slotIndex: Int, enabled: Boolean) {
        viewModelScope.launch {
            repository.setChannelEnabled(slotIndex, enabled)
        }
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

    fun setConnectError(message: String) {
        draftState.update {
            it.copy(
                isVerifyingConnection = false,
                connectError = message
            )
        }
    }

    fun setVerifyingConnection(verifying: Boolean) {
        draftState.update {
            it.copy(isVerifyingConnection = verifying, connectError = if (verifying) null else it.connectError)
        }
    }

    fun linkChannelWithToken(
        slotIndex: Int,
        accountEmail: String,
        accessToken: String,
        connectionMethod: String
    ) {
        val text = StudioText(uiState.value.language)
        if (accessToken.isBlank()) {
            setConnectError("Access token cannot be empty.")
            return
        }
        viewModelScope.launch {
            draftState.update { it.copy(isVerifyingConnection = true, connectError = null) }
            val result = repository.linkChannelWithToken(
                slotIndex = slotIndex,
                accountEmail = accountEmail,
                accessToken = accessToken,
                connectionMethod = connectionMethod
            )
            result.fold(
                onSuccess = { linked ->
                    draftState.update {
                        it.copy(
                            isVerifyingConnection = false,
                            connectingSlot = null,
                            connectError = null,
                            snackbarMessage = text.msgChannelLinked(linked.title)
                        )
                    }
                },
                onFailure = { err ->
                    draftState.update {
                        it.copy(
                            isVerifyingConnection = false,
                            connectError = err.message ?: "Unable to verify YouTube channel."
                        )
                    }
                }
            )
        }
    }

    fun removeChannel(slotIndex: Int) {
        viewModelScope.launch {
            repository.removeChannel(slotIndex)
        }
    }

    fun startBroadcastUpload(onNavigateToQueue: () -> Unit) {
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

        val effectivePrivacy = if (isScheduled) "private" else state.privacyStatus
        val publishAtEpochMs = if (isScheduled) scheduledAt else null

        viewModelScope.launch {
            draftState.update { it.copy(isStagingUpload = true) }
            val res = repository.startMultiChannelUpload(
                videoMeta = video,
                title = state.title,
                description = state.description,
                tagsCsv = state.tagsCsv,
                privacyStatus = effectivePrivacy,
                categoryId = state.categoryId,
                madeForKids = state.madeForKids,
                targetSlotIndices = targetSlots,
                publishAtEpochMs = publishAtEpochMs
            )
            res.fold(
                onSuccess = {
                    draftState.update {
                        it.copy(
                            isStagingUpload = false,
                            selectedVideo = null,
                            videoPreviewBitmap = null,
                            title = "",
                            description = "",
                            tagsCsv = "",
                            scheduledAtEpochMs = null,
                            privacyStatus = if (isScheduled) "private" else it.privacyStatus,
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
}
