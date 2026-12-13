package com.example.data.remote

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "general",
    val subject: String = "",
    val message: String = "",
    val contactEmail: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiContentReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val source: String = "ai_coach",
    val reason: String = "inappropriate",
    val contentExcerpt: String = "",
    val details: String = "",
    val status: String = "submitted",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class KaizenReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reviewerName: String = "",
    val pillar: String = "ui_ux",
    val currentIssue: String = "",
    val proposedImprovement: String = "",
    val expectedBenefit: String = "",
    val imageBase64: String = "",
    val upvoteCount: Int = 0,
    val status: String = "submitted",
    val updateVersion: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
