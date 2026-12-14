package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.CloudMemory
import com.example.data.remote.CloudReminder
import com.example.data.remote.SwaraCloudRepository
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

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class SwaraCloudViewModel(
    private val repository: SwaraCloudRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    val memoriesState: StateFlow<CloudUiState<List<CloudMemory>>> = repository
        .observeMemories(currentUserId)
        .map<List<CloudMemory>, CloudUiState<List<CloudMemory>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud memories", rootError)
            emit(CloudUiState.Error(rootError.message ?: "Failed to sync cloud memories"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading
        )

    val remindersState: StateFlow<CloudUiState<List<CloudReminder>>> = repository
        .observeReminders(currentUserId)
        .map<List<CloudReminder>, CloudUiState<List<CloudReminder>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud reminders", rootError)
            emit(CloudUiState.Error(rootError.message ?: "Failed to sync cloud reminders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading
        )

    fun clearCloudError() {
        _cloudError.value = null
    }

    fun syncProfile(ownerName: String, preferredLanguage: String) {
        viewModelScope.launch {
            repository.syncUserProfile(ownerName, preferredLanguage)
                .onFailure { _cloudError.value = it.localizedMessage ?: "Failed to sync profile" }
        }
    }

    fun addCloudMemory(title: String, content: String, category: String, pinned: Boolean = false) {
        viewModelScope.launch {
            repository.addMemory(title, content, category, pinned)
                .onFailure { _cloudError.value = it.localizedMessage ?: "Failed to save memory to cloud" }
        }
    }

    fun updateCloudMemory(memory: CloudMemory) {
        viewModelScope.launch {
            repository.updateMemory(memory.id, memory.title, memory.content, memory.category, memory.pinned)
                .onFailure { _cloudError.value = it.localizedMessage ?: "Failed to update cloud memory" }
        }
    }

    fun deleteCloudMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
                .onFailure { _cloudError.value = it.localizedMessage ?: "Failed to delete cloud memory" }
        }
    }

    fun addCloudReminder(title: String, notes: String, triggerAtMillis: Long) {
        viewModelScope.launch {
            repository.addReminder(title, notes, triggerAtMillis)
                .onFailure { _cloudError.value = it.localizedMessage ?: "Failed to save cloud reminder" }
        }
    }

    fun toggleCloudReminder(reminder: CloudReminder) {
        viewModelScope.launch {
            repository.toggleReminderComplete(reminder.id, !reminder.completed)
                .onFailure { _cloudError.value = it.localizedMessage ?: "Failed to update cloud reminder" }
        }
    }

    fun deleteCloudReminder(reminderId: String) {
        viewModelScope.launch {
            repository.deleteReminder(reminderId)
                .onFailure { _cloudError.value = it.localizedMessage ?: "Failed to delete cloud reminder" }
        }
    }

    private companion object {
        const val TAG = "SwaraCloudVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
