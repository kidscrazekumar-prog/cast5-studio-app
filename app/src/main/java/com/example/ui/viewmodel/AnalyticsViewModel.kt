package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appContainer
import com.example.data.local.AppLanguage
import com.example.data.local.PreferencesManager
import com.example.data.repository.StudioRepository
import com.example.ui.model.StudioText
import com.example.util.AnalyticsCalculator
import com.example.util.AnalyticsTimeframe
import com.example.util.NetworkErrorHelper
import com.example.util.StudioAnalyticsSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class AnalyticsUiState(
    val language: AppLanguage = AppLanguage.HINDI,
    val timeframe: AnalyticsTimeframe = AnalyticsTimeframe.ALL_TIME,
    val snapshot: StudioAnalyticsSnapshot = StudioAnalyticsSnapshot(),
    val isRefreshing: Boolean = false,
    val snackbarMessage: String? = null
)

private data class AnalyticsInteractionState(
    val timeframe: AnalyticsTimeframe = AnalyticsTimeframe.ALL_TIME,
    val isRefreshing: Boolean = false,
    val snackbarMessage: String? = null
)

class AnalyticsViewModel @JvmOverloads constructor(
    application: Application,
    private val studioRepository: StudioRepository = application.appContainer().studioRepository,
    private val preferencesManager: PreferencesManager = application.appContainer().preferencesManager
) : AndroidViewModel(application) {

    private val interactionState = MutableStateFlow(AnalyticsInteractionState())

    val uiState: StateFlow<AnalyticsUiState> = combine(
        preferencesManager.languageFlow.distinctUntilChanged(),
        studioRepository.channelsFlow.distinctUntilChanged(),
        studioRepository.batchesFlow.distinctUntilChanged(),
        interactionState
    ) { language, channels, batches, interaction ->
        val snapshot = AnalyticsCalculator.buildSnapshot(
            channels = channels,
            batches = batches,
            timeframe = interaction.timeframe
        )
        AnalyticsUiState(
            language = language,
            timeframe = interaction.timeframe,
            snapshot = snapshot,
            isRefreshing = interaction.isRefreshing,
            snackbarMessage = interaction.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AnalyticsUiState()
    )

    fun selectTimeframe(timeframe: AnalyticsTimeframe) {
        interactionState.update { it.copy(timeframe = timeframe) }
    }

    fun refreshAnalytics() {
        val state = uiState.value
        val lang = state.language
        val text = StudioText(lang)
        if (state.isRefreshing) return
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            interactionState.update {
                it.copy(snackbarMessage = NetworkErrorHelper.offlineMessage(lang))
            }
            return
        }
        viewModelScope.launch {
            interactionState.update { it.copy(isRefreshing = true) }
            studioRepository.refreshAllChannelsMetadata().fold(
                onSuccess = { count ->
                    interactionState.update {
                        it.copy(
                            isRefreshing = false,
                            snackbarMessage = text.dashboardSyncedToast(count)
                        )
                    }
                },
                onFailure = { err ->
                    interactionState.update {
                        it.copy(
                            isRefreshing = false,
                            snackbarMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
    }

    fun clearSnackbar() {
        interactionState.update { it.copy(snackbarMessage = null) }
    }
}
