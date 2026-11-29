package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.*
import com.example.ui.MadaMainUiState
import com.example.ui.MadaSocialViewModel
import com.example.ui.components.MadaWindowSize
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.UserAvatar
import com.example.ui.formatRelativeTime
import com.example.ui.formatTimeOnly
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun MessengerScreen(
    uiState: MadaMainUiState,
    windowSize: MadaWindowSize,
    viewModel: MadaSocialViewModel
) {
    val me = uiState.currentUser ?: return
    val activeConv = uiState.conversations.firstOrNull { it.id == uiState.activeConversationId }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var lightboxMedia by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    if (windowSize != MadaWindowSize.EXPANDED && activeConv != null) {
        BackHandler {
            viewModel.selectConversation(null)
        }
    }

    if (windowSize == MadaWindowSize.EXPANDED) {
        Row(modifier = Modifier.fillMaxSize()) {
            ConversationListPane(
                conversations = uiState.conversations,
                selectedConvId = activeConv?.id,
                onSelect = { viewModel.selectConversation(it.id) },
                onNewChat = { showNewChatDialog = true },
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight()
            )
            VerticalDivider()
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (activeConv != null) {
                    ChatDetailPane(
                        conversation = activeConv,
                        messages = uiState.activeMessages,
                        currentUser = me,
                        showBack = false,
                        onBack = {},
                        onSendMessage = { type, content, uri, name, dur ->
                            viewModel.sendMessage(activeConv.id, type, content, uri, name, dur)
                        },
                        onReactMessage = { msgId, emoji -> viewModel.reactToMessage(msgId, emoji) },
                        onOpenMedia = { uri, isVideo -> lightboxMedia = uri to isVideo }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Sélectionnez une conversation Mada Messenger",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    } else {
        if (activeConv == null) {
            ConversationListPane(
                conversations = uiState.conversations,
                selectedConvId = null,
                onSelect = { viewModel.selectConversation(it.id) },
                onNewChat = { showNewChatDialog = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            ChatDetailPane(
                conversation = activeConv,
                messages = uiState.activeMessages,
                currentUser = me,
                showBack = true,
                onBack = { viewModel.selectConversation(null) },
                onSendMessage = { type, content, uri, name, dur ->
                    viewModel.sendMessage(activeConv.id, type, content, uri, name, dur)
                },
                onReactMessage = { msgId, emoji -> viewModel.reactToMessage(msgId, emoji) },
                onOpenMedia = { uri, isVideo -> lightboxMedia = uri to isVideo }
            )
        }
    }

    if (showNewChatDialog) {
        NewChatOrGroupDialog(
            users = uiState.allUsers.filter { it.id != me.id },
            onDismiss = { showNewChatDialog = false },
            onStartPrivateChat = { user ->
                viewModel.startChatWith(user) { }
                showNewChatDialog = false
            },
            onCreateGroup = { title, members ->
                viewModel.createGroupChat(title, members)
                showNewChatDialog = false
            }
        )
    }

    lightboxMedia?.let { (uri, isVideo) ->
        MediaLightboxDialog(uri = uri, isVideo = isVideo, onDismiss = { lightboxMedia = null })
    }
}

@Composable
private fun ConversationListPane(
    conversations: List<ChatConversation>,
    selectedConvId: String?,
    onSelect: (ChatConversation) -> Unit,
    onNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Mada Messenger",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Messages instantanés & groupes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalIconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("messenger_new_chat_button")
            ) {
                Icon(Icons.Outlined.AddComment, contentDescription = "Nouvelle conversation")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(conversations, key = { it.id }) { conv ->
                val isSelected = conv.id == selectedConvId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(conv) }
                        .testTag("conv_item_${conv.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatar(
                            name = conv.title,
                            avatarUri = conv.avatarUri,
                            size = 48.dp,
                            isOnline = conv.isOnline,
                            showOnlineDot = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = conv.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (conv.isGroup) {
                                        Icon(
                                            imageVector = Icons.Outlined.Groups,
                                            contentDescription = "Groupe",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = formatRelativeTime(conv.lastMessageTime),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = conv.lastMessagePreview,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatDetailPane(
    conversation: ChatConversation,
    messages: List<ChatMessage>,
    currentUser: UserProfile,
    showBack: Boolean,
    onBack: () -> Unit,
    onSendMessage: (
        type: MessageType,
        content: String,
        attachmentUri: String?,
        attachmentName: String?,
        voiceDurationSec: Int
    ) -> Unit,
    onReactMessage: (messageId: String, emoji: String) -> Unit,
    onOpenMedia: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordedFilePath by remember { mutableStateOf<String?>(null) }
    var playingMsgId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordingSeconds += 1
            }
        }
    }

    fun startVoiceRecording() {
        val outFile = File(context.cacheDir, "mada_voice_${System.currentTimeMillis()}.m4a")
        recordedFilePath = outFile.absolutePath
        runCatching {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            isRecording = true
        }.onFailure {
            // Fallback gracefully if hardware audio mic is unavailable in virtual environment
            recorder = null
            recordedFilePath = null
            isRecording = true
        }
    }

    fun stopAndSendVoiceRecording() {
        val duration = recordingSeconds.coerceAtLeast(1)
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        isRecording = false
        val uriStr = recordedFilePath?.let { Uri.fromFile(File(it)).toString() }
        onSendMessage(MessageType.VOICE, "Message vocal", uriStr, "vocal.m4a", duration)
        recordedFilePath = null
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecording()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendMessage(MessageType.PHOTO, "Photo partagée", uri.toString(), null, 0)
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendMessage(MessageType.VIDEO, "Vidéo partagée", uri.toString(), null, 0)
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var fileName = "Document"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    fileName = cursor.getString(idx)
                }
            }
            onSendMessage(MessageType.FILE, "Fichier partagé", uri.toString(), fileName, 0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Conversation Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour aux conversations")
                    }
                }
                UserAvatar(
                    name = conversation.title,
                    avatarUri = conversation.avatarUri,
                    size = 40.dp,
                    isOnline = conversation.isOnline,
                    showOnlineDot = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conversation.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (conversation.isGroup) {
                            "${conversation.participantNames.size} participants · En ligne"
                        } else if (conversation.isOnline) {
                            "En ligne maintenant"
                        } else {
                            "Hors ligne"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        HorizontalDivider()

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUser.id
                var showReactionMenu by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    if (!isMine && conversation.isGroup) {
                        Text(
                            text = msg.senderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                        )
                    }

                    Box {
                        Surface(
                            modifier = Modifier
                                .widthIn(max = 290.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { showReactionMenu = true },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                when (msg.messageType) {
                                    MessageType.PHOTO, MessageType.VIDEO -> {
                                        msg.attachmentUri?.let { uri ->
                                            MediaThumbnail(
                                                uri = uri,
                                                isVideo = msg.messageType == MessageType.VIDEO,
                                                contentDescription = msg.content,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(160.dp),
                                                onClick = { onOpenMedia(uri, msg.messageType == MessageType.VIDEO) }
                                            )
                                        }
                                        if (msg.content.isNotBlank()) {
                                            Text(msg.content, style = MaterialTheme.typography.bodyMedium, color = textColor)
                                        }
                                    }
                                    MessageType.FILE -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Outlined.InsertDriveFile, contentDescription = null, tint = textColor)
                                            Text(
                                                text = msg.attachmentName ?: "Fichier",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = textColor
                                            )
                                        }
                                    }
                                    MessageType.VOICE -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val uriStr = msg.attachmentUri
                                                    if (uriStr != null && playingMsgId != msg.id) {
                                                        playingMsgId = msg.id
                                                        runCatching {
                                                            MediaPlayer().apply {
                                                                setDataSource(context, Uri.parse(uriStr))
                                                                prepare()
                                                                setOnCompletionListener {
                                                                    playingMsgId = null
                                                                    release()
                                                                }
                                                                start()
                                                            }
                                                        }.onFailure { playingMsgId = null }
                                                    } else {
                                                        playingMsgId = null
                                                    }
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (playingMsgId == msg.id) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                    contentDescription = "Lire le message vocal",
                                                    tint = textColor
                                                )
                                            }
                                            Text(
                                                text = "Message vocal · ${msg.voiceDurationSec}s",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = textColor
                                            )
                                        }
                                    }
                                    MessageType.STORY_REPLY -> {
                                        Text(
                                            text = "Réponse à votre story :",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor.copy(alpha = 0.8f)
                                        )
                                        Text(msg.content, style = MaterialTheme.typography.bodyMedium, color = textColor)
                                    }
                                    MessageType.TEXT -> {
                                        Text(msg.content, style = MaterialTheme.typography.bodyMedium, color = textColor)
                                    }
                                }
                                Text(
                                    text = formatTimeOnly(msg.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.72f)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showReactionMenu,
                            onDismissRequest = { showReactionMenu = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("❤️", "👍", "😂", "😮", "😢").forEach { emoji ->
                                    Text(
                                        text = emoji,
                                        style = MaterialTheme.typography.titleLarge,
                                        modifier = Modifier
                                            .clickable {
                                                onReactMessage(msg.id, emoji)
                                                showReactionMenu = false
                                            }
                                            .padding(4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (msg.reactions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                text = msg.reactions.values.joinToString(" "),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        // Input Composer Bar
        Surface(color = MaterialTheme.colorScheme.surface) {
            if (isRecording) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = "Enregistrement vocal... ${recordingSeconds}s",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            runCatching {
                                recorder?.stop()
                                recorder?.release()
                            }
                            recorder = null
                            isRecording = false
                        }) {
                            Text("Annuler")
                        }
                        Button(onClick = { stopAndSendVoiceRecording() }) {
                            Text("Envoyer")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Outlined.Image, contentDescription = "Envoyer une photo", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }) {
                        Icon(Icons.Outlined.Videocam, contentDescription = "Envoyer une vidéo", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = "Envoyer un fichier", tint = MaterialTheme.colorScheme.primary)
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Message...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("messenger_message_input")
                    )

                    if (draft.isBlank()) {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    startVoiceRecording()
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Enregistrer un message vocal",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                onSendMessage(MessageType.TEXT, draft, null, null, 0)
                                draft = ""
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("messenger_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Envoyer le message",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewChatOrGroupDialog(
    users: List<UserProfile>,
    onDismiss: () -> Unit,
    onStartPrivateChat: (UserProfile) -> Unit,
    onCreateGroup: (title: String, members: List<UserProfile>) -> Unit
) {
    var isGroupMode by remember { mutableStateOf(false) }
    var groupTitle by remember { mutableStateOf("") }
    var selectedUsers by remember { mutableStateOf<List<UserProfile>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGroupMode) "Nouveau groupe" else "Nouvelle conversation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isGroupMode,
                        onClick = { isGroupMode = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Privée") }
                    SegmentedButton(
                        selected = isGroupMode,
                        onClick = { isGroupMode = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Groupe") }
                }

                if (isGroupMode) {
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        label = { Text("Nom du groupe") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(users, key = { it.id }) { user ->
                        val checked = selectedUsers.any { it.id == user.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!isGroupMode) {
                                        onStartPrivateChat(user)
                                    } else {
                                        selectedUsers = if (checked) {
                                            selectedUsers.filterNot { it.id == user.id }
                                        } else {
                                            selectedUsers + user
                                        }
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(
                                name = user.fullName,
                                avatarUri = user.avatarUri,
                                size = 36.dp,
                                isOnline = user.isOnline,
                                showOnlineDot = true
                            )
                            Text(
                                text = user.fullName,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (isGroupMode) {
                                Checkbox(checked = checked, onCheckedChange = null)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isGroupMode) {
                Button(
                    onClick = { onCreateGroup(groupTitle, selectedUsers) },
                    enabled = groupTitle.isNotBlank() && selectedUsers.isNotEmpty()
                ) {
                    Text("Créer le groupe")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
