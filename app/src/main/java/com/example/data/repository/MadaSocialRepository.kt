package com.example.data.repository

import android.content.Context
import android.os.Build
import com.example.R
import com.example.data.local.*
import com.example.data.remote.*
import com.example.model.*
import kotlinx.coroutines.flow.*
import java.util.UUID

sealed class RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>()
    data class Error(val message: String) : RepoResult<Nothing>()
}

class MadaSocialRepository(
    private val context: Context,
    private val dao: MadaDao,
    private val prefs: ThemePreferences,
    private val supabase: SupabaseApiService?
) {
    val isSupabaseConfigured: Boolean get() = SupabaseConfig.isConfigured
    val darkThemeOverrideFlow: Flow<Boolean?> = prefs.darkThemeOverrideFlow
    val activeUserIdFlow: Flow<String?> = prefs.activeUserIdFlow
    val activeSessionIdFlow: Flow<String?> = prefs.activeSessionIdFlow

    val allUsersFlow: Flow<List<UserProfile>> = combine(
        dao.observeAllUsers(),
        dao.observeFollowEdges()
    ) { users, follows ->
        users.map { entity ->
            val followers = follows.count { it.followingId == entity.id }
            val following = follows.count { it.followerId == entity.id }
            entity.toDomain(followersCount = followers, followingCount = following)
        }
    }

    val sessionsFlow: Flow<List<UserSession>> = combine(
        dao.observeSessions(),
        prefs.activeSessionIdFlow
    ) { sessions, activeId ->
        sessions.map { s ->
            UserSession(
                id = s.id,
                userId = s.userId,
                userEmail = s.userEmail,
                userName = s.userName,
                deviceName = s.deviceName,
                platform = s.platform,
                lastActiveAt = s.lastActiveAt,
                isCurrentSession = s.id == activeId,
                accessToken = s.accessToken
            )
        }
    }

    val postsFlow: Flow<List<Post>> = dao.observeAllPosts().map { list -> list.map { it.toDomain() } }

    fun observeStories(): Flow<List<Story>> =
        dao.observeActiveStories(System.currentTimeMillis()).map { list -> list.map { it.toDomain() } }

    fun observeComments(postId: String): Flow<List<Comment>> =
        dao.observeCommentsForPost(postId).map { rows ->
            val byParent = rows.groupBy { it.parentCommentId }
            val topLevel = byParent[null].orEmpty()
            topLevel.map { parent ->
                val replies = byParent[parent.id].orEmpty().map { r ->
                    Comment(
                        id = r.id,
                        postId = r.postId,
                        parentCommentId = r.parentCommentId,
                        authorId = r.authorId,
                        authorName = r.authorName,
                        authorAvatarUri = r.authorAvatarUri,
                        content = r.content,
                        createdAt = r.createdAt
                    )
                }
                Comment(
                    id = parent.id,
                    postId = parent.postId,
                    parentCommentId = null,
                    authorId = parent.authorId,
                    authorName = parent.authorName,
                    authorAvatarUri = parent.authorAvatarUri,
                    content = parent.content,
                    createdAt = parent.createdAt,
                    replies = replies
                )
            }
        }

    val friendRequestsFlow: Flow<List<FriendRequestEntity>> = dao.observeAllFriendRequests()
    val friendEdgesFlow: Flow<List<FriendEdgeEntity>> = dao.observeFriendEdges()
    val followEdgesFlow: Flow<List<FollowEdgeEntity>> = dao.observeFollowEdges()
    val conversationsFlow: Flow<List<ChatConversation>> =
        dao.observeConversations().map { list -> list.map { it.toDomain() } }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        dao.observeMessages(conversationId).map { list -> list.map { it.toDomain() } }

    fun observeTransactions(userId: String): Flow<List<EarningTransaction>> =
        dao.observeTransactions(userId).map { list -> list.map { it.toDomain() } }

    fun observePayouts(userId: String): Flow<List<PayoutRequest>> =
        dao.observePayouts(userId).map { list -> list.map { it.toDomain() } }

    suspend fun setDarkTheme(isDark: Boolean) = prefs.setDarkTheme(isDark)

    // --- Authentication & Profile ---
    suspend fun signUp(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        birthDate: String,
        bio: String,
        avatarUri: String?,
        coverUri: String?
    ): RepoResult<UserProfile> {
        val cleanEmail = email.trim().lowercase()
        val existing = dao.getUserByEmail(cleanEmail)
        if (existing != null) {
            return RepoResult.Error("Un compte existe déjà avec cette adresse email.")
        }

        var userId = "user_${UUID.randomUUID().toString().take(8)}"
        var accessToken = "local_token_${UUID.randomUUID()}"
        var emailVerified = false

        supabase?.let { api ->
            val remote = runCatching {
                api.signUp(
                    SupabaseSignUpRequest(
                        email = cleanEmail,
                        password = password,
                        data = mapOf("first_name" to firstName.trim(), "last_name" to lastName.trim())
                    )
                )
            }.getOrNull()
            if (remote != null && remote.isSuccessful) {
                val body = remote.body()
                body?.user?.id?.let { userId = it }
                body?.accessToken?.let { accessToken = it }
                emailVerified = body?.user?.emailConfirmedAt != null
            } else if (remote != null && remote.code() in 400..499) {
                return RepoResult.Error("Inscription Supabase refusée (${remote.code()}). Vérifiez votre email.")
            }
        }

        val defaultCover = coverUri ?: MadaDatabase.drawableUri(context, R.drawable.img_mada_hero_cover)
        val now = System.currentTimeMillis()
        val entity = UserProfileEntity(
            id = userId,
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            email = cleanEmail,
            passwordHash = password,
            birthDate = birthDate.trim(),
            bio = bio.trim().ifEmpty { "Connecté depuis Madagascar sur MADA SOCIAL 🇲🇬" },
            avatarUri = avatarUri,
            coverUri = defaultCover,
            city = "Antananarivo, Madagascar",
            isEmailVerified = emailVerified,
            isCreator = true,
            isOnline = true,
            createdAt = now
        )
        dao.upsertUser(entity)

        // Starter incoming friend request & welcome creator bonus ledger entry
        dao.upsertFriendRequest(
            FriendRequestEntity(
                id = "req_welcome_${userId}",
                fromUserId = "user_feno",
                toUserId = userId,
                status = FriendRequestStatus.PENDING.name,
                createdAt = now
            )
        )
        dao.upsertTransaction(
            TransactionEntity(
                id = "tx_welcome_$userId",
                userId = userId,
                title = "Prime de bienvenue Programme Créateurs",
                sourceType = "Bonus Vues",
                amountAriary = 15_000L,
                isCredit = true,
                status = "Confirmé",
                createdAt = now
            )
        )

        createLocalSession(entity, accessToken)
        supabase?.let { api ->
            runCatching { api.upsertProfile("Bearer $accessToken", entity.toSupabaseDto()) }
        }
        return RepoResult.Success(entity.toDomain())
    }

    suspend fun signIn(email: String, password: String): RepoResult<UserProfile> {
        val cleanEmail = email.trim().lowercase()
        var accessToken = "local_token_${UUID.randomUUID()}"

        supabase?.let { api ->
            val remote = runCatching {
                api.signIn(SupabaseSignInRequest(cleanEmail, password))
            }.getOrNull()
            if (remote != null && remote.isSuccessful) {
                val body = remote.body()
                val remoteUserId = body?.user?.id
                accessToken = body?.accessToken ?: accessToken
                if (remoteUserId != null) {
                    val remoteProfiles = runCatching {
                        api.getProfiles("Bearer $accessToken")
                    }.getOrNull()?.body().orEmpty()
                    remoteProfiles.forEach { dao.upsertUser(it.toEntity()) }
                }
            } else if (remote != null && remote.code() == 400) {
                return RepoResult.Error("Email ou mot de passe incorrect sur Supabase.")
            }
        }

        val localUser = dao.getUserByEmail(cleanEmail)
            ?: return RepoResult.Error("Aucun compte trouvé pour $cleanEmail.")
        if (localUser.passwordHash.isNotEmpty() && localUser.passwordHash != password) {
            return RepoResult.Error("Mot de passe incorrect.")
        }

        val onlineUser = localUser.copy(isOnline = true)
        dao.upsertUser(onlineUser)
        createLocalSession(onlineUser, accessToken)
        return RepoResult.Success(onlineUser.toDomain())
    }

    suspend fun recoverPassword(email: String): RepoResult<String> {
        val cleanEmail = email.trim().lowercase()
        supabase?.let { api ->
            runCatching { api.recoverPassword(SupabaseRecoverRequest(cleanEmail)) }
        }
        val user = dao.getUserByEmail(cleanEmail)
            ?: return RepoResult.Error("Aucun compte associé à $cleanEmail.")
        return RepoResult.Success("Un lien de réinitialisation a été envoyé à ${user.email}.")
    }

    suspend fun verifyEmail(userId: String): RepoResult<Unit> {
        val user = dao.getUserById(userId) ?: return RepoResult.Error("Utilisateur introuvable.")
        val updated = user.copy(isEmailVerified = true)
        dao.upsertUser(updated)
        return RepoResult.Success(Unit)
    }

    suspend fun updateProfile(
        userId: String,
        firstName: String,
        lastName: String,
        birthDate: String,
        bio: String,
        city: String,
        avatarUri: String?,
        coverUri: String?
    ): RepoResult<UserProfile> {
        val existing = dao.getUserById(userId) ?: return RepoResult.Error("Profil introuvable.")
        val updated = existing.copy(
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            birthDate = birthDate.trim(),
            bio = bio.trim(),
            city = city.trim(),
            avatarUri = avatarUri,
            coverUri = coverUri
        )
        dao.upsertUser(updated)
        supabase?.let { api ->
            runCatching {
                api.upsertProfile("Bearer ${SupabaseConfig.anonKey}", updated.toSupabaseDto())
            }
        }
        return RepoResult.Success(updated.toDomain())
    }

    suspend fun signOutCurrentSession() {
        val currentSessionId = prefs.activeSessionIdFlow.first()
        if (currentSessionId != null) {
            dao.deleteSession(currentSessionId)
        }
        prefs.setActiveSession(null, null)
    }

    suspend fun switchSession(session: UserSession) {
        prefs.setActiveSession(session.userId, session.id)
    }

    suspend fun revokeSession(sessionId: String) {
        val activeId = prefs.activeSessionIdFlow.first()
        dao.deleteSession(sessionId)
        if (activeId == sessionId) {
            prefs.setActiveSession(null, null)
        }
    }

    suspend fun deleteAccount(userId: String) {
        dao.deletePostsByUser(userId)
        dao.deleteSessionsForUser(userId)
        dao.deleteUserById(userId)
        prefs.setActiveSession(null, null)
        supabase?.let { api ->
            runCatching {
                api.deleteProfile("Bearer ${SupabaseConfig.anonKey}", "eq.$userId")
            }
        }
    }

    private suspend fun createLocalSession(user: UserProfileEntity, token: String) {
        val sessionId = "sess_${UUID.randomUUID().toString().take(8)}"
        val session = UserSessionEntity(
            id = sessionId,
            userId = user.id,
            userEmail = user.email,
            userName = "${user.firstName} ${user.lastName}".trim(),
            deviceName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            platform = "Android ${Build.VERSION.RELEASE}",
            lastActiveAt = System.currentTimeMillis(),
            accessToken = token
        )
        dao.upsertSession(session)
        prefs.setActiveSession(user.id, sessionId)
    }

    // --- Posts & Feed ---
    suspend fun createPost(
        author: UserProfile,
        content: String,
        postType: PostType,
        mediaUris: List<String>,
        taggedFriends: List<UserProfile>,
        visibility: PostVisibility
    ) {
        val postId = "post_${UUID.randomUUID().toString().take(10)}"
        val entity = PostEntity(
            id = postId,
            authorId = author.id,
            authorName = author.fullName,
            authorAvatarUri = author.avatarUri,
            isAuthorCreator = author.isCreator,
            content = content.trim(),
            postType = postType.name,
            mediaUris = mediaUris,
            taggedFriendIds = taggedFriends.map { it.id },
            taggedFriendNames = taggedFriends.map { it.fullName },
            visibility = visibility.name,
            reactionsMap = emptyMap(),
            commentsCount = 0,
            sharesCount = 0,
            savedByUserIds = emptyList(),
            sharedFromAuthorName = null,
            createdAt = System.currentTimeMillis(),
            updatedAt = null
        )
        dao.upsertPost(entity)
        supabase?.let { api ->
            runCatching { api.upsertPost("Bearer ${SupabaseConfig.anonKey}", entity.toSupabaseDto()) }
        }
    }

    suspend fun editPost(postId: String, newContent: String, newVisibility: PostVisibility) {
        val post = dao.getPostById(postId) ?: return
        val updated = post.copy(
            content = newContent.trim(),
            visibility = newVisibility.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertPost(updated)
        supabase?.let { api ->
            runCatching { api.upsertPost("Bearer ${SupabaseConfig.anonKey}", updated.toSupabaseDto()) }
        }
    }

    suspend fun deletePost(postId: String) {
        dao.deletePostById(postId)
        supabase?.let { api ->
            runCatching { api.deletePost("Bearer ${SupabaseConfig.anonKey}", "eq.$postId") }
        }
    }

    suspend fun togglePostReaction(postId: String, userId: String, reaction: ReactionType) {
        val post = dao.getPostById(postId) ?: return
        val mutable = post.reactionsMap.toMutableMap()
        if (mutable[userId] == reaction.name) {
            mutable.remove(userId)
        } else {
            mutable[userId] = reaction.name
        }
        dao.upsertPost(post.copy(reactionsMap = mutable))
    }

    suspend fun toggleSavePost(postId: String, userId: String) {
        val post = dao.getPostById(postId) ?: return
        val mutable = post.savedByUserIds.toMutableList()
        if (mutable.contains(userId)) mutable.remove(userId) else mutable.add(userId)
        dao.upsertPost(post.copy(savedByUserIds = mutable))
    }

    suspend fun sharePost(originalPostId: String, sharer: UserProfile) {
        val original = dao.getPostById(originalPostId) ?: return
        dao.upsertPost(original.copy(sharesCount = original.sharesCount + 1))
        val shared = PostEntity(
            id = "post_${UUID.randomUUID().toString().take(10)}",
            authorId = sharer.id,
            authorName = sharer.fullName,
            authorAvatarUri = sharer.avatarUri,
            isAuthorCreator = sharer.isCreator,
            content = original.content,
            postType = original.postType,
            mediaUris = original.mediaUris,
            taggedFriendIds = emptyList(),
            taggedFriendNames = emptyList(),
            visibility = PostVisibility.PUBLIC.name,
            reactionsMap = emptyMap(),
            commentsCount = 0,
            sharesCount = 0,
            savedByUserIds = emptyList(),
            sharedFromAuthorName = original.authorName,
            createdAt = System.currentTimeMillis(),
            updatedAt = null
        )
        dao.upsertPost(shared)
    }

    suspend fun addComment(postId: String, author: UserProfile, content: String, parentCommentId: String? = null) {
        val comment = CommentEntity(
            id = "cmt_${UUID.randomUUID().toString().take(8)}",
            postId = postId,
            parentCommentId = parentCommentId,
            authorId = author.id,
            authorName = author.fullName,
            authorAvatarUri = author.avatarUri,
            content = content.trim(),
            createdAt = System.currentTimeMillis()
        )
        dao.upsertComment(comment)
        dao.getPostById(postId)?.let { post ->
            dao.upsertPost(post.copy(commentsCount = post.commentsCount + 1))
        }
    }

    // --- Stories ---
    suspend fun createStory(author: UserProfile, mediaUri: String, isVideo: Boolean, caption: String) {
        val now = System.currentTimeMillis()
        val story = StoryEntity(
            id = "story_${UUID.randomUUID().toString().take(8)}",
            authorId = author.id,
            authorName = author.fullName,
            authorAvatarUri = author.avatarUri,
            mediaUri = mediaUri,
            isVideo = isVideo,
            caption = caption.trim(),
            createdAt = now,
            expiresAt = now + 24L * 60 * 60 * 1000,
            viewerIds = emptyList(),
            viewerNames = emptyList(),
            reactionsMap = emptyMap()
        )
        dao.upsertStory(story)
        supabase?.let { api ->
            runCatching { api.upsertStory("Bearer ${SupabaseConfig.anonKey}", story.toSupabaseDto()) }
        }
    }

    suspend fun markStoryViewed(storyId: String, viewer: UserProfile) {
        val story = dao.getStoryById(storyId) ?: return
        if (story.authorId == viewer.id || story.viewerIds.contains(viewer.id)) return
        dao.upsertStory(
            story.copy(
                viewerIds = story.viewerIds + viewer.id,
                viewerNames = story.viewerNames + viewer.fullName
            )
        )
    }

    suspend fun reactToStory(storyId: String, userId: String, reaction: ReactionType) {
        val story = dao.getStoryById(storyId) ?: return
        val mutable = story.reactionsMap.toMutableMap()
        mutable[userId] = reaction.name
        dao.upsertStory(story.copy(reactionsMap = mutable))
    }

    suspend fun deleteStory(storyId: String) {
        dao.deleteStoryById(storyId)
        supabase?.let { api ->
            runCatching { api.deleteStory("Bearer ${SupabaseConfig.anonKey}", "eq.$storyId") }
        }
    }

    // --- Friends & Follows ---
    suspend fun sendFriendRequest(fromUserId: String, toUserId: String) {
        dao.upsertFriendRequest(
            FriendRequestEntity(
                id = "req_${fromUserId}_$toUserId",
                fromUserId = fromUserId,
                toUserId = toUserId,
                status = FriendRequestStatus.PENDING.name,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun respondToFriendRequest(requestId: String, accept: Boolean) {
        val all = dao.observeAllFriendRequests().first()
        val req = all.firstOrNull { it.id == requestId } ?: return
        val status = if (accept) FriendRequestStatus.ACCEPTED else FriendRequestStatus.DECLINED
        dao.upsertFriendRequest(req.copy(status = status.name))
        if (accept) {
            val now = System.currentTimeMillis()
            dao.upsertFriendEdge(FriendEdgeEntity(req.fromUserId, req.toUserId, now))
            dao.upsertFriendEdge(FriendEdgeEntity(req.toUserId, req.fromUserId, now))
        }
    }

    suspend fun removeFriend(userId: String, friendId: String) {
        dao.deleteFriendship(userId, friendId)
    }

    suspend fun toggleFollow(followerId: String, followingId: String, currentlyFollowing: Boolean) {
        if (currentlyFollowing) {
            dao.deleteFollowEdge(followerId, followingId)
        } else {
            dao.upsertFollowEdge(FollowEdgeEntity(followerId, followingId, System.currentTimeMillis()))
        }
    }

    // --- Mada Messenger ---
    suspend fun openOrCreateDirectConversation(currentUser: UserProfile, otherUser: UserProfile): String {
        val existing = dao.observeConversations().first().firstOrNull { conv ->
            !conv.isGroup &&
                conv.participantIds.contains(currentUser.id) &&
                conv.participantIds.contains(otherUser.id)
        }
        if (existing != null) return existing.id

        val convId = "conv_${UUID.randomUUID().toString().take(8)}"
        dao.upsertConversation(
            ConversationEntity(
                id = convId,
                title = otherUser.fullName,
                isGroup = false,
                participantIds = listOf(currentUser.id, otherUser.id),
                participantNames = listOf(currentUser.fullName, otherUser.fullName),
                avatarUri = otherUser.avatarUri,
                isOnline = otherUser.isOnline,
                lastMessagePreview = "Nouvelle conversation",
                lastMessageTime = System.currentTimeMillis(),
                unreadCount = 0
            )
        )
        return convId
    }

    suspend fun createGroupConversation(
        creator: UserProfile,
        groupTitle: String,
        members: List<UserProfile>
    ): String {
        val convId = "grp_${UUID.randomUUID().toString().take(8)}"
        val allParticipants = (listOf(creator) + members).distinctBy { it.id }
        val now = System.currentTimeMillis()
        dao.upsertConversation(
            ConversationEntity(
                id = convId,
                title = groupTitle.trim(),
                isGroup = true,
                participantIds = allParticipants.map { it.id },
                participantNames = allParticipants.map { it.fullName },
                avatarUri = null,
                isOnline = true,
                lastMessagePreview = "${creator.firstName} a créé le groupe",
                lastMessageTime = now,
                unreadCount = 0
            )
        )
        dao.upsertMessage(
            MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = convId,
                senderId = creator.id,
                senderName = creator.fullName,
                senderAvatarUri = creator.avatarUri,
                messageType = MessageType.TEXT.name,
                content = "Bienvenue dans le groupe ${groupTitle.trim()} !",
                attachmentUri = null,
                attachmentName = null,
                voiceDurationSec = 0,
                reactionsMap = emptyMap(),
                createdAt = now
            )
        )
        return convId
    }

    suspend fun sendMessage(
        conversationId: String,
        sender: UserProfile,
        messageType: MessageType,
        content: String,
        attachmentUri: String? = null,
        attachmentName: String? = null,
        voiceDurationSec: Int = 0
    ) {
        val now = System.currentTimeMillis()
        val msg = MessageEntity(
            id = "msg_${UUID.randomUUID().toString().take(10)}",
            conversationId = conversationId,
            senderId = sender.id,
            senderName = sender.fullName,
            senderAvatarUri = sender.avatarUri,
            messageType = messageType.name,
            content = content.trim(),
            attachmentUri = attachmentUri,
            attachmentName = attachmentName,
            voiceDurationSec = voiceDurationSec,
            reactionsMap = emptyMap(),
            createdAt = now
        )
        dao.upsertMessage(msg)
        dao.getConversationById(conversationId)?.let { conv ->
            val preview = when (messageType) {
                MessageType.PHOTO -> "📷 Photo"
                MessageType.VIDEO -> "🎥 Vidéo"
                MessageType.FILE -> "📎 ${attachmentName ?: "Fichier"}"
                MessageType.VOICE -> "🎤 Message vocal (${voiceDurationSec}s)"
                MessageType.STORY_REPLY -> "💬 Réponse story : ${content.take(36)}"
                MessageType.TEXT -> content.trim()
            }
            dao.upsertConversation(
                conv.copy(lastMessagePreview = preview, lastMessageTime = now, unreadCount = 0)
            )
        }
        supabase?.let { api ->
            runCatching { api.insertMessage("Bearer ${SupabaseConfig.anonKey}", msg.toSupabaseDto()) }
        }
    }

    suspend fun reactToMessage(messageId: String, userId: String, emoji: String) {
        val msg = dao.getMessageById(messageId) ?: return
        val mutable = msg.reactionsMap.toMutableMap()
        if (mutable[userId] == emoji) mutable.remove(userId) else mutable[userId] = emoji
        dao.upsertMessage(msg.copy(reactionsMap = mutable))
    }

    // --- Creator Monetization ---
    suspend fun sendCreatorTip(sender: UserProfile, creator: UserProfile, amountAriary: Long) {
        val now = System.currentTimeMillis()
        dao.upsertTransaction(
            TransactionEntity(
                id = "tx_tip_${UUID.randomUUID().toString().take(8)}",
                userId = creator.id,
                title = "Étoiles reçues de ${sender.fullName}",
                sourceType = "Étoiles",
                amountAriary = amountAriary,
                isCredit = true,
                status = "Confirmé",
                createdAt = now
            )
        )
    }

    suspend fun subscribeToCreator(subscriber: UserProfile, creator: UserProfile) {
        val now = System.currentTimeMillis()
        dao.upsertFollowEdge(FollowEdgeEntity(subscriber.id, creator.id, now))
        dao.upsertTransaction(
            TransactionEntity(
                id = "tx_sub_${UUID.randomUUID().toString().take(8)}",
                userId = creator.id,
                title = "Abonnement mensuel · ${subscriber.fullName}",
                sourceType = "Abonnement",
                amountAriary = 10_000L,
                isCredit = true,
                status = "Actif",
                createdAt = now
            )
        )
    }

    suspend fun requestPayout(
        userId: String,
        provider: PayoutProvider,
        accountNumber: String,
        amountAriary: Long
    ): RepoResult<Unit> {
        if (amountAriary < 5_000L) {
            return RepoResult.Error("Le montant minimum de retrait est de 5 000 Ar.")
        }
        val now = System.currentTimeMillis()
        dao.upsertPayout(
            PayoutEntity(
                id = "pay_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                provider = provider.name,
                accountNumber = accountNumber.trim(),
                amountAriary = amountAriary,
                status = "En cours (24h)",
                createdAt = now
            )
        )
        dao.upsertTransaction(
            TransactionEntity(
                id = "tx_pay_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                title = "Retrait ${provider.label} (${accountNumber.trim()})",
                sourceType = "Retrait",
                amountAriary = amountAriary,
                isCredit = false,
                status = "En traitement",
                createdAt = now
            )
        )
        return RepoResult.Success(Unit)
    }
}
