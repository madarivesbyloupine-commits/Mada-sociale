package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.*
import com.example.ui.MadaMainUiState
import com.example.ui.MadaSocialViewModel
import com.example.ui.components.MadaWindowSize
import com.example.ui.components.UserAvatar
import com.example.ui.formatAriary
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.MadaBlue
import com.example.ui.theme.MadaBlueDark

@Composable
fun FeedScreen(
    uiState: MadaMainUiState,
    windowSize: MadaWindowSize,
    viewModel: MadaSocialViewModel,
    onNavigateToProfile: (String) -> Unit,
    onNavigateToCreators: () -> Unit
) {
    val me = uiState.currentUser ?: return
    var showCreatePost by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var commentingPost by remember { mutableStateOf<Post?>(null) }
    var viewingStory by remember { mutableStateOf<Story?>(null) }
    var storyCaptionDialogUri by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var lightboxMedia by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var tippingCreator by remember { mutableStateOf<UserProfile?>(null) }

    val storyPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            storyCaptionDialogUri = uri.toString() to false
        }
    }

    val storyVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            storyCaptionDialogUri = uri.toString() to true
        }
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.Center
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 640.dp)
                .fillMaxHeight(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stories Carousel
            item {
                StoriesRow(
                    currentUser = me,
                    stories = uiState.activeStories,
                    onAddPhotoStory = {
                        storyPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAddVideoStory = {
                        storyVideoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onOpenStory = { story ->
                        viewModel.markStoryViewed(story.id)
                        viewingStory = story
                    }
                )
            }

            // Quick Post Composer Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCreatePost = true }
                        .testTag("feed_quick_composer"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatar(name = me.fullName, avatarUri = me.avatarUri, size = 42.dp)
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "Quoi de neuf, ${me.firstName} ?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                            )
                        }
                        IconButton(onClick = { showCreatePost = true }) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Nouvelle publication",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Personalized Feed Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FeedFilter.entries) { filter ->
                        FilterChip(
                            selected = uiState.feedFilter == filter,
                            onClick = { viewModel.setFeedFilter(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("feed_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // Feed Empty State or Posts
            if (uiState.feedPosts.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DynamicFeed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Aucune publication dans ce filtre",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Publiez un message ou explorez le fil Pour vous pour découvrir la communauté.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.feedPosts, key = { it.id }) { post ->
                    PostCard(
                        post = post,
                        currentUserId = me.id,
                        onAuthorClick = onNavigateToProfile,
                        onReactionSelected = { reaction -> viewModel.toggleReaction(post.id, reaction) },
                        onOpenComments = { commentingPost = post },
                        onShare = { viewModel.sharePost(post.id) },
                        onToggleSave = { viewModel.toggleSavePost(post.id) },
                        onEditPost = { editingPost = post },
                        onDeletePost = { viewModel.deletePost(post.id) },
                        onTipCreator = {
                            tippingCreator = uiState.allUsers.firstOrNull { it.id == post.authorId }
                        },
                        onOpenMedia = { uri, isVideo -> lightboxMedia = uri to isVideo }
                    )
                }
            }
        }

        // Expanded screen Supporting Pane (Desktop / Tablet landscape)
        if (windowSize == MadaWindowSize.EXPANDED) {
            Column(
                modifier = Modifier
                    .width(320.dp)
                    .fillMaxHeight()
                    .padding(end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.monetizationSummary?.let { summary ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToCreators() },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Stars, contentDescription = null, tint = CreatorGold)
                                Text("Studio Créateurs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = formatAriary(summary.availableBalanceAriary),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${summary.totalPostViews} vues · ${summary.activeSubscribersCount} abonnés",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Suggestions d'amis",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        uiState.friendSuggestions.take(4).forEach { suggestion ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                UserAvatar(
                                    name = suggestion.user.fullName,
                                    avatarUri = suggestion.user.avatarUri,
                                    size = 36.dp,
                                    isOnline = suggestion.user.isOnline,
                                    showOnlineDot = true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = suggestion.user.fullName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${suggestion.mutualFriendsCount} amis en commun",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { viewModel.sendFriendRequest(suggestion.user.id) },
                                    enabled = !suggestion.hasPendingRequestFromMe,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(if (suggestion.hasPendingRequestFromMe) "Envoyée" else "Ajouter")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Create / Edit Post Sheet
    if (showCreatePost || editingPost != null) {
        CreateEditPostSheet(
            editingPost = editingPost,
            availableFriends = uiState.friends.ifEmpty { uiState.allUsers.filter { it.id != me.id } },
            onDismiss = {
                showCreatePost = false
                editingPost = null
            },
            onSubmitNew = { content, type, media, tagged, visibility ->
                viewModel.createPost(content, type, media, tagged, visibility)
            },
            onSubmitEdit = { postId, content, visibility ->
                viewModel.editPost(postId, content, visibility)
            }
        )
    }

    // Comments Sheet
    commentingPost?.let { post ->
        val comments by viewModel.observeComments(post.id).collectAsState(initial = emptyList())
        CommentsBottomSheet(
            post = post,
            comments = comments,
            onDismiss = { commentingPost = null },
            onAddComment = { text, parentId ->
                viewModel.addComment(post.id, text, parentId)
            }
        )
    }

    // Story Viewer
    viewingStory?.let { story ->
        val latestStory = uiState.activeStories.firstOrNull { it.id == story.id } ?: story
        StoryViewerDialog(
            story = latestStory,
            currentUserId = me.id,
            onDismiss = { viewingStory = null },
            onReact = { r -> viewModel.reactToStory(latestStory.id, r) },
            onSendPrivateReply = { reply -> viewModel.sendPrivateStoryReply(latestStory, reply) },
            onDeleteStory = { viewModel.deleteStory(latestStory.id) }
        )
    }

    // Story Caption Prompt after picking photo/video
    storyCaptionDialogUri?.let { (uri, isVideo) ->
        var caption by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { storyCaptionDialogUri = null },
            title = { Text("Publier votre Story (24h)") },
            text = {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Légende (optionnel)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createStory(uri, isVideo, caption)
                    storyCaptionDialogUri = null
                }) {
                    Text("Publier")
                }
            },
            dismissButton = {
                TextButton(onClick = { storyCaptionDialogUri = null }) {
                    Text("Annuler")
                }
            }
        )
    }

    // Tip Creator Dialog
    tippingCreator?.let { creator ->
        AlertDialog(
            onDismissRequest = { tippingCreator = null },
            title = { Text("Soutenir ${creator.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Envoyez des Étoiles MADA SOCIAL pour encourager ce créateur :")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(500L, 1_000L, 5_000L).forEach { amount ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.sendCreatorTip(creator, amount)
                                    tippingCreator = null
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(formatAriary(amount), maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { tippingCreator = null }) { Text("Fermer") }
            }
        )
    }

    lightboxMedia?.let { (uri, isVideo) ->
        MediaLightboxDialog(uri = uri, isVideo = isVideo, onDismiss = { lightboxMedia = null })
    }
}

@Composable
private fun StoriesRow(
    currentUser: UserProfile,
    stories: List<Story>,
    onAddPhotoStory: () -> Unit,
    onAddVideoStory: () -> Unit,
    onOpenStory: (Story) -> Unit
) {
    var showTypeMenu by remember { mutableStateOf(false) }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Add Story Card
        item {
            Box {
                Surface(
                    modifier = Modifier
                        .width(104.dp)
                        .height(152.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showTypeMenu = true }
                        .testTag("add_story_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp)
                                .background(
                                    Brush.verticalGradient(listOf(MadaBlue, MadaBlueDark))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            UserAvatar(name = currentUser.fullName, avatarUri = currentUser.avatarUri, size = 48.dp)
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .offset(y = (-16).dp)
                                .size(30.dp)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Ajouter une story",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "Créer story",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }
                DropdownMenu(expanded = showTypeMenu, onDismissRequest = { showTypeMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Story Photo") },
                        leadingIcon = { Icon(Icons.Outlined.PhotoCamera, contentDescription = null) },
                        onClick = {
                            showTypeMenu = false
                            onAddPhotoStory()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Story Vidéo") },
                        leadingIcon = { Icon(Icons.Outlined.Videocam, contentDescription = null) },
                        onClick = {
                            showTypeMenu = false
                            onAddVideoStory()
                        }
                    )
                }
            }
        }

        items(stories, key = { it.id }) { story ->
            Surface(
                modifier = Modifier
                    .width(104.dp)
                    .height(152.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    .clickable { onOpenStory(story) }
                    .testTag("story_card_${story.id}"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = story.mediaUri,
                        contentDescription = "Story de ${story.authorName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.65f))
                                )
                            )
                    )
                    UserAvatar(
                        name = story.authorName,
                        avatarUri = story.authorAvatarUri,
                        size = 32.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    if (story.isVideo) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircle,
                            contentDescription = "Vidéo",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Text(
                        text = story.authorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}
