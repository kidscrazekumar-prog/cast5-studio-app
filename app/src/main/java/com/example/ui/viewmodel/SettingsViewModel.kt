package com.example.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appContainer
import com.example.data.local.AppLanguage
import com.example.data.local.PreferencesManager
import com.example.data.remote.SupportTicket
import com.example.data.remote.UserFirebaseRepository
import com.example.data.repository.StudioRepository
import com.example.util.NetworkErrorHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SupportTicketsUiState {
    data object Loading : SupportTicketsUiState
    data class Success(val tickets: List<SupportTicket>) : SupportTicketsUiState
    data class Error(val message: String) : SupportTicketsUiState
}

@Immutable
data class SettingsUiState(
    val language: AppLanguage = AppLanguage.HINDI,
    val userId: String = "",
    val userEmail: String = "",
    val userDisplayName: String = "",
    val supportCategory: String = "general",
    val supportSubject: String = "",
    val supportMessage: String = "",
    val supportEmail: String = "",
    val isSubmittingSupport: Boolean = false,
    val supportStatusMessage: String? = null,
    val supportErrorMessage: String? = null,
    val ticketsState: SupportTicketsUiState = SupportTicketsUiState.Loading,
    val isSubmittingReport: Boolean = false,
    val reportErrorMessage: String? = null,
    val isDeletingAccount: Boolean = false,
    val deleteAccountError: String? = null,
    val snackbarMessage: String? = null,
    val kaizenContributorNames: List<String> = emptyList(),
    val kaizenShippedCount: Int = 0,
    val wifiOnlyUpload: Boolean = false,
    val defaultPrivacy: String = "private",
    val darkMode: Boolean = true
)

private data class SettingsInteractionState(
    val supportCategory: String = "general",
    val supportSubject: String = "",
    val supportMessage: String = "",
    val supportEmail: String = "",
    val isSubmittingSupport: Boolean = false,
    val supportStatusMessage: String? = null,
    val supportErrorMessage: String? = null,
    val isSubmittingReport: Boolean = false,
    val reportErrorMessage: String? = null,
    val isDeletingAccount: Boolean = false,
    val deleteAccountError: String? = null,
    val snackbarMessage: String? = null
)

