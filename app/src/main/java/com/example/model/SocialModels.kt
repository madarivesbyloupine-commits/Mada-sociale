package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.MadaBlue
import com.example.ui.theme.ReactionAngryOrange
import com.example.ui.theme.ReactionHahaAmber
import com.example.ui.theme.ReactionLoveRed
import com.example.ui.theme.ReactionSadBlue

enum class ReactionType(
    val label: String,
    val emoji: String,
    val tint: Color
) {
    LIKE("J'aime", "👍", MadaBlue),
    LOVE("J'adore", "❤️", ReactionLoveRed),
    HAHA("Haha", "😂", ReactionHahaAmber),
    SAD("Triste", "😢", ReactionSadBlue),
    ANGRY("En colère", "😡", ReactionAngryOrange)
}

enum class PostType(val label: String) {
    TEXT("Texte"),
    PHOTO("Photo"),
    VIDEO("Vidéo"),
    ALBUM("Album")
}

enum class PostVisibility(val label: String) {
    PUBLIC("Public"),
    PRIVATE("Privé")
}

enum class FeedFilter(val label: String) {
    PERSONALIZED("Pour vous"),
    FRIENDS("Amis"),
    SAVED("Enregistrés"),
    CREATORS("Créateurs")
}

enum class FriendRequestStatus {
    PENDING,
    ACCEPTED,
    DECLINED
}

enum class MessageType {
    TEXT,
    PHOTO,
    VIDEO,
    FILE,
    VOICE,
    STORY_REPLY
}

enum class PayoutProvider(val label: String, val prefix: String) {
    MVOLA("MVola", "034 / 038"),
    ORANGE_MONEY("Orange Money", "032 / 037"),
    AIRTEL_MONEY("Airtel Money", "033"),
    VIREMENT("Virement bancaire", "RIB / IBAN")
}

data class UserProfile(
    val id: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val birthDate: String,
    val bio: String,
    val avatarUri: String? = null,
    val coverUri: String? = null,
    val city: String = "Antananarivo, Madagascar",
    val isEmailVerified: Boolean = false,
    val isCreator: Boolean = false,
    val isOnline: Boolean = true,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val fullName: String get() = "$firstName $lastName".trim()
    val initials: String
        get() = listOfNotNull(firstName.firstOrNull(), lastName.firstOrNull())
            .joinToString("")
            .uppercase()
            .ifEmpty { "MS" }
}

data class UserSession(
    val id: String,
    val userId: String,
    val userEmail: String,
    val userName: String,
    val deviceName: String,
    val platform: String,
    val lastActiveAt: Long,
    val isCurrentSession: Boolean,
    val accessToken: String = ""
)

data class Post(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarUri: String? = null,
    val isAuthorCreator: Boolean = false,
    val content: String,
    val postType: PostType = PostType.TEXT,
    val mediaUris: List<String> = emptyList(),
    val taggedFriendIds: List<String> = emptyList(),
    val taggedFriendNames: List<String> = emptyList(),
    val visibility: PostVisibility = PostVisibility.PUBLIC,
    val reactions: Map<String, ReactionType> = emptyMap(),
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val savedByUserIds: Set<String> = emptySet(),
    val sharedFromAuthorName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long? = null
)

data class Comment(
    val id: String,
    val postId: String,
    val parentCommentId: String? = null,
    val authorId: String,
    val authorName: String,
    val authorAvatarUri: String? = null,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val replies: List<Comment> = emptyList()
)

data class Story(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarUri: String? = null,
    val mediaUri: String,
    val isVideo: Boolean = false,
    val caption: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 24L * 60 * 60 * 1000,
    val viewerIds: List<String> = emptyList(),
    val viewerNames: List<String> = emptyList(),
    val reactions: Map<String, ReactionType> = emptyMap()
) {
    fun isActive(now: Long = System.currentTimeMillis()): Boolean = expiresAt > now
}

data class FriendRequestUi(
    val id: String,
    val fromUser: UserProfile,
    val toUserId: String,
    val mutualFriendsCount: Int,
    val status: FriendRequestStatus,
    val createdAt: Long
)

data class FriendSuggestionUi(
    val user: UserProfile,
    val mutualFriendsCount: Int,
    val hasPendingRequestFromMe: Boolean,
    val isFollowing: Boolean
)

data class ChatConversation(
    val id: String,
    val title: String,
    val isGroup: Boolean,
    val participantIds: List<String>,
    val participantNames: List<String>,
    val avatarUri: String? = null,
    val isOnline: Boolean = false,
    val lastMessagePreview: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatarUri: String? = null,
    val messageType: MessageType = MessageType.TEXT,
    val content: String,
    val attachmentUri: String? = null,
    val attachmentName: String? = null,
    val voiceDurationSec: Int = 0,
    val reactions: Map<String, String> = emptyMap(),
    val createdAt: Long = System.currentTimeMillis()
)

data class EarningTransaction(
    val id: String,
    val userId: String,
    val title: String,
    val sourceType: String, // "Étoiles", "Abonnement", "Bonus Vues", "Retrait"
    val amountAriary: Long,
    val isCredit: Boolean,
    val status: String,
    val createdAt: Long
)

data class PayoutRequest(
    val id: String,
    val userId: String,
    val provider: PayoutProvider,
    val accountNumber: String,
    val amountAriary: Long,
    val status: String,
    val createdAt: Long
)

data class CreatorMonetizationSummary(
    val availableBalanceAriary: Long,
    val monthlyEarningsAriary: Long,
    val starsReceivedCount: Int,
    val activeSubscribersCount: Int,
    val totalPostViews: Long,
    val isMonetizationEligible: Boolean,
    val transactions: List<EarningTransaction>,
    val payouts: List<PayoutRequest>
)
