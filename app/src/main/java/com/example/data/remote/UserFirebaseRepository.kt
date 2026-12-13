package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class UserFirebaseRepository(
    private val context: Context,
    private val dbOverride: FirebaseFirestore? = null
) {
    private val db: FirebaseFirestore by lazy {
        dbOverride ?: FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }
    private val auth by lazy { Firebase.auth }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firebase.")
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val uidSnapshot = auth.currentUser?.uid
        var path = "users/${uidSnapshot ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in.")
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existingSnap = docRef.get().await()
            val email = user.email.orEmpty().take(200)
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore('@').ifBlank { "Creator" }).take(120)

            if (!existingSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "email" to email,
                        "displayName" to displayName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/support_tickets"
        emitAll(
            db.collection("users").document(uid).collection("support_tickets")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitSupportTicket(
        category: String,
        subject: String,
        message: String,
        contactEmail: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/support_tickets"
        return try {
            val uid = requireUserId()
            val cleanCategory = category.takeIf {
                it in setOf("general", "channel_connect", "upload_issue", "schedule", "account")
            } ?: "general"
            val cleanSubject = subject.trim().take(120)
            val cleanMessage = message.trim().take(2000)
            val cleanEmail = contactEmail.trim()
                .ifBlank { auth.currentUser?.email.orEmpty() }
                .take(200)

            require(cleanSubject.length >= 3) { "Subject must be at least 3 characters." }
            require(cleanMessage.length >= 10) { "Message must be at least 10 characters." }
            require(cleanEmail.length >= 3) { "Contact email is required." }

            val docRef = db.collection("users").document(uid)
                .collection("support_tickets")
                .document()
            path = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "category" to cleanCategory,
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "contactEmail" to cleanEmail,
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAiReport(
        source: String,
        reason: String,
        contentExcerpt: String,
        details: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ai_reports"
        return try {
            val uid = requireUserId()
            val cleanSource = source.takeIf { it in setOf("ai_coach", "preflight_scorer") } ?: "ai_coach"
            val cleanReason = reason.takeIf {
                it in setOf("inaccurate", "inappropriate", "harmful", "other")
            } ?: "inappropriate"
            val cleanExcerpt = contentExcerpt.trim().ifBlank { "AI response" }.take(1000)
            val cleanDetails = details.trim().take(1000)

            val docRef = db.collection("users").document(uid)
                .collection("ai_reports")
                .document()
            path = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "source" to cleanSource,
                "reason" to cleanReason,
                "contentExcerpt" to cleanExcerpt,
                "details" to cleanDetails,
                "status" to "submitted",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCommunityReviews(): Flow<List<KaizenReview>> = flow {
        val uid = requireUserId()
        val path = "community_reviews"
        emitAll(
            db.collection("community_reviews")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KaizenReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserUpvotedReviewIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/review_upvotes"
        emitAll(
            db.collection("users").document(uid).collection("review_upvotes")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeKaizenReviews(userId: String): Flow<List<KaizenReview>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/kaizen_reviews"
        emitAll(
            db.collection("users").document(uid).collection("kaizen_reviews")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KaizenReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitKaizenReview(
        reviewerName: String,
        pillar: String,
        currentIssue: String,
        proposedImprovement: String,
        expectedBenefit: String,
        imageBase64: String = ""
    ): Result<Unit> {
        var path = "community_reviews"
        return try {
            val uid = requireUserId()
            val cleanName = reviewerName.trim().take(60)
            val cleanPillar = pillar.takeIf {
                it in setOf("ui_ux", "upload_speed", "thumbnails_seo", "scheduling", "ai_coach", "other")
            } ?: "ui_ux"
            val cleanIssue = currentIssue.trim().take(300)
            val cleanImprovement = proposedImprovement.trim().take(600)
            val cleanBenefit = expectedBenefit.trim().take(200)
            val cleanImageBase64 = imageBase64.trim()

            require(cleanName.length >= 2) { "Reviewer name must be at least 2 characters." }
            require(cleanIssue.length >= 3) { "Please describe the current issue (min 3 characters)." }
            require(cleanImprovement.length >= 5) { "Please enter your review suggestion (min 5 characters)." }
            require(cleanImageBase64.length <= 280_000) { "Attached review image exceeds size limit." }

            val docRef = db.collection("community_reviews").document()
            path = docRef.path

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("reviewerName", cleanName)
                put("pillar", cleanPillar)
                put("currentIssue", cleanIssue)
                put("proposedImprovement", cleanImprovement)
                put("expectedBenefit", cleanBenefit)
                if (cleanImageBase64.isNotEmpty()) {
                    put("imageBase64", cleanImageBase64)
                }
                put("status", "submitted")
                put("updateVersion", "")
                put("upvoteCount", 0)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCommunityReviewUpvote(
        reviewId: String,
        currentlyUpvoted: Boolean
    ): Result<Unit> {
        var path = "community_reviews/$reviewId"
        return try {
            val uid = requireUserId()
            require(reviewId.isNotBlank()) { "Missing review ID." }
            val reviewRef = db.collection("community_reviews").document(reviewId)
            val upvoteRef = reviewRef.collection("upvotes").document(uid)
            val userUpvoteRef = db.collection("users").document(uid)
                .collection("review_upvotes")
                .document(reviewId)
            path = reviewRef.path

            val batch = db.batch()
            if (!currentlyUpvoted) {
                batch.update(
                    reviewRef,
                    mapOf(
                        "upvoteCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    upvoteRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userUpvoteRef,
                    mapOf(
                        "userId" to uid,
                        "reviewId" to reviewId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    reviewRef,
                    mapOf(
                        "upvoteCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(upvoteRef)
                batch.delete(userUpvoteRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markKaizenImplemented(
        reviewId: String,
        updateVersion: String,
        isSharedCommunity: Boolean = true
    ): Result<Unit> {
        var path = if (isSharedCommunity) {
            "community_reviews/$reviewId"
        } else {
            "users/${auth.currentUser?.uid ?: "unauthenticated"}/kaizen_reviews/$reviewId"
        }
        return try {
            val uid = requireUserId()
            require(reviewId.isNotBlank()) { "Missing review ID." }
            val cleanVersion = updateVersion.trim().ifBlank { "Fixed ✓" }.take(32)
            val docRef = if (isSharedCommunity) {
                db.collection("community_reviews").document(reviewId)
            } else {
                db.collection("users").document(uid)
                    .collection("kaizen_reviews")
                    .document(reviewId)
            }
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to "implemented",
                    "updateVersion" to cleanVersion,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteKaizenReview(
        reviewId: String,
        isSharedCommunity: Boolean = true
    ): Result<Unit> {
        var path = if (isSharedCommunity) {
            "community_reviews/$reviewId"
        } else {
            "users/${auth.currentUser?.uid ?: "unauthenticated"}/kaizen_reviews/$reviewId"
        }
        return try {
            val uid = requireUserId()
            require(reviewId.isNotBlank()) { "Missing review ID." }
            val docRef = if (isSharedCommunity) {
                db.collection("community_reviews").document(reviewId)
            } else {
                db.collection("users").document(uid)
                    .collection("kaizen_reviews")
                    .document(reviewId)
            }
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun needsRecentReauthentication(): Boolean {
        val lastSignIn = auth.currentUser?.metadata?.lastSignInTimestamp ?: return false
        return (System.currentTimeMillis() - lastSignIn) > 4 * 60_000L
    }

    suspend fun reauthenticateWithGoogle(
        activity: Activity,
        credentialManager: CredentialManager
    ): Result<Unit> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("User is not signed in."))
            val clientId = context.getString(R.string.default_web_client_id)
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                user.reauthenticate(GoogleAuthProvider.getCredential(token, null)).await()
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Unexpected Google credential type."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Re-authentication cancelled: ${e.message}", e)
            Result.failure(e)
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials available for re-auth: ${e.message}", e)
            Result.failure(IllegalStateException("No Google account found on this device for re-verification.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Re-authentication failed", e)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountAndFirebaseData(
        credentialManager: CredentialManager,
        clearLocalData: suspend () -> Unit
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("No signed-in account to delete.")
            val uid = user.uid

            withContext(NonCancellable) {
                // 1. Delete user's subcollections in Firestore strictly under users/{uid}
                val userDoc = db.collection("users").document(uid)
                val subcollections = listOf("support_tickets", "ai_reports", "kaizen_reviews", "review_upvotes")
                for (sub in subcollections) {
                    currentPath = "users/$uid/$sub"
                    val docs = userDoc.collection(sub).get().await()
                    if (!docs.isEmpty) {
                        val batch = db.batch()
                        docs.documents.forEach { doc -> batch.delete(doc.reference) }
                        batch.commit().await()
                    }
                }

                // 1b. Delete user's authored community reviews
                currentPath = "community_reviews"
                val ownCommunityReviews = db.collection("community_reviews")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()
                if (!ownCommunityReviews.isEmpty) {
                    val batch = db.batch()
                    ownCommunityReviews.documents.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }

                // 2. Delete user's root profile document if present
                currentPath = userDoc.path
                userDoc.delete().await()

                // 3. Delete Firebase Auth user account permanently
                user.delete().await()

                // 4. Clear local device Room/WorkManager/Preferences and Credential state
                runCatching { clearLocalData() }
                runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.DELETE, currentPath)
            } else {
                Log.e("UserFirebaseRepo", "Delete account failed", e)
            }
            Result.failure(e)
        }
    }
}
