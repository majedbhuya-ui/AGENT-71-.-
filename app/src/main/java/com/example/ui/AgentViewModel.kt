package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgentSkin
import com.example.data.EmoteDef
import com.example.data.GameMode
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.LeaderboardEntry
import com.example.data.MatchHistoryRecord
import com.example.data.MatchResultPayload
import com.example.data.MissionDef
import com.example.data.OutfitDef
import com.example.data.PlayerRepository
import com.example.data.SettingsRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WeaponSkin
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CloudSyncStatus {
    IDLE, SYNCING, SYNCED, FAILED
}

class AgentViewModel(
    private val repository: PlayerRepository,
    private val settingsRepository: SettingsRepository,
    val currentUserId: String,
    initialDisplayName: String?,
    initialEmail: String?,
    val isVerifiedAdmin: Boolean = false
) : ViewModel() {

    val todayKey: String get() = repository.todayDateKey()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _syncStatus = MutableStateFlow(CloudSyncStatus.IDLE)
    val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = GameSettings()
        )

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Profile stream error", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(currentUserId)
            .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Leaderboard stream error", root)
                emit(UiState.Error(root.message ?: "Failed to load leaderboard"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val historyState: StateFlow<UiState<List<MatchHistoryRecord>>> =
        repository.observeMatchHistory(currentUserId)
            .map<List<MatchHistoryRecord>, UiState<List<MatchHistoryRecord>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "History stream error", root)
                emit(UiState.Error(root.message ?: "Failed to load history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    // Admin-only full player directory stream — NEVER subscribes for non-admins
    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        (if (isVerifiedAdmin) repository.observeAllUsersForAdmin() else flowOf(emptyList()))
            .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Admin users stream error", root)
                emit(UiState.Error(root.message ?: "Failed to load players"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = if (isVerifiedAdmin) UiState.Loading else UiState.Success(emptyList())
            )

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(initialDisplayName, initialEmail)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Profile sync failed" }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            repository.updateDisplayName(newName)
                .onSuccess { _toastMessage.value = "Display name updated! (Next change in 7 days)" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun updateAvatar(base64Thumbnail: String) {
        viewModelScope.launch {
            repository.updateAvatar(base64Thumbnail)
                .onSuccess { _toastMessage.value = "Profile photo updated!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not save photo" }
        }
    }

    fun selectMode(mode: GameMode) {
        viewModelScope.launch {
            repository.updatePreferredMode(mode)
        }
    }

    fun equipSkin(skinId: String) {
        viewModelScope.launch {
            repository.equipSkin(skinId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not equip character" }
        }
    }

    fun equipOutfit(outfitId: String) {
        viewModelScope.launch {
            repository.equipOutfit(outfitId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not equip outfit" }
        }
    }

    fun equipEmote(emoteId: String) {
        viewModelScope.launch {
            repository.equipEmote(emoteId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not equip emote" }
        }
    }

    fun equipWeaponSkin(weaponSkinId: String) {
        viewModelScope.launch {
            repository.equipWeaponSkin(weaponSkinId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not equip weapon skin" }
        }
    }

    fun buyAgentSkin(skin: AgentSkin) {
        viewModelScope.launch {
            repository.purchaseAgentSkin(skin)
                .onSuccess { _toastMessage.value = "${skin.nameEn} unlocked & equipped!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Not enough Coins" }
        }
    }

    fun buyOutfit(outfit: OutfitDef) {
        viewModelScope.launch {
            repository.purchaseOutfit(outfit)
                .onSuccess { _toastMessage.value = "${outfit.nameEn} unlocked & equipped!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Not enough Gems" }
        }
    }

    fun buyEmote(emote: EmoteDef) {
        viewModelScope.launch {
            repository.purchaseEmote(emote)
                .onSuccess { _toastMessage.value = "${emote.nameEn} unlocked & equipped!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Not enough Gems" }
        }
    }

    fun buyWeaponSkin(skin: WeaponSkin) {
        viewModelScope.launch {
            repository.purchaseWeaponSkin(skin)
                .onSuccess { _toastMessage.value = "${skin.nameEn} unlocked & equipped!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Not enough Coins" }
        }
    }

    fun claimMission(mission: MissionDef) {
        viewModelScope.launch {
            repository.claimMission(mission)
                .onSuccess {
                    _toastMessage.value = "+${mission.rewardCoins} Coins • +${mission.rewardGems} Gems • +${mission.rewardXp} XP"
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not claim reward" }
        }
    }

    fun recordMatchResult(result: MatchResultPayload) {
        _syncStatus.value = CloudSyncStatus.SYNCING
        viewModelScope.launch {
            repository.recordMatchResult(result)
                .onSuccess { _syncStatus.value = CloudSyncStatus.SYNCED }
                .onFailure { _syncStatus.value = CloudSyncStatus.FAILED }
        }
    }

    fun resetSyncStatus() {
        _syncStatus.value = CloudSyncStatus.IDLE
    }

    // --- Strictly Admin-Only Controls (majedbhuya@gmail.com verified) ---
    fun adminUpdateUser(
        targetUid: String,
        newName: String? = null,
        coins: Long? = null,
        gems: Long? = null,
        rankPoints: Long? = null,
        level: Long? = null,
        banned: Boolean? = null,
        unlockAll: Boolean = false
    ) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            repository.adminUpdateUser(targetUid, newName, coins, gems, rankPoints, level, banned, unlockAll)
                .onSuccess { _toastMessage.value = "Player updated by Admin!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Admin update failed" }
        }
    }

    fun adminDeleteUser(targetUid: String) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            repository.adminDeleteUser(targetUid)
                .onSuccess { _toastMessage.value = "Player account removed." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // Local settings mutators
    fun setSfxVolume(v: Float) = viewModelScope.launch { settingsRepository.setSfxVolume(v) }
    fun setMusicVolume(v: Float) = viewModelScope.launch { settingsRepository.setMusicVolume(v) }
    fun setGraphicsQuality(q: GraphicsQuality) = viewModelScope.launch { settingsRepository.setGraphicsQuality(q) }
    fun setJoystickSensitivity(v: Float) = viewModelScope.launch { settingsRepository.setJoystickSensitivity(v) }
    fun setLanguage(code: String) = viewModelScope.launch { settingsRepository.setLanguage(code) }
    fun setShowFps(show: Boolean) = viewModelScope.launch { settingsRepository.setShowFps(show) }

    companion object {
        private const val TAG = "AgentVM"
    }
}
