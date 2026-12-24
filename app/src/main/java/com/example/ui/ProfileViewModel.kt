package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountRepository
import com.example.data.BookmarkItemType
import com.example.data.PhysicsFocusArea
import com.example.data.ProfileUiState
import com.example.data.SavedCalculation
import com.example.data.SavedGraph
import com.example.data.UserBookmark
import com.example.data.UserProfile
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

class ProfileViewModel(
    private val userId: String,
    private val repository: AccountRepository,
    initialLanguageName: String,
) : ViewModel() {

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val profileState: StateFlow<ProfileUiState> = repository.observeProfile(userId)
        .map<UserProfile?, ProfileUiState> { profile ->
            if (profile != null) {
                ProfileUiState.Success(profile)
            } else {
                ProfileUiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(ProfileUiState.Error(rootError.message ?: "Unable to load profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileUiState.Loading,
        )

    val bookmarks: StateFlow<List<UserBookmark>> = repository.observeBookmarks(userId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    val savedCalculations: StateFlow<List<SavedCalculation>> = repository.observeSavedCalculations(userId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    val savedGraphs: StateFlow<List<SavedGraph>> = repository.observeSavedGraphs(userId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureProfileExists(initialLanguageName)
            result.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Could not initialize your free profile."
            }
        }
    }

    fun clearFeedback() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun saveProfile(
        displayName: String,
        bio: String,
        institution: String,
        focusArea: PhysicsFocusArea,
        preferredLanguage: String,
    ) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) {
            _errorMessage.value = "Display name is required."
            return
        }
        _isSaving.value = true
        _statusMessage.value = null
        _errorMessage.value = null
        viewModelScope.launch {
            val result = repository.updateProfile(
                displayName = cleanName,
                bio = bio,
                institution = institution,
                focusArea = focusArea,
                preferredLanguage = preferredLanguage,
            )
            _isSaving.value = false
            result
                .onSuccess { _statusMessage.value = "Profile saved to your free cloud account." }
                .onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "Failed to save profile."
                }
        }
    }

    fun toggleBookmark(
        itemId: String,
        itemType: BookmarkItemType,
        title: String,
        formula: String?,
    ) {
        val existing = bookmarks.value.firstOrNull {
            it.itemId == itemId && it.itemType == itemType.name
        }
        viewModelScope.launch {
            if (existing != null) {
                repository.removeBookmark(existing.id)
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Could not remove bookmark." }
            } else {
                repository.addBookmark(itemId, itemType, title, formula)
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Could not save bookmark." }
            }
        }
    }

    fun removeBookmark(bookmarkId: String) {
        viewModelScope.launch {
            repository.removeBookmark(bookmarkId)
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Could not remove bookmark." }
        }
    }

    fun isBookmarked(itemId: String, itemType: BookmarkItemType): Boolean =
        bookmarks.value.any { it.itemId == itemId && it.itemType == itemType.name }

    fun saveCalculation(
        expression: String,
        result: String,
        useDegrees: Boolean,
        title: String? = null,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.saveCalculation(expression, result, useDegrees, title)
                .onSuccess {
                    _statusMessage.value = "Equation saved to cloud."
                    onComplete(true)
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Could not save equation."
                    onComplete(false)
                }
        }
    }

    fun deleteSavedCalculation(calcId: String) {
        viewModelScope.launch {
            repository.deleteSavedCalculation(calcId)
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Could not delete saved equation." }
        }
    }

    fun saveGraph(
        title: String,
        equations: List<String>,
        xMin: Double,
        xMax: Double,
        yMin: Double,
        yMax: Double,
        paramA: Double,
        paramB: Double,
        paramK: Double,
        useDegrees: Boolean,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.saveGraph(title, equations, xMin, xMax, yMin, yMax, paramA, paramB, paramK, useDegrees)
                .onSuccess {
                    _statusMessage.value = "Graph saved to cloud."
                    onComplete(true)
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Could not save graph."
                    onComplete(false)
                }
        }
    }

    fun deleteSavedGraph(graphId: String) {
        viewModelScope.launch {
            repository.deleteSavedGraph(graphId)
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Could not delete saved graph." }
        }
    }
}
