package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.UserProfile
import com.example.ui.MadaMainUiState
import com.example.ui.MadaSocialViewModel
import com.example.ui.components.CreatorBadge
import com.example.ui.components.UserAvatar

private enum class FriendsTab(val label: String) {
    DISCOVER("Découvrir"),
    MY_FRIENDS("Mes amis"),
    FOLLOWS("Abonnements")
}

@Composable
fun FriendsScreen(
    uiState: MadaMainUiState,
    viewModel: MadaSocialViewModel,
    onOpenUserProfile: (String) -> Unit,
    onOpenChatWithUser: (UserProfile) -> Unit
) {
    val me = uiState.currentUser ?: return
    var selectedTab by remember { mutableStateOf(FriendsTab.DISCOVER) }
    var searchQuery by remember { mutableStateOf("") }
    var showFollowersOnly by remember { mutableStateOf(false) }

    val query = searchQuery.trim().lowercase()
    val followingIds = remember(uiState.following) { uiState.following.map { it.id }.toSet() }
    val friendIds = remember(uiState.friends) { uiState.friends.map { it.id }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Rechercher des utilisateurs à Madagascar...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Effacer la recherche")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("friends_search_input")
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                FriendsTab.entries.forEachIndexed { idx, tab ->
                    val badgeCount = if (tab == FriendsTab.DISCOVER && uiState.incomingRequests.isNotEmpty()) {
                        " (${uiState.incomingRequests.size})"
                    } else if (tab == FriendsTab.MY_FRIENDS) {
                        " (${uiState.friends.size})"
                    } else ""
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(idx, FriendsTab.entries.size),
                        modifier = Modifier.testTag("friends_tab_${tab.name.lowercase()}")
                    ) {
                        Text("${tab.label}$badgeCount", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (query.isNotEmpty()) {
                val results = uiState.allUsers.filter { u ->
                    u.id != me.id && (
                        u.fullName.lowercase().contains(query) ||
                            u.city.lowercase().contains(query) ||
                            u.bio.lowercase().contains(query)
                        )
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Text(
                            text = "Résultats de recherche (${results.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(results, key = { it.id }) { user ->
                        val isFriend = friendIds.contains(user.id)
                        val isFollowing = followingIds.contains(user.id)
                        UserNetworkCard(
                            user = user,
                            subtitle = "${user.city} · ${user.followersCount} abonnés",
                            primaryActionLabel = if (isFriend) "Message" else "Ajouter",
                            onPrimaryAction = {
                                if (isFriend) onOpenChatWithUser(user)
                                else viewModel.sendFriendRequest(user.id)
                            },
                            secondaryActionLabel = if (isFollowing) "Abonné ✓" else "Suivre",
                            onSecondaryAction = { viewModel.toggleFollow(user.id, isFollowing) },
                            onCardClick = { onOpenUserProfile(user.id) }
                        )
                    }
                }
            } else {
                when (selectedTab) {
                    FriendsTab.DISCOVER -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            if (uiState.incomingRequests.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Demandes d'amitié (${uiState.incomingRequests.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(uiState.incomingRequests, key = { it.id }) { req ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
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
                                            UserAvatar(
                                                name = req.fromUser.fullName,
                                                avatarUri = req.fromUser.avatarUri,
                                                size = 52.dp,
                                                isOnline = req.fromUser.isOnline,
                                                showOnlineDot = true
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = req.fromUser.fullName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${req.mutualFriendsCount} amis en commun · ${req.fromUser.city}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { viewModel.respondToFriendRequest(req.id, true) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("accept_request_${req.id}"),
                                                        contentPadding = PaddingValues(vertical = 6.dp)
                                                    ) {
                                                        Text("Accepter")
                                                    }
                                                    OutlinedButton(
                                                        onClick = { viewModel.respondToFriendRequest(req.id, false) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("decline_request_${req.id}"),
                                                        contentPadding = PaddingValues(vertical = 6.dp)
                                                    ) {
                                                        Text("Refuser")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Suggestions d'amis",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (uiState.friendSuggestions.isEmpty()) {
                                item {
                                    Text(
                                        text = "Vous êtes déjà ami avec toute la communauté active !",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(uiState.friendSuggestions, key = { it.user.id }) { item ->
                                    UserNetworkCard(
                                        user = item.user,
                                        subtitle = "${item.mutualFriendsCount} amis en commun · ${item.user.city}",
                                        primaryActionLabel = if (item.hasPendingRequestFromMe) "Invitation envoyée" else "Ajouter ami",
                                        primaryEnabled = !item.hasPendingRequestFromMe,
                                        onPrimaryAction = { viewModel.sendFriendRequest(item.user.id) },
                                        secondaryActionLabel = if (item.isFollowing) "Ne plus suivre" else "Suivre",
                                        onSecondaryAction = { viewModel.toggleFollow(item.user.id, item.isFollowing) },
                                        onCardClick = { onOpenUserProfile(item.user.id) }
                                    )
                                }
                            }
                        }
                    }

                    FriendsTab.MY_FRIENDS -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            if (uiState.friends.isEmpty()) {
                                item {
                                    EmptyNetworkPlaceholder(
                                        title = "Aucun ami pour l'instant",
                                        subtitle = "Acceptez une demande ou envoyez une invitation dans Découvrir."
                                    )
                                }
                            } else {
                                items(uiState.friends, key = { it.id }) { friend ->
                                    UserNetworkCard(
                                        user = friend,
                                        subtitle = friend.city,
                                        primaryActionLabel = "Message",
                                        onPrimaryAction = { onOpenChatWithUser(friend) },
                                        secondaryActionLabel = "Retirer",
                                        onSecondaryAction = { viewModel.removeFriend(friend.id) },
                                        onCardClick = { onOpenUserProfile(friend.id) }
                                    )
                                }
                            }
                        }
                    }

                    FriendsTab.FOLLOWS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !showFollowersOnly,
                                    onClick = { showFollowersOnly = false },
                                    label = { Text("Abonnements (${uiState.following.size})") }
                                )
                                FilterChip(
                                    selected = showFollowersOnly,
                                    onClick = { showFollowersOnly = true },
                                    label = { Text("Abonnés (${uiState.followers.size})") }
                                )
                            }

                            val list = if (showFollowersOnly) uiState.followers else uiState.following
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                if (list.isEmpty()) {
                                    item {
                                        EmptyNetworkPlaceholder(
                                            title = if (showFollowersOnly) "Aucun abonné" else "Aucun abonnement",
                                            subtitle = "Suivez des créateurs malgaches pour voir leurs actualités."
                                        )
                                    }
                                } else {
                                    items(list, key = { it.id }) { user ->
                                        val amFollowing = followingIds.contains(user.id)
                                        UserNetworkCard(
                                            user = user,
                                            subtitle = "${user.followersCount} abonnés · ${user.city}",
                                            primaryActionLabel = if (amFollowing) "Ne plus suivre" else "Suivre",
                                            onPrimaryAction = { viewModel.toggleFollow(user.id, amFollowing) },
                                            secondaryActionLabel = "Message",
                                            onSecondaryAction = { onOpenChatWithUser(user) },
                                            onCardClick = { onOpenUserProfile(user.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserNetworkCard(
    user: UserProfile,
    subtitle: String,
    primaryActionLabel: String,
    primaryEnabled: Boolean = true,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String,
    onSecondaryAction: () -> Unit,
    onCardClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatar(
                    name = user.fullName,
                    avatarUri = user.avatarUri,
                    size = 48.dp,
                    isOnline = user.isOnline,
                    showOnlineDot = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(user.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (user.isCreator) CreatorBadge()
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPrimaryAction,
                    enabled = primaryEnabled,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Text(primaryActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Text(secondaryActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun EmptyNetworkPlaceholder(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PeopleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
