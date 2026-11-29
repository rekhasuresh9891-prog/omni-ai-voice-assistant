package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreSessionRepository
import com.example.model.CallSessionRecord
import com.example.model.UiState
import com.example.model.UserPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionViewModel(
    private val repository: FirestoreSessionRepository,
    private val currentUserId: String
) : ViewModel() {

    val sessionsState: StateFlow<UiState<List<CallSessionRecord>>> =
        repository.observeCallSessions(currentUserId)
            .map<List<CallSessionRecord>, UiState<List<CallSessionRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing call sessions", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load call history."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val preferences: StateFlow<UserPreferences?> =
        repository.observeUserPreferences(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing preferences", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null
            )

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    fun savePreferences(
        displayName: String,
        sourceCode: String,
        targetCode: String,
        autoSpeak: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.saveUserPreferences(
                userId = currentUserId,
                displayName = displayName,
                sourceCode = sourceCode,
                targetCode = targetCode,
                autoSpeak = autoSpeak
            )
            result.onFailure { e ->
                _actionError.value = e.localizedMessage ?: "Could not save preferences."
            }
        }
    }

    fun saveCallSession(
        title: String,
        sourceLanguageCode: String,
        targetLanguageCode: String,
        durationSeconds: Long,
        turnCount: Long,
        lastPreview: String
    ) {
        viewModelScope.launch {
            val result = repository.saveCallSession(
                userId = currentUserId,
                title = title,
                sourceLanguageCode = sourceLanguageCode,
                targetLanguageCode = targetLanguageCode,
                durationSeconds = durationSeconds,
                turnCount = turnCount,
                lastPreview = lastPreview
            )
            result.onFailure { e ->
                _actionError.value = e.localizedMessage ?: "Could not save call session."
            }
        }
    }

    fun deleteCallSession(sessionId: String) {
        viewModelScope.launch {
            val result = repository.deleteCallSession(currentUserId, sessionId)
            result.onFailure { e ->
                _actionError.value = e.localizedMessage ?: "Could not delete call session."
            }
        }
    }

    fun clearActionError() {
        _actionError.value = null
    }

    private companion object {
        const val TAG = "SessionVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
