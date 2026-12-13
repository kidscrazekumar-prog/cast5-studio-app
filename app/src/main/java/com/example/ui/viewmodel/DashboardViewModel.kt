package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appContainer
import com.example.data.local.AppLanguage
import com.example.data.local.ChannelEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.UploadBatchWithTasks
import com.example.data.local.UploadTaskStatus
import com.example.data.remote.KaizenReview
import com.example.data.remote.UserFirebaseRepository
import com.example.data.repository.StudioRepository
import com.example.ui.model.StudioText
import com.example.ui.util.ReviewImageHelper
import com.example.util.NetworkErrorHelper
import com.example.util.UploadMetadataBuilder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class ReviewBoardFilter {
    TOP_VOTED,
    NEWEST,
    MY_REVIEWS
}

@Immutable
data class ReviewBoardItem(
    val review: KaizenReview,
    val isSharedCommunity: Boolean,
    val isOwnReview: Boolean,
    val isUpvotedByMe: Boolean
)

sealed interface KaizenListUiState {
    data object Loading : KaizenListUiState
    data class Success(val reviews: List<ReviewBoardItem>) : KaizenListUiState
    data class Error(val message: String) : KaizenListUiState
}

@Immutable
data class StudioDashboardMetrics(
    val linkedChannelCount: Int = 0,
    val activeChannelCount: Int = 0,
    val totalViews: Long = 0L,
    val totalSubscribers: Long = 0L,
    val totalChannelVideos: Long = 0L,
    val completedTasks: Int = 0,
    val activeTasks: Int = 0,
    val failedTasks: Int = 0,
    val successRatePercent: Int? = null,
    val shortsCount: Int = 0,
    val scheduledBatchesCount: Int = 0,
    val dailyQuotaUsedUnits: Int = 0,
    val dailyQuotaLimitUnits: Int = UploadMetadataBuilder.DAILY_YOUTUBE_QUOTA_LIMIT
)

@Immutable
data class DashboardUiState(
    val language: AppLanguage = AppLanguage.HINDI,
    val channels: List<ChannelEntity> = emptyList(),
    val recentBatches: List<UploadBatchWithTasks> = emptyList(),
    val metrics: StudioDashboardMetrics = StudioDashboardMetrics(),
    val isRefreshing: Boolean = false,
    val kaizenState: KaizenListUiState = KaizenListUiState.Loading,
    val reviewFilter: ReviewBoardFilter = ReviewBoardFilter.TOP_VOTED,
    val upvotingReviewId: String? = null,
    val contributorNames: List<String> = emptyList(),
    val shippedCount: Int = 0,
    val kaizenFormName: String = "",
    val kaizenFormPillar: String = "ui_ux",
    val kaizenFormIssue: String = "",
    val kaizenFormProposal: String = "",
    val kaizenFormBenefit: String = "",
    val kaizenFormImageBase64: String = "",
    val isEncodingReviewImage: Boolean = false,
    val isSubmittingKaizen: Boolean = false,
    val kaizenFormError: String? = null,
    val snackbarMessage: String? = null
)

private data class KaizenDraftState(
    val reviewerName: String = "",
    val pillar: String = "ui_ux",
    val currentIssue: String = "",
    val proposedImprovement: String = "",
    val expectedBenefit: String = "",
    val imageBase64: String = "",
    val reviewFilter: ReviewBoardFilter = ReviewBoardFilter.TOP_VOTED,
    val upvotingReviewId: String? = null,
    val isEncodingImage: Boolean = false,
    val isSubmitting: Boolean = false,
    val isRefreshing: Boolean = false,
    val formError: String? = null,
    val snackbarMessage: String? = null
)

