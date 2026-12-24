package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PhysicsFocusArea(val label: String) {
    GENERAL("General Physics"),
    ASTROPHYSICS("Astrophysics"),
    QUANTUM("Quantum"),
    RELATIVITY("Relativity"),
    THERMODYNAMICS("Thermodynamics"),
    ELECTROMAGNETISM("Electromagnetism");

    companion object {
        fun fromRaw(raw: String?): PhysicsFocusArea =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class BookmarkItemType {
    LAW,
    COSMOS;

    companion object {
        fun fromRaw(raw: String?): BookmarkItemType =
            entries.firstOrNull { it.name == raw } ?: LAW
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val bio: String? = null,
    val institution: String? = null,
    val focusArea: String = PhysicsFocusArea.GENERAL.name,
    val planTier: String = "FREE",
    val preferredLanguage: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val itemType: String = BookmarkItemType.LAW.name,
    val title: String = "",
    val formula: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedCalculation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val expression: String = "",
    val result: String = "",
    val useDegrees: Boolean = false,
    val title: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedGraph(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val equations: List<String> = emptyList(),
    val xMin: Double = -8.0,
    val xMax: Double = 8.0,
    val yMin: Double = -5.5,
    val yMax: Double = 5.5,
    val paramA: Double = 1.5,
    val paramB: Double = 2.0,
    val paramK: Double = 0.25,
    val useDegrees: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Success(val profile: UserProfile) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}
