package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AccountRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<UserBookmark>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(preferredLanguage: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google.")
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = (user.displayName?.trim()?.take(60)).takeUnless { it.isNullOrEmpty() }
                    ?: user.email?.substringBefore("@")?.take(60)?.ifBlank { "Physica Learner" }
                    ?: "Physica Learner"
                val safeEmail = user.email?.trim()?.take(120).orEmpty()
                require(safeEmail.length >= 3) { "Account email is unavailable." }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "bio" to "",
                    "institution" to "",
                    "focusArea" to PhysicsFocusArea.GENERAL.name,
                    "planTier" to "FREE",
                    "preferredLanguage" to preferredLanguage.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        bio: String,
        institution: String,
        focusArea: PhysicsFocusArea,
        preferredLanguage: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mapOf(
                "displayName" to cleanName,
                "bio" to bio.trim().take(240),
                "institution" to institution.trim().take(80),
                "focusArea" to focusArea.name,
                "preferredLanguage" to preferredLanguage.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addBookmark(
        itemId: String,
        itemType: BookmarkItemType,
        title: String,
        formula: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks"
        return try {
            val uid = requireUserId()
            val safeItemId = itemId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
            require(safeItemId.isNotEmpty()) { "Invalid item ID." }
            val bookmarkDocId = "${itemType.name.lowercase()}_$safeItemId".take(128)
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkDocId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "itemId" to safeItemId,
                "itemType" to itemType.name,
                "title" to title.trim().take(120).ifEmpty { "Saved Item" },
                "formula" to formula?.trim()?.take(120)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(bookmarkId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            require(bookmarkId.isNotBlank()) { "Bookmark ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedCalculations(userId: String): Flow<List<SavedCalculation>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/saved_calculations"
        emitAll(
            db.collection("users").document(userId).collection("saved_calculations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedCalculation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCalculation(
        expression: String,
        result: String,
        useDegrees: Boolean,
        title: String? = null,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_calculations"
        return try {
            val uid = requireUserId()
            val cleanExpr = expression.trim().take(300)
            val cleanResult = result.trim().take(120)
            require(cleanExpr.isNotEmpty()) { "Expression cannot be empty." }
            require(cleanResult.isNotEmpty()) { "Result cannot be empty." }
            val safeDocId = "calc_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}"
            val docRef = db.collection("users").document(uid).collection("saved_calculations").document(safeDocId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "expression" to cleanExpr,
                "result" to cleanResult,
                "useDegrees" to useDegrees,
                "title" to title?.trim()?.take(100)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedCalculation(calcId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_calculations/$calcId"
        return try {
            val uid = requireUserId()
            require(calcId.isNotBlank()) { "Calculation ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("saved_calculations").document(calcId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedGraphs(userId: String): Flow<List<SavedGraph>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/saved_graphs"
        emitAll(
            db.collection("users").document(userId).collection("saved_graphs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedGraph::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveGraph(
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
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_graphs"
        return try {
            val uid = requireUserId()
            val cleanEquations = equations.map { it.trim().take(200) }.filter { it.isNotEmpty() }.take(5)
            require(cleanEquations.isNotEmpty()) { "At least one equation is required to save a graph." }
            val cleanTitle = title.trim().take(100).ifEmpty { cleanEquations.first().take(100) }
            val safeXMin = xMin.takeIf { it.isFinite() }?.coerceIn(-99999.0, 99998.0) ?: -8.0
            val safeXMax = xMax.takeIf { it.isFinite() }?.coerceIn(safeXMin + 0.01, 99999.0) ?: 8.0
            val safeYMin = yMin.takeIf { it.isFinite() }?.coerceIn(-99999.0, 99998.0) ?: -5.5
            val safeYMax = yMax.takeIf { it.isFinite() }?.coerceIn(safeYMin + 0.01, 99999.0) ?: 5.5
            val safeA = paramA.takeIf { it.isFinite() }?.coerceIn(-1000.0, 1000.0) ?: 1.5
            val safeB = paramB.takeIf { it.isFinite() }?.coerceIn(-1000.0, 1000.0) ?: 2.0
            val safeK = paramK.takeIf { it.isFinite() }?.coerceIn(-1000.0, 1000.0) ?: 0.25

            val safeDocId = "graph_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}"
            val docRef = db.collection("users").document(uid).collection("saved_graphs").document(safeDocId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "equations" to cleanEquations,
                "xMin" to safeXMin,
                "xMax" to safeXMax,
                "yMin" to safeYMin,
                "yMax" to safeYMax,
                "paramA" to safeA,
                "paramB" to safeB,
                "paramK" to safeK,
                "useDegrees" to useDegrees,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedGraph(graphId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_graphs/$graphId"
        return try {
            val uid = requireUserId()
            require(graphId.isNotBlank()) { "Graph ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("saved_graphs").document(graphId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
