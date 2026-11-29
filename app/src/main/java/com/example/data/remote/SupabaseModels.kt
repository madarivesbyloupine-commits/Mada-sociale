package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class SupabaseSignInRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseRecoverRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthUserDto(
    val id: String,
    val email: String? = null,
    @Json(name = "email_confirmed_at") val emailConfirmedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: SupabaseAuthUserDto? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseProfileDto(
    val id: String,
    @Json(name = "first_name") val firstName: String,
    @Json(name = "last_name") val lastName: String,
    val email: String,
    @Json(name = "birth_date") val birthDate: String = "",
    val bio: String = "",
    @Json(name = "avatar_uri") val avatarUri: String? = null,
    @Json(name = "cover_uri") val coverUri: String? = null,
    val city: String = "Antananarivo, Madagascar",
    @Json(name = "is_email_verified") val isEmailVerified: Boolean = false,
    @Json(name = "is_creator") val isCreator: Boolean = false,
    @Json(name = "is_online") val isOnline: Boolean = true,
    @Json(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class SupabasePostDto(
    val id: String,
    @Json(name = "author_id") val authorId: String,
    @Json(name = "author_name") val authorName: String,
    @Json(name = "author_avatar_uri") val authorAvatarUri: String? = null,
    @Json(name = "is_author_creator") val isAuthorCreator: Boolean = false,
    val content: String,
    @Json(name = "post_type") val postType: String = "TEXT",
    @Json(name = "media_uris") val mediaUris: List<String> = emptyList(),
    @Json(name = "tagged_friend_ids") val taggedFriendIds: List<String> = emptyList(),
    @Json(name = "tagged_friend_names") val taggedFriendNames: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val reactions: Map<String, String> = emptyMap(),
    @Json(name = "comments_count") val commentsCount: Int = 0,
    @Json(name = "shares_count") val sharesCount: Int = 0,
    @Json(name = "saved_by_user_ids") val savedByUserIds: List<String> = emptyList(),
    @Json(name = "shared_from_author_name") val sharedFromAuthorName: String? = null,
    @Json(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @Json(name = "updated_at") val updatedAt: Long? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseStoryDto(
    val id: String,
    @Json(name = "author_id") val authorId: String,
    @Json(name = "author_name") val authorName: String,
    @Json(name = "media_uri") val mediaUri: String,
    @Json(name = "is_video") val isVideo: Boolean = false,
    val caption: String = "",
    @Json(name = "created_at") val createdAt: Long,
    @Json(name = "expires_at") val expiresAt: Long
)

@JsonClass(generateAdapter = true)
data class SupabaseMessageDto(
    val id: String,
    @Json(name = "conversation_id") val conversationId: String,
    @Json(name = "sender_id") val senderId: String,
    @Json(name = "sender_name") val senderName: String,
    @Json(name = "message_type") val messageType: String,
    val content: String,
    @Json(name = "attachment_uri") val attachmentUri: String? = null,
    @Json(name = "attachment_name") val attachmentName: String? = null,
    @Json(name = "voice_duration_sec") val voiceDurationSec: Int = 0,
    @Json(name = "created_at") val createdAt: Long
)
