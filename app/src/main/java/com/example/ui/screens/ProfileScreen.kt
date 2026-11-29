package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.remote.SupabaseSchemaSql
import com.example.model.Post
import com.example.model.UserProfile
import com.example.ui.MadaMainUiState
import com.example.ui.MadaSocialViewModel
import com.example.ui.components.CreatorBadge
import com.example.ui.components.UserAvatar
import com.example.ui.formatRelativeTime

private enum class ProfileTab(val label: String) {
    POSTS("Publications"),
    SAVED("Enregistrés"),
    SESSIONS("Sessions & Compte")
}

@Composable
fun ProfileScreen(
    uiState: MadaMainUiState,
    viewedUserId: String?,
    isDarkTheme: Boolean,
    viewModel: MadaSocialViewModel,
    onClearViewedUser: () -> Unit,
    onOpenChatWithUser: (UserProfile) -> Unit
) {
    val me = uiState.currentUser ?: return
    val targetUser = if (viewedUserId != null) {
        uiState.allUsers.firstOrNull { it.id == viewedUserId } ?: me
    } else {
        me
    }
    val isMe = targetUser.id == me.id

    if (!isMe) {
        BackHandler { onClearViewedUser() }
    }

    var selectedTab by remember(targetUser.id) { mutableStateOf(ProfileTab.POSTS) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSqlDialog by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var commentingPost by remember { mutableStateOf<Post?>(null) }
    var lightboxMedia by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val userPosts = remember(uiState.feedPosts, targetUser.id) {
        uiState.feedPosts.filter { it.authorId == targetUser.id }
    }
    val isFriend = remember(uiState.friends, targetUser.id) {
        uiState.friends.any { it.id == targetUser.id }
    }
    val isFollowing = remember(uiState.following, targetUser.id) {
        uiState.following.any { it.id == targetUser.id }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cover + Avatar Header
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (!targetUser.coverUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = targetUser.coverUri,
                                    contentDescription = "Photo de couverture de ${targetUser.fullName}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_mada_hero_cover),
                                    contentDescription = "Photo de couverture",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            if (!isMe) {
                                IconButton(
                                    onClick = onClearViewedUser,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Retour",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        UserAvatar(
                            name = targetUser.fullName,
                            avatarUri = targetUser.avatarUri,
                            size = 92.dp,
                            isOnline = targetUser.isOnline,
                            showOnlineDot = true,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp)
                                .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                        )
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = targetUser.fullName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (targetUser.isCreator) CreatorBadge()
                        }

                        if (targetUser.bio.isNotBlank()) {
                            Text(
                                text = targetUser.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(targetUser.city, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (targetUser.birthDate.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Outlined.Cake, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(targetUser.birthDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        // Email Verification Pill (own profile)
                        if (isMe) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AssistChip(
                                    onClick = { if (!targetUser.isEmailVerified) viewModel.verifyEmail() },
                                    label = {
                                        Text(
                                            if (targetUser.isEmailVerified) "Email vérifié ✓"
                                            else "Vérifier mon email (${targetUser.email})"
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (targetUser.isEmailVerified) Icons.Filled.VerifiedUser else Icons.Outlined.MarkEmailUnread,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }

                        // Stats Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatBlock("${userPosts.size}", "Publications")
                            StatBlock("${targetUser.followersCount}", "Abonnés")
                            StatBlock("${targetUser.followingCount}", "Abonnements")
                            if (isMe) {
                                StatBlock("${uiState.friends.size}", "Amis")
                            }
                        }

                        // Profile Action Buttons
                        if (isMe) {
                            Button(
                                onClick = { showEditProfile = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_edit_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Modifier le profil")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenChatWithUser(targetUser) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Message")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.toggleFollow(targetUser.id, isFollowing) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isFollowing) "Ne plus suivre" else "Suivre")
                                }
                                if (!isFriend) {
                                    FilledTonalButton(onClick = { viewModel.sendFriendRequest(targetUser.id) }) {
                                        Text("Ajouter")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isMe) {
                item {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        ProfileTab.entries.forEachIndexed { idx, tab ->
                            SegmentedButton(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                shape = SegmentedButtonDefaults.itemShape(idx, ProfileTab.entries.size),
                                modifier = Modifier.testTag("profile_tab_${tab.name.lowercase()}")
                            ) {
                                Text(tab.label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            when (if (isMe) selectedTab else ProfileTab.POSTS) {
                ProfileTab.POSTS -> {
                    if (userPosts.isEmpty()) {
                        item {
                            Text(
                                text = "Aucune publication pour le moment.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(userPosts, key = { it.id }) { post ->
                            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                                PostCard(
                                    post = post,
                                    currentUserId = me.id,
                                    onAuthorClick = {},
                                    onReactionSelected = { viewModel.toggleReaction(post.id, it) },
                                    onOpenComments = { commentingPost = post },
                                    onShare = { viewModel.sharePost(post.id) },
                                    onToggleSave = { viewModel.toggleSavePost(post.id) },
                                    onEditPost = { editingPost = post },
                                    onDeletePost = { viewModel.deletePost(post.id) },
                                    onTipCreator = { viewModel.sendCreatorTip(targetUser, 1_000L) },
                                    onOpenMedia = { uri, isVideo -> lightboxMedia = uri to isVideo }
                                )
                            }
                        }
                    }
                }

                ProfileTab.SAVED -> {
                    if (uiState.savedPosts.isEmpty()) {
                        item {
                            Text(
                                text = "Aucune publication enregistrée.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(uiState.savedPosts, key = { it.id }) { post ->
                            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                                PostCard(
                                    post = post,
                                    currentUserId = me.id,
                                    onAuthorClick = {},
                                    onReactionSelected = { viewModel.toggleReaction(post.id, it) },
                                    onOpenComments = { commentingPost = post },
                                    onShare = { viewModel.sharePost(post.id) },
                                    onToggleSave = { viewModel.toggleSavePost(post.id) },
                                    onEditPost = { editingPost = post },
                                    onDeletePost = { viewModel.deletePost(post.id) },
                                    onTipCreator = {},
                                    onOpenMedia = { uri, isVideo -> lightboxMedia = uri to isVideo }
                                )
                            }
                        }
                    }
                }

                ProfileTab.SESSIONS -> {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Appearance Card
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
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text("Mode sombre", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = if (isDarkTheme) "Thème Noir & Bleu activé" else "Thème Blanc & Bleu activé",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = isDarkTheme,
                                        onCheckedChange = { viewModel.toggleDarkTheme(isDarkTheme) },
                                        modifier = Modifier.testTag("profile_theme_switch")
                                    )
                                }
                            }

                            // Supabase Backend Status Card
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Backend Supabase", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = if (uiState.isSupabaseConfigured) {
                                            "Connecté à votre projet Supabase via Secrets."
                                        } else {
                                            "Mode local actif. Ajoutez SUPABASE_URL et SUPABASE_ANON_KEY dans le panneau Secrets pour synchroniser avec Supabase."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(onClick = { showSqlDialog = true }) {
                                        Text("Voir le schéma SQL Supabase")
                                    }
                                }
                            }

                            // Active Sessions Management
                            Text(
                                text = "Gestion des sessions (${uiState.sessions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            uiState.sessions.forEach { session ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Outlined.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${session.userName} · ${session.deviceName}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${session.platform} · ${if (session.isCurrentSession) "Session actuelle" else formatRelativeTime(session.lastActiveAt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!session.isCurrentSession) {
                                            TextButton(onClick = { viewModel.switchSession(session) }) {
                                                Text("Basculer")
                                            }
                                        }
                                        IconButton(onClick = { viewModel.revokeSession(session.id) }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Révoquer la session")
                                        }
                                    }
                                }
                            }

                            // Sign out & Delete Account
                            OutlinedButton(
                                onClick = { viewModel.signOut() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_signout_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Se déconnecter")
                            }

                            Button(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_delete_account_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Supprimer mon compte")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        EditProfileSheet(
            user = me,
            onDismiss = { showEditProfile = false },
            onSave = { fn, ln, bd, bio, city, avatar, cover ->
                viewModel.updateProfile(fn, ln, bd, bio, city, avatar, cover)
                showEditProfile = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Supprimer le compte ?") },
            text = {
                Text("Cette action est irréversible. Toutes vos publications et sessions seront définitivement supprimées.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirmer la suppression")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Annuler") }
            }
        )
    }

    if (showSqlDialog) {
        val clipboard = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showSqlDialog = false },
            title = { Text("Schéma SQL Supabase") },
            text = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.heightIn(max = 280.dp)
                ) {
                    LazyColumn(modifier = Modifier.padding(10.dp)) {
                        item {
                            Text(
                                text = SupabaseSchemaSql.FULL_SCHEMA_SQL,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(SupabaseSchemaSql.FULL_SCHEMA_SQL))
                    viewModel.showToast("SQL copié dans le presse-papiers")
                    showSqlDialog = false
                }) {
                    Text("Copier SQL")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSqlDialog = false }) { Text("Fermer") }
            }
        )
    }

    editingPost?.let { post ->
        CreateEditPostSheet(
            editingPost = post,
            availableFriends = emptyList(),
            onDismiss = { editingPost = null },
            onSubmitNew = { _, _, _, _, _ -> },
            onSubmitEdit = { id, content, vis -> viewModel.editPost(id, content, vis) }
        )
    }

    commentingPost?.let { post ->
        val comments by viewModel.observeComments(post.id).collectAsState(initial = emptyList())
        CommentsBottomSheet(
            post = post,
            comments = comments,
            onDismiss = { commentingPost = null },
            onAddComment = { text, parentId -> viewModel.addComment(post.id, text, parentId) }
        )
    }

    lightboxMedia?.let { (uri, isVideo) ->
        MediaLightboxDialog(uri = uri, isVideo = isVideo, onDismiss = { lightboxMedia = null })
    }
}

@Composable
private fun StatBlock(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSave: (
        firstName: String,
        lastName: String,
        birthDate: String,
        bio: String,
        city: String,
        avatarUri: String?,
        coverUri: String?
    ) -> Unit
) {
    var firstName by remember { mutableStateOf(user.firstName) }
    var lastName by remember { mutableStateOf(user.lastName) }
    var birthDate by remember { mutableStateOf(user.birthDate) }
    var bio by remember { mutableStateOf(user.bio) }
    var city by remember { mutableStateOf(user.city) }
    var avatarUri by remember { mutableStateOf(user.avatarUri) }
    var coverUri by remember { mutableStateOf(user.coverUri) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) avatarUri = uri.toString() }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) coverUri = uri.toString() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Modifier le profil", style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Photo de profil")
                }
                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Photo de couverture")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text("Prénom") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text("Nom") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = birthDate,
                onValueChange = { birthDate = it },
                label = { Text("Date de naissance") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("Ville / Région") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Biographie") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(firstName, lastName, birthDate, bio, city, avatarUri, coverUri) },
                enabled = firstName.isNotBlank() && lastName.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Enregistrer")
            }
        }
    }
}