class SettingsViewModel(
    application: Application,
    private val userId: String,
    private val userFirebaseRepository: UserFirebaseRepository = application.appContainer().userFirebaseRepository,
    private val studioRepository: StudioRepository = application.appContainer().studioRepository,
    private val preferencesManager: PreferencesManager = application.appContainer().preferencesManager
) : AndroidViewModel(application) {

    private val currentUser = Firebase.auth.currentUser
    private val interaction = MutableStateFlow(
        SettingsInteractionState(
            supportEmail = currentUser?.email.orEmpty()
        )
    )

    private sealed interface TicketsLoadResult {
        data object Loading : TicketsLoadResult
        data class Loaded(val tickets: List<SupportTicket>) : TicketsLoadResult
        data class Failed(val error: Throwable) : TicketsLoadResult
    }

    private val ticketsFlow: StateFlow<TicketsLoadResult> =
        userFirebaseRepository.observeSupportTickets(userId)
            .map<List<SupportTicket>, TicketsLoadResult> { TicketsLoadResult.Loaded(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(TicketsLoadResult.Failed(firestoreError ?: error))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = TicketsLoadResult.Loading
            )

    private val kaizenSummaryFlow: StateFlow<Pair<List<String>, Int>> =
        userFirebaseRepository.observeCommunityReviews()
            .map { reviews ->
                val names = reviews
                    .sortedByDescending { it.status == "implemented" }
                    .map { it.reviewerName.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                val shipped = reviews.count { it.status == "implemented" }
                names to shipped
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList<String>() to 0)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList<String>() to 0
            )

    private data class SettingsPreferencesSnapshot(
        val language: AppLanguage,
        val wifiOnly: Boolean,
        val defaultPrivacy: String,
        val darkMode: Boolean
    )

    private val preferencesGroupFlow = combine(
        preferencesManager.languageFlow,
        preferencesManager.wifiOnlyUploadFlow,
        preferencesManager.defaultPrivacyFlow,
        preferencesManager.darkModeFlow
    ) { language, wifiOnly, defaultPrivacy, darkMode ->
        SettingsPreferencesSnapshot(
            language = language,
            wifiOnly = wifiOnly,
            defaultPrivacy = defaultPrivacy,
            darkMode = darkMode
        )
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesGroupFlow,
        ticketsFlow,
        kaizenSummaryFlow,
        interaction
    ) { prefs, ticketsResult, kaizenSummary, draft ->
        val language = prefs.language
        val ticketsState = when (ticketsResult) {
            TicketsLoadResult.Loading -> SupportTicketsUiState.Loading
            is TicketsLoadResult.Loaded -> SupportTicketsUiState.Success(ticketsResult.tickets)
            is TicketsLoadResult.Failed -> SupportTicketsUiState.Error(
                NetworkErrorHelper.toFriendlyErrorMessage(ticketsResult.error, language)
            )
        }
        SettingsUiState(
            language = language,
            userId = userId,
            userEmail = currentUser?.email.orEmpty(),
            userDisplayName = currentUser?.displayName.orEmpty(),
            supportCategory = draft.supportCategory,
            supportSubject = draft.supportSubject,
            supportMessage = draft.supportMessage,
            supportEmail = draft.supportEmail,
            isSubmittingSupport = draft.isSubmittingSupport,
            supportStatusMessage = draft.supportStatusMessage,
            supportErrorMessage = draft.supportErrorMessage,
            ticketsState = ticketsState,
            isSubmittingReport = draft.isSubmittingReport,
            reportErrorMessage = draft.reportErrorMessage,
            isDeletingAccount = draft.isDeletingAccount,
            deleteAccountError = draft.deleteAccountError,
            snackbarMessage = draft.snackbarMessage,
            kaizenContributorNames = kaizenSummary.first,
            kaizenShippedCount = kaizenSummary.second,
            wifiOnlyUpload = prefs.wifiOnly,
            defaultPrivacy = prefs.defaultPrivacy,
            darkMode = prefs.darkMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SettingsUiState(
            userId = userId,
            userEmail = currentUser?.email.orEmpty(),
            userDisplayName = currentUser?.displayName.orEmpty(),
            supportEmail = currentUser?.email.orEmpty()
        )
    )

    fun toggleWifiOnlyUpload(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setWifiOnlyUpload(enabled)
        }
    }

    fun updateDefaultPrivacy(privacy: String) {
        viewModelScope.launch {
            preferencesManager.setDefaultPrivacy(privacy)
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(enabled)
        }
    }

    init {
        viewModelScope.launch {
            if (NetworkErrorHelper.isInternetAvailable(getApplication())) {
                userFirebaseRepository.ensureUserProfile()
            }
        }
    }

    fun updateSupportCategory(category: String) {
        interaction.update { it.copy(supportCategory = category, supportErrorMessage = null) }
    }

    fun updateSupportSubject(subject: String) {
        interaction.update {
            it.copy(
                supportSubject = subject.take(120),
                supportErrorMessage = null,
                supportStatusMessage = null
            )
        }
    }

    fun updateSupportMessage(message: String) {
        interaction.update {
            it.copy(
                supportMessage = message.take(2000),
                supportErrorMessage = null,
                supportStatusMessage = null
            )
        }
    }

    fun updateSupportEmail(email: String) {
        interaction.update { it.copy(supportEmail = email.take(200), supportErrorMessage = null) }
    }

    fun submitSupportTicket() {
        val state = uiState.value
        val lang = state.language
        val hi = lang == AppLanguage.HINDI

        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            interaction.update {
                it.copy(supportErrorMessage = NetworkErrorHelper.offlineMessage(lang))
            }
            return
        }

        val cleanSubject = state.supportSubject.trim()
        val cleanMessage = state.supportMessage.trim()
        val cleanEmail = state.supportEmail.trim()

        if (cleanSubject.length < 3) {
            interaction.update {
                it.copy(
                    supportErrorMessage = if (hi) {
                        "कृपया कम से कम 3 अक्षरों का विषय लिखें।"
                    } else {
                        "Please enter a subject of at least 3 characters."
                    }
                )
            }
            return
        }
        if (cleanMessage.length < 10) {
            interaction.update {
                it.copy(
                    supportErrorMessage = if (hi) {
                        "कृपया अपनी समस्या कम से कम 10 अक्षरों में लिखें।"
                    } else {
                        "Please describe your issue in at least 10 characters."
                    }
                )
            }
            return
        }
        if (cleanEmail.length < 3 || !cleanEmail.contains("@")) {
            interaction.update {
                it.copy(
                    supportErrorMessage = if (hi) {
                        "कृपया सही संपर्क ईमेल दर्ज करें।"
                    } else {
                        "Please enter a valid contact email."
                    }
                )
            }
            return
        }

        viewModelScope.launch {
            interaction.update {
                it.copy(
                    isSubmittingSupport = true,
                    supportErrorMessage = null,
                    supportStatusMessage = null
                )
            }
            val result = userFirebaseRepository.submitSupportTicket(
                category = state.supportCategory,
                subject = cleanSubject,
                message = cleanMessage,
                contactEmail = cleanEmail
            )
            result.fold(
                onSuccess = {
                    val okMsg = if (hi) {
                        "आपका सपोर्ट संदेश सफलतापूर्वक सहेजा गया है।"
                    } else {
                        "Your support message has been saved to Firebase."
                    }
                    interaction.update {
                        it.copy(
                            isSubmittingSupport = false,
                            supportSubject = "",
                            supportMessage = "",
                            supportStatusMessage = okMsg,
                            snackbarMessage = okMsg
                        )
                    }
                },
                onFailure = { err ->
                    interaction.update {
                        it.copy(
                            isSubmittingSupport = false,
                            supportErrorMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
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
            interaction.update {
                it.copy(reportErrorMessage = NetworkErrorHelper.offlineMessage(lang))
            }
            return
        }

        viewModelScope.launch {
            interaction.update { it.copy(isSubmittingReport = true, reportErrorMessage = null) }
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
                    interaction.update {
                        it.copy(
                            isSubmittingReport = false,
                            reportErrorMessage = null,
                            snackbarMessage = msg
                        )
                    }
                    onReported()
                },
                onFailure = { err ->
                    interaction.update {
                        it.copy(
                            isSubmittingReport = false,
                            reportErrorMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
    }

    fun clearReportError() {
        interaction.update { it.copy(reportErrorMessage = null) }
    }

    fun deleteAccount(
        activity: Activity?,
        credentialManager: CredentialManager,
        onDeleted: () -> Unit
    ) {
        val lang = uiState.value.language
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            interaction.update {
                it.copy(deleteAccountError = NetworkErrorHelper.offlineMessage(lang))
            }
            return
        }
        if (interaction.value.isDeletingAccount) return

        viewModelScope.launch {
            interaction.update { it.copy(isDeletingAccount = true, deleteAccountError = null) }

            if (userFirebaseRepository.needsRecentReauthentication() && activity != null) {
                val reauthRes = userFirebaseRepository.reauthenticateWithGoogle(activity, credentialManager)
                if (reauthRes.isFailure) {
                    val err = reauthRes.exceptionOrNull() ?: IllegalStateException("Re-authentication failed.")
                    interaction.update {
                        it.copy(
                            isDeletingAccount = false,
                            deleteAccountError = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                    return@launch
                }
            }

            var deleteRes = userFirebaseRepository.deleteAccountAndFirebaseData(
                credentialManager = credentialManager,
                clearLocalData = { studioRepository.clearAllLocalUserData() }
            )

            val err = deleteRes.exceptionOrNull()
            if (err is FirebaseAuthRecentLoginRequiredException && activity != null) {
                Log.w("SettingsViewModel", "Recent login required for deleteAccount; requesting Google re-auth")
                val reauth = userFirebaseRepository.reauthenticateWithGoogle(activity, credentialManager)
                if (reauth.isSuccess) {
                    deleteRes = userFirebaseRepository.deleteAccountAndFirebaseData(
                        credentialManager = credentialManager,
                        clearLocalData = { studioRepository.clearAllLocalUserData() }
                    )
                } else {
                    deleteRes = Result.failure(reauth.exceptionOrNull() ?: err)
                }
            }

            deleteRes.fold(
                onSuccess = {
                    interaction.update { it.copy(isDeletingAccount = false, deleteAccountError = null) }
                    onDeleted()
                },
                onFailure = { failure ->
                    interaction.update {
                        it.copy(
                            isDeletingAccount = false,
                            deleteAccountError = NetworkErrorHelper.toFriendlyErrorMessage(failure, lang)
                        )
                    }
                }
            )
        }
    }

    fun clearDeleteError() {
        interaction.update { it.copy(deleteAccountError = null) }
    }

    fun clearSnackbar() {
        interaction.update { it.copy(snackbarMessage = null) }
    }
}
