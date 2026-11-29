package com.example.data.repository

import com.example.data.local.*
import com.example.data.remote.SupabaseMessageDto
import com.example.data.remote.SupabasePostDto
import com.example.data.remote.SupabaseProfileDto
import com.example.data.remote.SupabaseStoryDto
import com.example.model.*

fun UserProfileEntity.toDomain(
    followersCount: Int = 0,
    followingCount: Int = 0
): UserProfile = UserProfile(
    id = id,
    firstName = firstName,
    lastName = lastName,
    email = email,
    birthDate = birthDate,
    bio = bio,
    avatarUri = avatarUri,
    coverUri = coverUri,
    city = city,
    isEmailVerified = isEmailVerified,
    isCreator = isCreator,
    isOnline = isOnline,
    followersCount = followersCount,
    followingCount = followingCount,
    createdAt = createdAt
)

fun UserProfile.toEntity(passwordHash: String): UserProfileEntity = UserProfileEntity(
    id = id,
    firstName = firstName,
    lastName = lastName,
    email = email,
    passwordHash = passwordHash,
    birthDate = birthDate,
    bio = bio,
    avatarUri = avatarUri,
    coverUri = coverUri,
    city = city,
    isEmailVerified = isEmailVerified,
    isCreator = isCreator,
    isOnline = isOnline,
    createdAt = createdAt
)

fun UserProfileEntity.toSupabaseDto(): SupabaseProfileDto = SupabaseProfileDto(
    id = id,
    firstName = firstName,
    lastName = lastName,
    email = email,
    birthDate = birthDate,
    bio = bio,
    avatarUri = avatarUri,
    coverUri = coverUri,
    city = city,
    isEmailVerified = isEmailVerified,
    isCreator = isCreator,
    isOnline = isOnline,
    createdAt = createdAt
)

fun SupabaseProfileDto.toEntity(): UserProfileEntity = UserProfileEntity(
    id = id,
    firstName = firstName,
    lastName = lastName,
    email = email,
    passwordHash = "",
    birthDate = birthDate,
    bio = bio,
    avatarUri = avatarUri,
    coverUri = coverUri,
    city = city,
    isEmailVerified = isEmailVerified,
    isCreator = isCreator,
    isOnline = isOnline,
    createdAt = createdAt
)

fun PostEntity.toDomain(): Post = Post(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorAvatarUri = authorAvatarUri,
    isAuthorCreator = isAuthorCreator,
    content = content,
    postType = runCatching { PostType.valueOf(postType) }.getOrDefault(PostType.TEXT),
    mediaUris = mediaUris,
    taggedFriendIds = taggedFriendIds,
    taggedFriendNames = taggedFriendNames,
    visibility = runCatching { PostVisibility.valueOf(visibility) }.getOrDefault(PostVisibility.PUBLIC),
    reactions = reactionsMap.mapNotNull { (k, v) ->
        runCatching { ReactionType.valueOf(v) }.getOrNull()?.let { k to it }
    }.toMap(),
    commentsCount = commentsCount,
    sharesCount = sharesCount,
    savedByUserIds = savedByUserIds.toSet(),
    sharedFromAuthorName = sharedFromAuthorName,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PostEntity.toSupabaseDto(): SupabasePostDto = SupabasePostDto(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorAvatarUri = authorAvatarUri,
    isAuthorCreator = isAuthorCreator,
    content = content,
    postType = postType,
    mediaUris = mediaUris,
    taggedFriendIds = taggedFriendIds,
    taggedFriendNames = taggedFriendNames,
    visibility = visibility,
    reactions = reactionsMap,
    commentsCount = commentsCount,
    sharesCount = sharesCount,
    savedByUserIds = savedByUserIds,
    sharedFromAuthorName = sharedFromAuthorName,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun SupabasePostDto.toEntity(): PostEntity = PostEntity(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorAvatarUri = authorAvatarUri,
    isAuthorCreator = isAuthorCreator,
    content = content,
    postType = postType,
    mediaUris = mediaUris,
    taggedFriendIds = taggedFriendIds,
    taggedFriendNames = taggedFriendNames,
    visibility = visibility,
    reactionsMap = reactions,
    commentsCount = commentsCount,
    sharesCount = sharesCount,
    savedByUserIds = savedByUserIds,
    sharedFromAuthorName = sharedFromAuthorName,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun StoryEntity.toDomain(): Story = Story(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorAvatarUri = authorAvatarUri,
    mediaUri = mediaUri,
    isVideo = isVideo,
    caption = caption,
    createdAt = createdAt,
    expiresAt = expiresAt,
    viewerIds = viewerIds,
    viewerNames = viewerNames,
    reactions = reactionsMap.mapNotNull { (k, v) ->
        runCatching { ReactionType.valueOf(v) }.getOrNull()?.let { k to it }
    }.toMap()
)

fun StoryEntity.toSupabaseDto(): SupabaseStoryDto = SupabaseStoryDto(
    id = id,
    authorId = authorId,
    authorName = authorName,
    mediaUri = mediaUri,
    isVideo = isVideo,
    caption = caption,
    createdAt = createdAt,
    expiresAt = expiresAt
)

fun ConversationEntity.toDomain(): ChatConversation = ChatConversation(
    id = id,
    title = title,
    isGroup = isGroup,
    participantIds = participantIds,
    participantNames = participantNames,
    avatarUri = avatarUri,
    isOnline = isOnline,
    lastMessagePreview = lastMessagePreview,
    lastMessageTime = lastMessageTime,
    unreadCount = unreadCount
)

fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    senderName = senderName,
    senderAvatarUri = senderAvatarUri,
    messageType = runCatching { MessageType.valueOf(messageType) }.getOrDefault(MessageType.TEXT),
    content = content,
    attachmentUri = attachmentUri,
    attachmentName = attachmentName,
    voiceDurationSec = voiceDurationSec,
    reactions = reactionsMap,
    createdAt = createdAt
)

fun MessageEntity.toSupabaseDto(): SupabaseMessageDto = SupabaseMessageDto(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    senderName = senderName,
    messageType = messageType,
    content = content,
    attachmentUri = attachmentUri,
    attachmentName = attachmentName,
    voiceDurationSec = voiceDurationSec,
    createdAt = createdAt
)

fun TransactionEntity.toDomain(): EarningTransaction = EarningTransaction(
    id = id,
    userId = userId,
    title = title,
    sourceType = sourceType,
    amountAriary = amountAriary,
    isCredit = isCredit,
    status = status,
    createdAt = createdAt
)

fun PayoutEntity.toDomain(): PayoutRequest = PayoutRequest(
    id = id,
    userId = userId,
    provider = runCatching { PayoutProvider.valueOf(provider) }.getOrDefault(PayoutProvider.MVOLA),
    accountNumber = accountNumber,
    amountAriary = amountAriary,
    status = status,
    createdAt = createdAt
)
