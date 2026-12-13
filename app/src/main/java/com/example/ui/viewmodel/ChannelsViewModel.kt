package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appContainer
import com.example.data.local.AppLanguage
import com.example.data.local.PreferencesManager
import com.example.data.model.YouTubeChannel
import com.example.data.network.YouTubeApiException
import com.example.data.repository.ChannelRepository
import com.example.ui.components.PlaylistPickerUiState
import com.example.ui.model.StudioText
import com.example.util.NetworkErrorHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ChannelsUiState(
    val channels: List<YouTubeChannel> = emptyList(),
    val language: AppLanguage = AppLanguage.HINDI,
    val connectingSlot: Int? = null,
    val isVerifyingConnection: Boolean = false,
    val refreshingSlot: Int? = null,
    val connectError: String? = null,
    val statusMessage: String? = null,
    val playlistPicker: PlaylistPickerUiState = PlaylistPickerUiState()
) {
    val activeUploadCount: Int get() = channels.count { it.isEnabledForUpload }
}

private data class ChannelsInteractionState(
    val connectingSlot: Int? = null,
    val isVerifyingConnection: Boolean = false,
    val refreshingSlot: Int? = null,
    val connectError: String? = null,
    val statusMessage: String? = null,
    val playlistPicker: PlaylistPickerUiState = PlaylistPickerUiState()
)

class ChannelsViewModel @JvmOverloads constructor(
    application: Application,
    private val channelRepository: ChannelRepository = application.appContainer().channelRepository,
    private val preferencesManager: PreferencesManager = application.appContainer().preferencesManager
) : AndroidViewModel(application) {

    private val interactionState = MutableStateFlow(ChannelsInteractionState())

    val uiState: StateFlow<ChannelsUiState> = combine(
        channelRepository.connectedChannels,
        preferencesManager.languageFlow,
        interactionState
    ) { channels, language, interaction ->
        ChannelsUiState(
            channels = channels,
            language = language,
            connectingSlot = interaction.connectingSlot,
            isVerifyingConnection = interaction.isVerifyingConnection,
            refreshingSlot = interaction.refreshingSlot,
            connectError = interaction.connectError,
            statusMessage = interaction.statusMessage,
            playlistPicker = interaction.playlistPicker
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ChannelsUiState()
    )

    fun openConnectSlot(slotIndex: Int) {
        interactionState.update {
            it.copy(
                connectingSlot = slotIndex,
                connectError = null,
                isVerifyingConnection = false
            )
        }
    }

    fun closeConnectSlot() {
        interactionState.update {
            it.copy(
                connectingSlot = null,
                connectError = null,
                isVerifyingConnection = false
            )
        }
    }

    fun setVerifyingConnection(verifying: Boolean) {
        interactionState.update {
            it.copy(
                isVerifyingConnection = verifying,
                connectError = if (verifying) null else it.connectError
            )
        }
    }

    fun setConnectError(message: String) {
        interactionState.update {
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
            interactionState.update { it.copy(isVerifyingConnection = true, connectError = null) }
            channelRepository.linkChannelWithToken(
                slotIndex = slotIndex,
                accountEmail = accountEmail,
                accessToken = accessToken,
                connectionMethod = connectionMethod
            ).fold(
                onSuccess = { channel ->
                    interactionState.update {
                        it.copy(
                            isVerifyingConnection = false,
                            connectingSlot = null,
                            connectError = null,
                            statusMessage = text.msgChannelLinked(channel.title)
                        )
                    }
                },
                onFailure = { err ->
                    interactionState.update {
                        it.copy(
                            isVerifyingConnection = false,
                            connectError = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
    }

    fun refreshChannelMetadata(slotIndex: Int) {
        val lang = uiState.value.language
        val text = StudioText(lang)
        if (!NetworkErrorHelper.isInternetAvailable(getApplication())) {
            interactionState.update {
                it.copy(statusMessage = NetworkErrorHelper.offlineMessage(lang))
            }
            return
        }
        viewModelScope.launch {
            interactionState.update { it.copy(refreshingSlot = slotIndex) }
            channelRepository.refreshChannelMetadata(slotIndex).fold(
                onSuccess = { updated ->
                    interactionState.update {
                        it.copy(
                            refreshingSlot = null,
                            statusMessage = text.msgChannelSynced(updated.title)
                        )
                    }
                },
                onFailure = { err ->
                    interactionState.update {
                        it.copy(
                            refreshingSlot = null,
                            statusMessage = NetworkErrorHelper.toFriendlyErrorMessage(err, lang)
                        )
                    }
                }
            )
        }
    }

    fun toggleChannelUpload(slotIndex: Int, enabled: Boolean) {
        viewModelScope.launch {
            channelRepository.setChannelEnabled(slotIndex, enabled)
        }
    }

    fun updateCustomTagSuffix(slotIndex: Int, suffix: String) {
        viewModelScope.launch {
            channelRepository.updateCustomTagSuffix(slotIndex, suffix)
        }
    }

    fun disconnectChannel(slotIndex: Int) {
        viewModelScope.launch {
            channelRepository.disconnectChannel(slotIndex)
        }
    }

    fun openPlaylistPicker(slotIndex: Int) {
        val channel = uiState.value.channels.firstOrNull { it.slotIndex == slotIndex } ?: return
        interactionState.update {
            it.copy(
                playlistPicker = PlaylistPickerUiState(
                    slotIndex = slotIndex,
                    channelTitle = channel.title,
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
            interactionState.update { current ->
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
            interactionState.update { current ->
                current.copy(
                    playlistPicker = current.playlistPicker.copy(
                        isLoading = true,
                        errorMessage = null
                    )
                )
            }
            channelRepository.fetchChannelPlaylists(slotIndex).fold(
                onSuccess = { playlists ->
                    interactionState.update { current ->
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
                    interactionState.update { current ->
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
            channelRepository.updateDefaultPlaylist(slotIndex, playlistId, playlistTitle)
            interactionState.update { current ->
                current.copy(
                    playlistPicker = PlaylistPickerUiState(),
                    statusMessage = if (playlistId.isBlank()) {
                        text.playlistClearedMsg
                    } else {
                        text.playlistSelectedMsg(playlistTitle)
                    }
                )
            }
        }
    }

    fun closePlaylistPicker() {
        interactionState.update { it.copy(playlistPicker = PlaylistPickerUiState()) }
    }

    fun clearStatusMessage() {
        interactionState.update { it.copy(statusMessage = null) }
    }
}
