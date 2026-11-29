package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import org.json.JSONArray
import org.json.JSONObject

class MadaTypeConverters {
    @TypeConverter
    fun fromStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.getString(idx) }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    @TypeConverter
    fun toStringMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.getString(k))
                }
            }
        }.getOrDefault(emptyMap())
    }
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val passwordHash: String,
    val birthDate: String,
    val bio: String,
    val avatarUri: String?,
    val coverUri: String?,
    val city: String,
    val isEmailVerified: Boolean,
    val isCreator: Boolean,
    val isOnline: Boolean,
    val createdAt: Long
)

@Entity(tableName = "user_sessions")
data class UserSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userEmail: String,
    val userName: String,
    val deviceName: String,
    val platform: String,
    val lastActiveAt: Long,
    val accessToken: String
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarUri: String?,
    val isAuthorCreator: Boolean,
    val content: String,
    val postType: String,
    val mediaUris: List<String>,
    val taggedFriendIds: List<String>,
    val taggedFriendNames: List<String>,
    val visibility: String,
    val reactionsMap: Map<String, String>,
    val commentsCount: Int,
    val sharesCount: Int,
    val savedByUserIds: List<String>,
    val sharedFromAuthorName: String?,
    val createdAt: Long,
    val updatedAt: Long?
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val parentCommentId: String?,
    val authorId: String,
    val authorName: String,
    val authorAvatarUri: String?,
    val content: String,
    val createdAt: Long
)

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarUri: String?,
    val mediaUri: String,
    val isVideo: Boolean,
    val caption: String,
    val createdAt: Long,
    val expiresAt: Long,
    val viewerIds: List<String>,
    val viewerNames: List<String>,
    val reactionsMap: Map<String, String>
)

@Entity(tableName = "friend_requests")
data class FriendRequestEntity(
    @PrimaryKey val id: String,
    val fromUserId: String,
    val toUserId: String,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "friend_edges", primaryKeys = ["userId", "friendId"])
data class FriendEdgeEntity(
    val userId: String,
    val friendId: String,
    val createdAt: Long
)

@Entity(tableName = "follow_edges", primaryKeys = ["followerId", "followingId"])
data class FollowEdgeEntity(
    val followerId: String,
    val followingId: String,
    val createdAt: Long
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isGroup: Boolean,
    val participantIds: List<String>,
    val participantNames: List<String>,
    val avatarUri: String?,
    val isOnline: Boolean,
    val lastMessagePreview: String,
    val lastMessageTime: Long,
    val unreadCount: Int
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatarUri: String?,
    val messageType: String,
    val content: String,
    val attachmentUri: String?,
    val attachmentName: String?,
    val voiceDurationSec: Int,
    val reactionsMap: Map<String, String>,
    val createdAt: Long
)

@Entity(tableName = "earning_transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val sourceType: String,
    val amountAriary: Long,
    val isCredit: Boolean,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "payout_requests")
data class PayoutEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val provider: String,
    val accountNumber: String,
    val amountAriary: Long,
    val status: String,
    val createdAt: Long
)
