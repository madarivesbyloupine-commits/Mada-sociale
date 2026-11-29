package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.FollowEdgeEntity
import com.example.data.local.FriendEdgeEntity
import com.example.data.local.FriendRequestEntity
import com.example.data.repository.MadaSocialRepository
import com.example.data.repository.RepoResult
import com.example.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MadaMainUiState(
    val currentUser: UserProfile? = null,
    val isSupabaseConfigured: Boolean = false,
    val darkThemeOverride: Boolean? = null,
    val allUsers: List<UserProfile> = emptyList(),
    val feedFilter: FeedFilter = FeedFilter.PERSONALIZED,
    val feedPosts: List<Post> = emptyList(),
    val savedPosts: List<Post> = emptyList(),
    val activeStories: List<Story> = emptyList(),
    val incomingRequests: List<FriendRequestUi> = emptyList(),
    val friendSuggestions: List<FriendSuggestionUi> = emptyList(),
    val friends: List<UserProfile> = emptyList(),
    val followers: List<UserProfile> = emptyList(),
    val following: List<UserProfile> = emptyList(),
    val conversations: List<ChatConversation> = emptyList(),
    val activeConversationId: String? = null,
    val activeMessages: List<ChatMessage> = emptyList(),
    val sessions: List<UserSession> = emptyList(),
    val monetizationSummary: CreatorMonetizationSummary? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val authInfoMessage: String? = null,
    val toastMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MadaSocialViewModel(
    private val repository: MadaSocialRepository
) : ViewModel() {

    private val feedFilterFlow = MutableStateFlow(FeedFilter.PERSONALIZED)
    private val activeConvIdFlow = MutableStateFlow<String?>(null)
    private val authLoadingFlow = MutableStateFlow(false)
    private val authErrorFlow = MutableStateFlow<String?>(null)
    private val authInfoFlow = MutableStateFlow<String?>(null)
    private val toastFlow = MutableStateFlow<String?>(null)

    private val currentUserFlow: StateFlow<UserProfile?> = combine(
        repository.activeUserIdFlow,
        repository.allUsersFlow
    ) { activeId, users ->
        users.firstOrNull { it.id == activeId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val activeMessagesFlow: Flow<List<ChatMessage>> = activeConvIdFlow.flatMapLatest { convId ->
        if (convId == null) flowOf(emptyList()) else repository.observeMessages(convId)
    }

    private val monetizationFlow: Flow<CreatorMonetizationSummary?> = currentUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            combine(
                repository.observeTransactions(user.id),
                repository.observePayouts(user.id),
                repository.postsFlow
            ) { txs, payouts, posts ->
                val credits = txs.filter { it.isCredit }.sumOf { it.amountAriary }
                val debits = txs.filter { !it.isCredit }.sumOf { it.amountAriary }
                val balance = (credits - debits).coerceAtLeast(0L)
                val myPosts = posts.filter { it.authorId == user.id }
                val totalReactions = myPosts.sumOf { it.reactions.size }
                val estimatedViews = (myPosts.size * 1_450L) + (totalReactions * 240L) + (user.followersCount * 120L)
                val starsCount = txs.count { it.sourceType == "Étoiles" }
                val subsCount = txs.count { it.sourceType == "Abonnement" } + user.followersCount
                CreatorMonetizationSummary(
                    availableBalanceAriary = balance,
                    monthlyEarningsAriary = credits,
                    starsReceivedCount = starsCount,
                    activeSubscribersCount = subsCount,
                    totalPostViews = estimatedViews,
                    isMonetizationEligible = true,
                    transactions = txs,
                    payouts = payouts
                )
            }
        }
    }

    private data class CoreBundle(
        val currentUser: UserProfile?,
        val users: List<UserProfile>,
        val posts: List<Post>,
        val stories: List<Story>,
        val filter: FeedFilter
    )

    private data class SocialGraphBundle(
        val requests: List<FriendRequestEntity>,
        val friendEdges: List<FriendEdgeEntity>,
        val followEdges: List<FollowEdgeEntity>,
        val conversations: List<ChatConversation>,
        val activeConvId: String?,
        val messages: List<ChatMessage>
    )

    private data class MetaBundle(
        val darkTheme: Boolean?,
        val sessions: List<UserSession>,
        val monetization: CreatorMonetizationSummary?,
        val authLoading: Boolean,
        val authError: String?,
        val authInfo: String?,
        val toast: String?
    )

    private val coreFlow = combine(
        currentUserFlow,
        repository.allUsersFlow,
        repository.postsFlow,
        repository.observeStories(),
        feedFilterFlow
    ) { user, users, posts, stories, filter ->
        CoreBundle(user, users, posts, stories, filter)
    }

    private val socialGraphFlow = combine(
        repository.friendRequestsFlow,
        repository.friendEdgesFlow,
        repository.followEdgesFlow,
        repository.conversationsFlow,
        activeConvIdFlow,
        activeMessagesFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        SocialGraphBundle(
            requests = arr[0] as List<FriendRequestEntity>,
            friendEdges = arr[1] as List<FriendEdgeEntity>,
            followEdges = arr[2] as List<FollowEdgeEntity>,
            conversations = arr[3] as List<ChatConversation>,
            activeConvId = arr[4] as String?,
            messages = arr[5] as List<ChatMessage>
        )
    }

    private val metaFlow = combine(
        repository.darkThemeOverrideFlow,
        repository.sessionsFlow,
        monetizationFlow,
        authLoadingFlow,
        authErrorFlow,
        authInfoFlow,
        toastFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        MetaBundle(
            darkTheme = arr[0] as Boolean?,
            sessions = arr[1] as List<UserSession>,
            monetization = arr[2] as CreatorMonetizationSummary?,
            authLoading = arr[3] as Boolean,
            authError = arr[4] as String?,
            authInfo = arr[5] as String?,
            toast = arr[6] as String?
        )
    }

    val uiState: StateFlow<MadaMainUiState> = combine(
        coreFlow,
        socialGraphFlow,
        metaFlow
    ) { core, graph, meta ->
        val me = core.currentUser
        val userMap = core.users.associateBy { it.id }

        val myFriendIds = if (me == null) emptySet()
        else graph.friendEdges.filter { it.userId == me.id }.map { it.friendId }.toSet()

        val myFollowingIds = if (me == null) emptySet()
        else graph.followEdges.filter { it.followerId == me.id }.map { it.followingId }.toSet()

        val myFollowerIds = if (me == null) emptySet()
        else graph.followEdges.filter { it.followingId == me.id }.map { it.followerId }.toSet()

        val visiblePosts = core.posts.filter { post ->
            post.visibility == PostVisibility.PUBLIC || post.authorId == me?.id
        }

        val filteredFeed = when (core.filter) {
            FeedFilter.PERSONALIZED -> visiblePosts.sortedByDescending { post ->
                val affinityBoost = when {
                    post.authorId == me?.id -> 3_600_000L * 4
                    myFriendIds.contains(post.authorId) -> 3_600_000L * 3
                    myFollowingIds.contains(post.authorId) -> 3_600_000L * 2
                    else -> 0L
                }
                post.createdAt + affinityBoost + (post.reactions.size * 600_000L)
            }
            FeedFilter.FRIENDS -> visiblePosts.filter {
                it.authorId == me?.id || myFriendIds.contains(it.authorId)
            }
            FeedFilter.SAVED -> visiblePosts.filter {
                me != null && it.savedByUserIds.contains(me.id)
            }
            FeedFilter.CREATORS -> visiblePosts.filter { it.isAuthorCreator }
        }

        val savedPosts = if (me == null) emptyList()
        else visiblePosts.filter { it.savedByUserIds.contains(me.id) }

        val incomingRequests = if (me == null) emptyList()
        else graph.requests.filter {
            it.toUserId == me.id && it.status == FriendRequestStatus.PENDING.name
        }.mapNotNull { req ->
            val fromUser = userMap[req.fromUserId] ?: return@mapNotNull null
            val theirFriends = graph.friendEdges.filter { it.userId == fromUser.id }.map { it.friendId }.toSet()
            FriendRequestUi(
                id = req.id,
                fromUser = fromUser,
                toUserId = req.toUserId,
                mutualFriendsCount = myFriendIds.intersect(theirFriends).size,
                status = FriendRequestStatus.PENDING,
                createdAt = req.createdAt
            )
        }

        val pendingOutgoingToIds = if (me == null) emptySet()
        else graph.requests.filter {
            it.fromUserId == me.id && it.status == FriendRequestStatus.PENDING.name
        }.map { it.toUserId }.toSet()

        val suggestions = if (me == null) emptyList()
        else core.users.filter { u ->
            u.id != me.id && !myFriendIds.contains(u.id)
        }.map { u ->
            val theirFriends = graph.friendEdges.filter { it.userId == u.id }.map { it.friendId }.toSet()
            FriendSuggestionUi(
                user = u,
                mutualFriendsCount = myFriendIds.intersect(theirFriends).size,
                hasPendingRequestFromMe = pendingOutgoingToIds.contains(u.id),
                isFollowing = myFollowingIds.contains(u.id)
            )
        }

        MadaMainUiState(
            currentUser = me,
            isSupabaseConfigured = repository.isSupabaseConfigured,
            darkThemeOverride = meta.darkTheme,
            allUsers = core.users,
            feedFilter = core.filter,
            feedPosts = filteredFeed,
            savedPosts = savedPosts,
            activeStories = core.stories,
            incomingRequests = incomingRequests,
            friendSuggestions = suggestions,
            friends = myFriendIds.mapNotNull { userMap[it] },
            followers = myFollowerIds.mapNotNull { userMap[it] },
            following = myFollowingIds.mapNotNull { userMap[it] },
            conversations = graph.conversations,
            activeConversationId = graph.activeConvId,
            activeMessages = graph.messages,
            sessions = meta.sessions,
            monetizationSummary = meta.monetization,
            authLoading = meta.authLoading,
            authError = meta.authError,
            authInfoMessage = meta.authInfo,
            toastMessage = meta.toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MadaMainUiState(isSupabaseConfigured = repository.isSupabaseConfigured)
    )

    fun observeComments(postId: String): Flow<List<Comment>> = repository.observeComments(postId)

    fun clearAuthMessages() {
        authErrorFlow.value = null
        authInfoFlow.value = null
    }

    fun clearToast() {
        toastFlow.value = null
    }

    fun showToast(message: String) {
        toastFlow.value = message
    }

    fun toggleDarkTheme(currentlyDark: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(!currentlyDark) }
    }

    fun setFeedFilter(filter: FeedFilter) {
        feedFilterFlow.value = filter
    }

    // --- Auth ---
    fun signUp(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        birthDate: String,
        bio: String,
        avatarUri: String?,
        coverUri: String?
    ) {
        viewModelScope.launch {
            authLoadingFlow.value = true
            authErrorFlow.value = null
            when (val res = repository.signUp(firstName, lastName, email, password, birthDate, bio, avatarUri, coverUri)) {
                is RepoResult.Success -> {
                    authInfoFlow.value = "Compte créé avec succès ! Bienvenue sur MADA SOCIAL."
                }
                is RepoResult.Error -> {
                    authErrorFlow.value = res.message
                }
            }
            authLoadingFlow.value = false
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            authLoadingFlow.value = true
            authErrorFlow.value = null
            when (val res = repository.signIn(email, password)) {
                is RepoResult.Success -> {
                    toastFlow.value = "Bon retour, ${res.data.firstName} !"
                }
                is RepoResult.Error -> {
                    authErrorFlow.value = res.message
                }
            }
            authLoadingFlow.value = false
        }
    }

    fun recoverPassword(email: String) {
        viewModelScope.launch {
            authLoadingFlow.value = true
            authErrorFlow.value = null
            when (val res = repository.recoverPassword(email)) {
                is RepoResult.Success -> authInfoFlow.value = res.data
                is RepoResult.Error -> authErrorFlow.value = res.message
            }
            authLoadingFlow.value = false
        }
    }

    fun verifyEmail() {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.verifyEmail(me.id)
            toastFlow.value = "Adresse email vérifiée ✓"
        }
    }

    fun updateProfile(
        firstName: String,
        lastName: String,
        birthDate: String,
        bio: String,
        city: String,
        avatarUri: String?,
        coverUri: String?
    ) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.updateProfile(me.id, firstName, lastName, birthDate, bio, city, avatarUri, coverUri)
            toastFlow.value = "Profil mis à jour"
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOutCurrentSession()
            activeConvIdFlow.value = null
        }
    }

    fun switchSession(session: UserSession) {
        viewModelScope.launch {
            repository.switchSession(session)
            toastFlow.value = "Session basculée sur ${session.userName}"
        }
    }

    fun revokeSession(sessionId: String) {
        viewModelScope.launch {
            repository.revokeSession(sessionId)
            toastFlow.value = "Session déconnectée"
        }
    }

    fun deleteAccount() {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.deleteAccount(me.id)
            activeConvIdFlow.value = null
            toastFlow.value = "Compte supprimé définitivement."
        }
    }

    // --- Posts ---
    fun createPost(
        content: String,
        postType: PostType,
        mediaUris: List<String>,
        taggedFriends: List<UserProfile>,
        visibility: PostVisibility
    ) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.createPost(me, content, postType, mediaUris, taggedFriends, visibility)
            toastFlow.value = "Publication partagée !"
        }
    }

    fun editPost(postId: String, content: String, visibility: PostVisibility) {
        viewModelScope.launch {
            repository.editPost(postId, content, visibility)
            toastFlow.value = "Publication modifiée"
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
            toastFlow.value = "Publication supprimée"
        }
    }

    fun toggleReaction(postId: String, reaction: ReactionType) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch { repository.togglePostReaction(postId, me.id, reaction) }
    }

    fun toggleSavePost(postId: String) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.toggleSavePost(postId, me.id)
            toastFlow.value = "Enregistrements mis à jour"
        }
    }

    fun sharePost(postId: String) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.sharePost(postId, me)
            toastFlow.value = "Publication partagée sur votre profil"
        }
    }

    fun addComment(postId: String, content: String, parentCommentId: String? = null) {
        val me = uiState.value.currentUser ?: return
        if (content.isBlank()) return
        viewModelScope.launch { repository.addComment(postId, me, content, parentCommentId) }
    }

    // --- Stories ---
    fun createStory(mediaUri: String, isVideo: Boolean, caption: String) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.createStory(me, mediaUri, isVideo, caption)
            toastFlow.value = "Story publiée (visible 24h)"
        }
    }

    fun markStoryViewed(storyId: String) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch { repository.markStoryViewed(storyId, me) }
    }

    fun reactToStory(storyId: String, reaction: ReactionType) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.reactToStory(storyId, me.id, reaction)
            toastFlow.value = "Réaction envoyée ${reaction.emoji}"
        }
    }

    fun sendPrivateStoryReply(story: Story, replyText: String) {
        val me = uiState.value.currentUser ?: return
        val author = uiState.value.allUsers.firstOrNull { it.id == story.authorId } ?: return
        if (replyText.isBlank()) return
        viewModelScope.launch {
            val convId = repository.openOrCreateDirectConversation(me, author)
            repository.sendMessage(
                conversationId = convId,
                sender = me,
                messageType = MessageType.STORY_REPLY,
                content = replyText,
                attachmentUri = story.mediaUri
            )
            toastFlow.value = "Réponse envoyée à ${author.firstName} dans Mada Messenger"
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            repository.deleteStory(storyId)
            toastFlow.value = "Story supprimée"
        }
    }

    // --- Friends & Follows ---
    fun sendFriendRequest(toUserId: String) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.sendFriendRequest(me.id, toUserId)
            toastFlow.value = "Invitation d'amitié envoyée"
        }
    }

    fun respondToFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            repository.respondToFriendRequest(requestId, accept)
            toastFlow.value = if (accept) "Demande d'amitié acceptée ✓" else "Demande refusée"
        }
    }

    fun removeFriend(friendId: String) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.removeFriend(me.id, friendId)
            toastFlow.value = "Ami retiré de votre liste"
        }
    }

    fun toggleFollow(targetUserId: String, currentlyFollowing: Boolean) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.toggleFollow(me.id, targetUserId, currentlyFollowing)
            toastFlow.value = if (currentlyFollowing) "Vous ne suivez plus cet utilisateur" else "Vous suivez maintenant cet utilisateur"
        }
    }

    // --- Mada Messenger ---
    fun selectConversation(conversationId: String?) {
        activeConvIdFlow.value = conversationId
    }

    fun startChatWith(otherUser: UserProfile, onOpened: (String) -> Unit) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val convId = repository.openOrCreateDirectConversation(me, otherUser)
            activeConvIdFlow.value = convId
            onOpened(convId)
        }
    }

    fun createGroupChat(title: String, members: List<UserProfile>) {
        val me = uiState.value.currentUser ?: return
        if (title.isBlank() || members.isEmpty()) return
        viewModelScope.launch {
            val convId = repository.createGroupConversation(me, title, members)
            activeConvIdFlow.value = convId
            toastFlow.value = "Groupe \"$title\" créé !"
        }
    }

    fun sendMessage(
        conversationId: String,
        messageType: MessageType,
        content: String,
        attachmentUri: String? = null,
        attachmentName: String? = null,
        voiceDurationSec: Int = 0
    ) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.sendMessage(
                conversationId = conversationId,
                sender = me,
                messageType = messageType,
                content = content,
                attachmentUri = attachmentUri,
                attachmentName = attachmentName,
                voiceDurationSec = voiceDurationSec
            )
        }
    }

    fun reactToMessage(messageId: String, emoji: String) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch { repository.reactToMessage(messageId, me.id, emoji) }
    }

    // --- Creator Monetization ---
    fun sendCreatorTip(creator: UserProfile, amountAriary: Long) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.sendCreatorTip(me, creator, amountAriary)
            toastFlow.value = "Vous avez envoyé ${formatAriary(amountAriary)} d'étoiles à ${creator.firstName} !"
        }
    }

    fun subscribeToCreator(creator: UserProfile) {
        val me = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.subscribeToCreator(me, creator)
            toastFlow.value = "Abonnement créateur activé pour ${creator.fullName} !"
        }
    }

    fun requestPayout(provider: PayoutProvider, accountNumber: String, amountAriary: Long) {
        val me = uiState.value.currentUser ?: return
        val available = uiState.value.monetizationSummary?.availableBalanceAriary ?: 0L
        if (amountAriary > available) {
            toastFlow.value = "Solde insuffisant pour ce retrait."
            return
        }
        viewModelScope.launch {
            when (val res = repository.requestPayout(me.id, provider, accountNumber, amountAriary)) {
                is RepoResult.Success -> toastFlow.value = "Demande de retrait ${provider.label} enregistrée ✓"
                is RepoResult.Error -> toastFlow.value = res.message
            }
        }
    }
}

class MadaViewModelFactory(
    private val repository: MadaSocialRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MadaSocialViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MadaSocialViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
