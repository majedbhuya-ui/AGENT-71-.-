package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameMode
import com.example.data.MatchRoom
import com.example.data.MultiplayerRepository
import com.example.data.RoomPlayerState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MultiplayerViewModel(
    val repository: MultiplayerRepository,
    val currentUserId: String
) : ViewModel() {

    val isVerifiedAdmin: Boolean
        get() = repository.isVerifiedAdmin()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val publicRooms: StateFlow<List<MatchRoom>> = repository.observePublicRooms(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            _statusMessage.value = friendlyError(e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myRooms: StateFlow<List<MatchRoom>> = repository.observeMyRooms(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            _statusMessage.value = friendlyError(e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAllRooms: StateFlow<List<MatchRoom>> = repository.observeAllRoomsForAdmin(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoom: StateFlow<MatchRoom?> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(null)
            else repository.observeRoom(roomId, currentUserId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _statusMessage.value = friendlyError(e)
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeRoomPlayers: StateFlow<List<RoomPlayerState>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomPlayers(roomId, currentUserId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _statusMessage.value = friendlyError(e)
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun selectRoom(roomId: String) {
        _activeRoomId.value = roomId
    }

    fun clearActiveRoom() {
        _activeRoomId.value = null
    }

    fun createRoom(
        profile: UserProfile,
        mode: GameMode,
        privateRoom: Boolean,
        fillBots: Boolean,
        maxPlayers: Int
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createRoom(profile, mode, privateRoom, fillBots, maxPlayers)
                .onSuccess { code -> _activeRoomId.value = code }
                .onFailure { _statusMessage.value = friendlyError(it) }
            _isBusy.value = false
        }
    }

    fun joinRoomByCode(code: String, profile: UserProfile) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinRoomByCode(code, profile)
                .onSuccess { joinedCode -> _activeRoomId.value = joinedCode }
                .onFailure { _statusMessage.value = friendlyError(it) }
            _isBusy.value = false
        }
    }

    fun setReady(ready: Boolean) {
        val roomId = _activeRoomId.value ?: return
        viewModelScope.launch {
            repository.setReady(roomId, ready)
                .onFailure { _statusMessage.value = friendlyError(it) }
        }
    }

    fun updateOptions(mode: GameMode, fillBots: Boolean, privateRoom: Boolean) {
        val roomId = _activeRoomId.value ?: return
        viewModelScope.launch {
            repository.updateRoomOptions(roomId, mode, fillBots, privateRoom)
                .onFailure { _statusMessage.value = friendlyError(it) }
        }
    }

    fun startMatch() {
        val roomId = _activeRoomId.value ?: return
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.startRoomMatch(roomId)
                .onFailure { _statusMessage.value = friendlyError(it) }
            _isBusy.value = false
        }
    }

    fun leaveActiveRoom() {
        val roomId = _activeRoomId.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.leaveRoom(roomId)
                .onSuccess { _activeRoomId.value = null }
                .onFailure { _statusMessage.value = friendlyError(it) }
            _isBusy.value = false
        }
    }

    fun deleteRoomAsAdmin(roomId: String) {
        viewModelScope.launch {
            repository.deleteRoomAsAdmin(roomId)
                .onSuccess {
                    if (_activeRoomId.value == roomId) _activeRoomId.value = null
                    _statusMessage.value = "Room $roomId deleted"
                }
                .onFailure { _statusMessage.value = friendlyError(it) }
        }
    }

    private fun friendlyError(error: Throwable): String {
        val fs = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fs?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied for this room action."
            FirebaseFirestoreException.Code.NOT_FOUND -> "Room not found."
            FirebaseFirestoreException.Code.UNAVAILABLE -> "Network unavailable. Check connection."
            else -> error.message?.take(80) ?: "Unable to sync room right now."
        }
    }
}
