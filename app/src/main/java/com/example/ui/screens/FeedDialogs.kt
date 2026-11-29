package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.*
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.UserAvatar
import com.example.ui.formatRelativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditPostSheet(
    editingPost: Post?,
    availableFriends: List<UserProfile>,
    onDismiss: () -> Unit,
    onSubmitNew: (
        content: String,
        postType: PostType,
        mediaUris: List<String>,
        taggedFriends: List<UserProfile>,
        visibility: PostVisibility
    ) -> Unit,
    onSubmitEdit: (postId: String, content: String, visibility: PostVisibility) -> Unit
) {
    var content by remember(editingPost) { mutableStateOf(editingPost?.content ?: "") }
    var postType by remember(editingPost) { mutableStateOf(editingPost?.postType ?: PostType.TEXT) }
    var mediaUris by remember(editingPost) { mutableStateOf(editingPost?.mediaUris ?: emptyList()) }
    var visibility by remember(editingPost) { mutableStateOf(editingPost?.visibility ?: PostVisibility.PUBLIC) }
    var selectedFriends by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var showTagFriends by remember { mutableStateOf(false) }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            postType = PostType.PHOTO
            mediaUris = listOf(uri.toString())
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            postType = PostType.VIDEO
            mediaUris = listOf(uri.toString())
        }
    }

    val albumPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            postType = if (uris.size > 1) PostType.ALBUM else PostType.PHOTO
            mediaUris = uris.map { it.toString() }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingPost != null) "Modifier la publication" else "Créer une publication",
                    style = MaterialTheme.typography.titleLarge
                )
                FilterChip(
                    selected = visibility == PostVisibility.PRIVATE,
                    onClick = {
                        visibility = if (visibility == PostVisibility.PUBLIC) PostVisibility.PRIVATE else PostVisibility.PUBLIC
                    },
                    label = { Text(visibility.label) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (visibility == PostVisibility.PUBLIC) Icons.Outlined.Public else Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("Partagez une nouvelle avec Madagascar et le monde...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_composer_input")
            )

            if (editingPost == null) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        AssistChip(
                            onClick = {
                                singlePhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            label = { Text("Photo") },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            label = { Text("Vidéo") },
                            leadingIcon = { Icon(Icons.Outlined.Videocam, contentDescription = null) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                albumPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            label = { Text("Album") },
                            leadingIcon = { Icon(Icons.Outlined.Collections, contentDescription = null) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { showTagFriends = !showTagFriends },
                            label = {
                                Text(
                                    if (selectedFriends.isEmpty()) "Identifier des amis"
                                    else "Identifiés (${selectedFriends.size})"
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.PersonAddAlt, contentDescription = null) }
                        )
                    }
                }

                if (showTagFriends && availableFriends.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableFriends) { friend ->
                            val isSelected = selectedFriends.any { it.id == friend.id }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedFriends = if (isSelected) {
                                        selectedFriends.filterNot { it.id == friend.id }
                                    } else {
                                        selectedFriends + friend
                                    }
                                },
                                label = { Text(friend.fullName) }
                            )
                        }
                    }
                }

                if (mediaUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(mediaUris) { uri ->
                            Box {
                                MediaThumbnail(
                                    uri = uri,
                                    isVideo = postType == PostType.VIDEO,
                                    contentDescription = "Aperçu média",
                                    modifier = Modifier.size(90.dp)
                                )
                                IconButton(
                                    onClick = {
                                        mediaUris = mediaUris.filterNot { it == uri }
                                        if (mediaUris.isEmpty()) postType = PostType.TEXT
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Retirer le média",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (editingPost != null) {
                        onSubmitEdit(editingPost.id, content, visibility)
                    } else if (content.isNotBlank() || mediaUris.isNotEmpty()) {
                        onSubmitNew(content, postType, mediaUris, selectedFriends, visibility)
                    }
                    onDismiss()
                },
                enabled = content.isNotBlank() || mediaUris.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("post_publish_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (editingPost != null) "Enregistrer les modifications" else "Publier")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    comments: List<Comment>,
    onDismiss: () -> Unit,
    onAddComment: (content: String, parentCommentId: String?) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<Comment?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "Commentaires (${post.commentsCount})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Soyez le premier à commenter cette publication.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(comments, key = { it.id }) { comment ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CommentItemRow(
                                comment = comment,
                                onReplyClick = { replyingTo = comment }
                            )
                            comment.replies.forEach { reply ->
                                Row(modifier = Modifier.padding(start = 36.dp)) {
                                    CommentItemRow(
                                        comment = reply,
                                        onReplyClick = { replyingTo = comment }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (replyingTo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Réponse à ${replyingTo?.authorName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { replyingTo = null }) {
                        Text("Annuler")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Écrire un commentaire...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_field")
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onAddComment(draft, replyingTo?.id)
                            draft = ""
                            replyingTo = null
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("comment_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Envoyer le commentaire",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentItemRow(
    comment: Comment,
    onReplyClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        UserAvatar(name = comment.authorName, avatarUri = comment.authorAvatarUri, size = 34.dp)
        Column(modifier = Modifier.weight(1f)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = comment.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = comment.content,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Row(
                modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatRelativeTime(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Répondre",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onReplyClick() }
                )
            }
        }
    }
}

@Composable
fun StoryViewerDialog(
    story: Story,
    currentUserId: String,
    onDismiss: () -> Unit,
    onReact: (ReactionType) -> Unit,
    onSendPrivateReply: (String) -> Unit,
    onDeleteStory: () -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    var showViewers by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (story.isVideo) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.parse(story.mediaUri))
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = story.mediaUri,
                    contentDescription = "Story de ${story.authorName}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatar(name = story.authorName, avatarUri = story.authorAvatarUri, size = 38.dp)
                    Column {
                        Text(
                            text = story.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatRelativeTime(story.createdAt)} · Visible 24h",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
                Row {
                    if (story.authorId == currentUserId) {
                        IconButton(onClick = {
                            onDeleteStory()
                            onDismiss()
                        }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Supprimer la story", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Fermer la story", tint = Color.White)
                    }
                }
            }

            // Bottom overlay: caption, viewers, reactions, private reply
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (story.caption.isNotBlank()) {
                    Text(
                        text = story.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showViewers = !showViewers }) {
                        Icon(Icons.Outlined.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Spectateurs (${story.viewerIds.size})", color = Color.White)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ReactionType.LIKE, ReactionType.LOVE, ReactionType.HAHA).forEach { r ->
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.clickable { onReact(r) }
                            ) {
                                Text(r.emoji, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }

                if (showViewers) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(
                                text = "Vues par :",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (story.viewerNames.isEmpty()) "Aucun spectateur pour l'instant"
                                else story.viewerNames.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                if (story.authorId != currentUserId) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = { Text("Répondre en privé...", color = Color.White.copy(alpha = 0.7f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (replyText.isNotBlank()) {
                                    onSendPrivateReply(replyText)
                                    replyText = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Envoyer la réponse", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaLightboxDialog(
    uri: String,
    isVideo: Boolean,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            if (isVideo) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.parse(uri))
                            start()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                )
            } else {
                AsyncImage(
                    model = uri,
                    contentDescription = "Aperçu plein écran",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Fermer l'aperçu", tint = Color.White)
            }
        }
    }
}
