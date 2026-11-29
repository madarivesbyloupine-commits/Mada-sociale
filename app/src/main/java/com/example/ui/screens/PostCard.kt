package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.CreatorBadge
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.UserAvatar
import com.example.ui.formatRelativeTime
import com.example.ui.theme.CreatorGold

@Composable
fun PostCard(
    post: Post,
    currentUserId: String,
    onAuthorClick: (String) -> Unit,
    onReactionSelected: (ReactionType) -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onToggleSave: () -> Unit,
    onEditPost: () -> Unit,
    onDeletePost: () -> Unit,
    onTipCreator: () -> Unit,
    onOpenMedia: (String, Boolean) -> Unit
) {
    val myReaction = post.reactions[currentUserId]
    val isSaved = post.savedByUserIds.contains(currentUserId)
    val isMine = post.authorId == currentUserId
    var showReactionsBar by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (!post.sharedFromAuthorName.isNullOrBlank()) {
                Row(
                    modifier = Modifier.padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Partagé depuis ${post.sharedFromAuthorName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAuthorClick(post.authorId) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatar(
                        name = post.authorName,
                        avatarUri = post.authorAvatarUri,
                        size = 44.dp
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (post.isAuthorCreator) {
                                CreatorBadge()
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatRelativeTime(post.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (post.updatedAt != null) {
                                Text(
                                    text = "· Modifié",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (post.visibility == PostVisibility.PUBLIC) Icons.Outlined.Public else Icons.Outlined.Lock,
                                contentDescription = post.visibility.label,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_post_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) "Retirer des enregistrements" else "Enregistrer la publication",
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("post_menu_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Options de publication"
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        if (isMine) {
                            DropdownMenuItem(
                                text = { Text("Modifier la publication") },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onEditPost()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Supprimer la publication", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onDeletePost()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (isSaved) "Retirer des enregistrés" else "Enregistrer") },
                            leadingIcon = { Icon(Icons.Outlined.BookmarkBorder, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onToggleSave()
                            }
                        )
                    }
                }
            }

            // Tagged friends chips
            if (post.taggedFriendNames.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalOffer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "avec ${post.taggedFriendNames.joinToString(", ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Content
            if (post.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = post.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Media (Photo, Video, Album)
            if (post.mediaUris.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                when (post.postType) {
                    PostType.ALBUM if post.mediaUris.size > 1 -> {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(post.mediaUris) { uri ->
                                MediaThumbnail(
                                    uri = uri,
                                    isVideo = false,
                                    contentDescription = "Photo de l'album",
                                    modifier = Modifier
                                        .width(230.dp)
                                        .height(180.dp),
                                    onClick = { onOpenMedia(uri, false) }
                                )
                            }
                        }
                    }
                    else -> {
                        val isVideo = post.postType == PostType.VIDEO
                        MediaThumbnail(
                            uri = post.mediaUris.first(),
                            isVideo = isVideo,
                            contentDescription = if (isVideo) "Vidéo publiée" else "Photo publiée",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            onClick = { onOpenMedia(post.mediaUris.first(), isVideo) }
                        )
                    }
                }
            }

            // Reaction Summary Row
            if (post.reactions.isNotEmpty() || post.commentsCount > 0 || post.sharesCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val distinctEmojis = post.reactions.values.distinct().take(3).joinToString("") { it.emoji }
                    Text(
                        text = if (post.reactions.isNotEmpty()) "$distinctEmojis ${post.reactions.size}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = buildString {
                            if (post.commentsCount > 0) append("${post.commentsCount} commentaires")
                            if (post.commentsCount > 0 && post.sharesCount > 0) append(" · ")
                            if (post.sharesCount > 0) append("${post.sharesCount} partages")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Interactive 5-Reaction Selector Bar
            AnimatedVisibility(visible = showReactionsBar) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ReactionType.entries.forEach { reaction ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onReactionSelected(reaction)
                                        showReactionsBar = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(reaction.emoji, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = reaction.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (myReaction == reaction) reaction.tint else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showReactionsBar = !showReactionsBar },
                    modifier = Modifier.testTag("react_btn_${post.id}")
                ) {
                    if (myReaction != null) {
                        Text(myReaction.emoji)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(myReaction.label, color = myReaction.tint)
                    } else {
                        Icon(Icons.Outlined.ThumbUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Réagir")
                    }
                }

                TextButton(
                    onClick = onOpenComments,
                    modifier = Modifier.testTag("comment_btn_${post.id}")
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Commenter")
                }

                TextButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_btn_${post.id}")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Partager")
                }

                if (post.isAuthorCreator && !isMine) {
                    IconButton(
                        onClick = onTipCreator,
                        modifier = Modifier.testTag("tip_btn_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stars,
                            contentDescription = "Soutenir le créateur avec des étoiles",
                            tint = CreatorGold
                        )
                    }
                }
            }
        }
    }
}