class DashboardViewModel(
    application: Application,
    private val userId: String,
    private val userFirebaseRepository: UserFirebaseRepository = application.appContainer().userFirebaseRepository,
    private val studioRepository: StudioRepository = application.appContainer().studioRepository,
    private val preferencesManager: PreferencesManager = application.appContainer().preferencesManager
) : AndroidViewModel(application) {

    private val initialUserName = Firebase.auth.currentUser?.displayName.orEmpty().take(60)
    private val draftState = MutableStateFlow(
        KaizenDraftState(reviewerName = initialUserName)
    )

    private sealed interface ReviewsLoadResult {
        data object Loading : ReviewsLoadResult
        data class Loaded(val items: List<ReviewBoardItem>) : ReviewsLoadResult
        data class Failed(val error: Throwable) : ReviewsLoadResult
    }

    private val communityReviewsFlow: StateFlow<ReviewsLoadResult> = combine(
        userFirebaseRepository.observeCommunityReviews()
            .map<List<KaizenReview>, Result<List<KaizenReview>>> { Result.success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(Result.failure(firestoreError ?: error))
            },
        userFirebaseRepository.observeKaizenReviews(userId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            },
        userFirebaseRepository.observeUserUpvotedReviewIds(userId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptySet())
            }
    ) { communityResult, legacyPersonalReviews, upvotedIds ->
        communityResult.fold(
            onSuccess = { communityReviews ->
                val communityIds = communityReviews.map { it.id }.toSet()
                val sharedItems = communityReviews.map { review ->
                    ReviewBoardItem(
                        review = review,
                        isSharedCommunity = true,
                        isOwnReview = review.userId == userId,
                        isUpvotedByMe = review.id in upvotedIds
                    )
                }
                val legacyItems = legacyPersonalReviews
                    .filter { it.id !in communityIds }
                    .map { review ->
                        ReviewBoardItem(
                            review = review,
                            isSharedCommunity = false,
                            isOwnReview = true,
                            isUpvotedByMe = false
                        )
                    }
                ReviewsLoadResult.Loaded(sharedItems + legacyItems)
            },
            onFailure = { err ->
                ReviewsLoadResult.Failed(err)
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ReviewsLoadResult.Loading
    )

    val uiState: StateFlow<DashboardUiState> = combine(
        preferencesManager.languageFlow.distinctUntilChanged(),
        studioRepository.channelsFlow.distinctUntilChanged(),
        studioRepository.batchesFlow.distinctUntilChanged(),
        communityReviewsFlow,
        draftState
    ) { language, channels, batches, reviewsResult, draft ->
        val allTasks = batches.flatMap { it.tasks }
        val completed = allTasks.count { it.status == UploadTaskStatus.COMPLETED.name }
        val failed = allTasks.count { it.status == UploadTaskStatus.FAILED.name }
        val active = allTasks.count {
            it.status == UploadTaskStatus.QUEUED.name ||
                it.status == UploadTaskStatus.INITIALIZING.name ||
                it.status == UploadTaskStatus.UPLOADING.name
        }
        val finished = completed + failed
        val rate = if (finished > 0) (completed * 100) / finished else null

        val now = System.currentTimeMillis()
        val todayMidnightMs = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val todayTasks = batches
            .filter { it.batch.createdAt >= todayMidnightMs }
            .flatMap { it.tasks }
        val todayUploadCount = todayTasks.count {
            it.status != UploadTaskStatus.CANCELLED.name
        }
        val todayThumbsApplied = todayTasks.count {
            it.thumbnailStatus == com.example.data.local.ThumbnailUploadStatus.APPLIED.name
        }
        val quotaUsed = UploadMetadataBuilder.computeDailyQuotaUnits(
            videoUploadsCount = todayUploadCount,
            thumbnailUploadsCount = todayThumbsApplied
        )

        val shortsCount = batches.count { it.batch.isShort }
        val scheduledBatchesCount = batches.count { batchWithTasks ->
            val publishAt = batchWithTasks.batch.publishAtEpochMs
            publishAt != null && publishAt > now
        }

        val metrics = StudioDashboardMetrics(
            linkedChannelCount = channels.size,
            activeChannelCount = channels.count { it.isEnabledForUpload },
            totalViews = channels.sumOf { it.viewCount.toLongOrNull() ?: 0L },
            totalSubscribers = channels.sumOf { it.subscriberCount.toLongOrNull() ?: 0L },
            totalChannelVideos = channels.sumOf { it.videoCount.toLongOrNull() ?: 0L },
            completedTasks = completed,
            activeTasks = active,
            failedTasks = failed,
            successRatePercent = rate,
            shortsCount = shortsCount,
            scheduledBatchesCount = scheduledBatchesCount,
            dailyQuotaUsedUnits = quotaUsed
        )

        val allItems = (reviewsResult as? ReviewsLoadResult.Loaded)?.items.orEmpty()
        val filteredAndSorted = when (draft.reviewFilter) {
            ReviewBoardFilter.TOP_VOTED -> allItems.sortedWith(
                compareByDescending<ReviewBoardItem> { it.review.upvoteCount }
                    .thenByDescending { it.review.createdAt?.seconds ?: 0L }
            )
            ReviewBoardFilter.NEWEST -> allItems.sortedByDescending {
                it.review.createdAt?.seconds ?: 0L
            }
            ReviewBoardFilter.MY_REVIEWS -> allItems
                .filter { it.isOwnReview }
                .sortedByDescending { it.review.createdAt?.seconds ?: 0L }
        }

        val kaizenUi = when (reviewsResult) {
            ReviewsLoadResult.Loading -> KaizenListUiState.Loading
            is ReviewsLoadResult.Loaded -> KaizenListUiState.Success(filteredAndSorted)
            is ReviewsLoadResult.Failed -> KaizenListUiState.Error(
                NetworkErrorHelper.toFriendlyErrorMessage(reviewsResult.error, language)
            )
        }

        val orderedNames = allItems
            .map { it.review }
            .sortedWith(
                compareByDescending<KaizenReview> { it.status == "implemented" }
                    .thenByDescending { it.upvoteCount }
            )
            .map { it.reviewerName.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        DashboardUiState(
            language = language,
            channels = channels,
            recentBatches = batches.take(4),
            metrics = metrics,
            isRefreshing = draft.isRefreshing,
            kaizenState = kaizenUi,
            reviewFilter = draft.reviewFilter,
            upvotingReviewId = draft.upvotingReviewId,
            contributorNames = orderedNames,
            shippedCount = allItems.count { it.review.status == "implemented" },
            kaizenFormName = draft.reviewerName,
            kaizenFormPillar = draft.pillar,
            kaizenFormIssue = draft.currentIssue,
            kaizenFormProposal = draft.proposedImprovement,
            kaizenFormBenefit = draft.expectedBenefit,
            kaizenFormImageBase64 = draft.imageBase64,
            isEncodingReviewImage = draft.isEncodingImage,
            isSubmittingKaizen = draft.isSubmitting,
            kaizenFormError = draft.formError,
            snackbarMessage = draft.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState(kaizenFormName = initialUserName)
    )

    fun refreshDashboard() {
        val state = uiState.value
        val lang = state.language
        val text = StudioText(lang)
        if (state.isRefreshing) return
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draftState.update { it.copy(snackbarMessage = NetworkErrorHelper.offlineMessage(lang)) }
            return
        }
        viewModelScope.launch {
            draftState.update { it.copy(isRefreshing = true) }
            val result = studioRepository.refreshAllChannelsMetadata()
            result.fold(
                onSuccess = { count ->
                    draftState.update {
                        it.copy(
                            isRefreshing = false,
                            snackbarMessage = text.dashboardSyncedToast(count)
                        )
                    }
                },
                onFailure = { err ->
                    draftState.update {
                        it.copy(
                            isRefreshing = false,
                            snackbarMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
    }

    fun selectReviewFilter(filter: ReviewBoardFilter) {
        draftState.update { it.copy(reviewFilter = filter) }
    }

    fun toggleReviewUpvote(item: ReviewBoardItem) {
        if (!item.isSharedCommunity || item.review.id.isBlank()) return
        if (draftState.value.upvotingReviewId != null) return
        val lang = uiState.value.language
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draftState.update { it.copy(snackbarMessage = NetworkErrorHelper.offlineMessage(lang)) }
            return
        }
        viewModelScope.launch {
            draftState.update { it.copy(upvotingReviewId = item.review.id) }
            userFirebaseRepository.toggleCommunityReviewUpvote(
                reviewId = item.review.id,
                currentlyUpvoted = item.isUpvotedByMe
            ).onFailure { err ->
                draftState.update {
                    it.copy(snackbarMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang))
                }
            }
            draftState.update { it.copy(upvotingReviewId = null) }
        }
    }

    fun updateReviewerName(value: String) {
        draftState.update { it.copy(reviewerName = value.take(60), formError = null) }
    }

    fun updatePillar(value: String) {
        draftState.update { it.copy(pillar = value, formError = null) }
    }

    fun updateCurrentIssue(value: String) {
        draftState.update { it.copy(currentIssue = value.take(300), formError = null) }
    }

    fun updateProposedImprovement(value: String) {
        draftState.update { it.copy(proposedImprovement = value.take(600), formError = null) }
    }

    fun updateExpectedBenefit(value: String) {
        draftState.update { it.copy(expectedBenefit = value.take(200), formError = null) }
    }

    fun attachReviewImage(uri: Uri) {
        val text = StudioText(uiState.value.language)
        viewModelScope.launch {
            draftState.update { it.copy(isEncodingImage = true, formError = null) }
            ReviewImageHelper.encodeUriToBase64(getApplication(), uri).fold(
                onSuccess = { encoded ->
                    draftState.update {
                        it.copy(
                            imageBase64 = encoded,
                            isEncodingImage = false,
                            formError = null
                        )
                    }
                },
                onFailure = {
                    draftState.update {
                        it.copy(
                            isEncodingImage = false,
                            formError = text.reviewImageInvalidError
                        )
                    }
                }
            )
        }
    }

    fun clearReviewImage() {
        draftState.update { it.copy(imageBase64 = "", formError = null) }
    }

    fun clearFormError() {
        draftState.update { it.copy(formError = null) }
    }

    fun clearSnackbar() {
        draftState.update { it.copy(snackbarMessage = null) }
    }

    fun submitKaizenReview(onSubmitted: () -> Unit) {
        val state = uiState.value
        val lang = state.language
        val hi = lang == AppLanguage.HINDI
        val text = StudioText(lang)

        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draftState.update { it.copy(formError = NetworkErrorHelper.offlineMessage(lang)) }
            return
        }

        val cleanName = state.kaizenFormName.trim()
        val cleanIssue = state.kaizenFormIssue.trim()
        val cleanProposal = state.kaizenFormProposal.trim()
        val cleanBenefit = state.kaizenFormBenefit.trim()

        if (cleanName.length < 2) {
            draftState.update {
                it.copy(
                    formError = if (hi) "कृपया कम से कम 2 अक्षरों का नाम दर्ज करें।"
                    else "Please enter your name (min 2 characters)."
                )
            }
            return
        }
        if (cleanIssue.length < 3) {
            draftState.update {
                it.copy(
                    formError = if (hi) "कृपया समस्या या सुधार का विषय कम से कम 3 अक्षरों में लिखें।"
                    else "Please describe what needs improvement (min 3 characters)."
                )
            }
            return
        }
        if (cleanProposal.length < 5) {
            draftState.update {
                it.copy(
                    formError = if (hi) "कृपया अपना रिव्यू और सुझाव कम से कम 5 अक्षरों में लिखें।"
                    else "Please write your review suggestion (min 5 characters)."
                )
            }
            return
        }

        viewModelScope.launch {
            draftState.update { it.copy(isSubmitting = true, formError = null) }
            val result = userFirebaseRepository.submitKaizenReview(
                reviewerName = cleanName,
                pillar = state.kaizenFormPillar,
                currentIssue = cleanIssue,
                proposedImprovement = cleanProposal,
                expectedBenefit = cleanBenefit,
                imageBase64 = state.kaizenFormImageBase64
            )
            result.fold(
                onSuccess = {
                    draftState.update {
                        it.copy(
                            isSubmitting = false,
                            currentIssue = "",
                            proposedImprovement = "",
                            expectedBenefit = "",
                            imageBase64 = "",
                            formError = null,
                            snackbarMessage = text.kaizenSubmittedToast
                        )
                    }
                    onSubmitted()
                },
                onFailure = { err ->
                    draftState.update {
                        it.copy(
                            isSubmitting = false,
                            formError = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
    }

    fun markKaizenImplemented(reviewId: String, updateVersion: String, isSharedCommunity: Boolean) {
        val lang = uiState.value.language
        val text = StudioText(lang)
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draftState.update { it.copy(snackbarMessage = NetworkErrorHelper.offlineMessage(lang)) }
            return
        }
        viewModelScope.launch {
            userFirebaseRepository.markKaizenImplemented(reviewId, updateVersion, isSharedCommunity).fold(
                onSuccess = {
                    draftState.update { it.copy(snackbarMessage = text.kaizenShippedToast) }
                },
                onFailure = { err ->
                    draftState.update {
                        it.copy(snackbarMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang))
                    }
                }
            )
        }
    }

    fun deleteKaizenReview(reviewId: String, isSharedCommunity: Boolean) {
        val lang = uiState.value.language
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            draftState.update { it.copy(snackbarMessage = NetworkErrorHelper.offlineMessage(lang)) }
            return
        }
        viewModelScope.launch {
            userFirebaseRepository.deleteKaizenReview(reviewId, isSharedCommunity).onFailure { err ->
                draftState.update {
                    it.copy(snackbarMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang))
                }
            }
        }
    }
}
