package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.R

@Database(
    entities = [
        UserProfileEntity::class,
        UserSessionEntity::class,
        PostEntity::class,
        CommentEntity::class,
        StoryEntity::class,
        FriendRequestEntity::class,
        FriendEdgeEntity::class,
        FollowEdgeEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        TransactionEntity::class,
        PayoutEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(MadaTypeConverters::class)
abstract class MadaDatabase : RoomDatabase() {
    abstract fun madaDao(): MadaDao

    companion object {
        @Volatile
        private var INSTANCE: MadaDatabase? = null

        fun getInstance(context: Context): MadaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MadaDatabase::class.java,
                    "mada_social_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun drawableUri(context: Context, resId: Int): String =
            "android.resource://${context.packageName}/$resId"

        suspend fun seedCommunityDirectoryIfEmpty(context: Context, db: MadaDatabase) {
            val dao = db.madaDao()
            if (dao.countUsers() > 0) return

            val now = System.currentTimeMillis()
            val hour = 3_600_000L
            val coverUri = drawableUri(context, R.drawable.img_mada_hero_cover)
            val baobabUri = drawableUri(context, R.drawable.img_baobab_sunset)
            val lagoonUri = drawableUri(context, R.drawable.img_nosy_be_lagoon)
            val tanaUri = drawableUri(context, R.drawable.img_tana_skyline)

            val users = listOf(
                UserProfileEntity(
                    id = "user_feno",
                    firstName = "Feno",
                    lastName = "Rakoto",
                    email = "feno.rakoto@madasocial.mg",
                    passwordHash = "mada2026",
                    birthDate = "14/05/1997",
                    bio = "Photographe & créateur digital à Antananarivo. Je capture les merveilles de Madagascar 🇲🇬",
                    avatarUri = tanaUri,
                    coverUri = coverUri,
                    city = "Antananarivo, Madagascar",
                    isEmailVerified = true,
                    isCreator = true,
                    isOnline = true,
                    createdAt = now - 30 * 24 * hour
                ),
                UserProfileEntity(
                    id = "user_niaina",
                    firstName = "Niaina",
                    lastName = "Rasoa",
                    email = "niaina.rasoa@madasocial.mg",
                    passwordHash = "mada2026",
                    birthDate = "22/09/1999",
                    bio = "Vlogueuse voyage à Nosy Be & créatrice de contenu tourisme durable.",
                    avatarUri = lagoonUri,
                    coverUri = baobabUri,
                    city = "Nosy Be, Madagascar",
                    isEmailVerified = true,
                    isCreator = true,
                    isOnline = true,
                    createdAt = now - 25 * 24 * hour
                ),
                UserProfileEntity(
                    id = "user_tsiry",
                    firstName = "Tsiry",
                    lastName = "Andria",
                    email = "tsiry.andria@madasocial.mg",
                    passwordHash = "mada2026",
                    birthDate = "03/11/1995",
                    bio = "Développeur mobile & musicien indépendant à Toamasina.",
                    avatarUri = baobabUri,
                    coverUri = coverUri,
                    city = "Toamasina, Madagascar",
                    isEmailVerified = true,
                    isCreator = true,
                    isOnline = false,
                    createdAt = now - 20 * 24 * hour
                ),
                UserProfileEntity(
                    id = "user_miora",
                    firstName = "Miora",
                    lastName = "Rabe",
                    email = "miora.rabe@madasocial.mg",
                    passwordHash = "mada2026",
                    birthDate = "19/02/2000",
                    bio = "Artisane & entrepreneure créative à Fianarantsoa. Passionnée de culture malgache.",
                    avatarUri = null,
                    coverUri = tanaUri,
                    city = "Fianarantsoa, Madagascar",
                    isEmailVerified = true,
                    isCreator = false,
                    isOnline = true,
                    createdAt = now - 15 * 24 * hour
                ),
                UserProfileEntity(
                    id = "user_lanto",
                    firstName = "Lanto",
                    lastName = "Randria",
                    email = "lanto.randria@madasocial.mg",
                    passwordHash = "mada2026",
                    birthDate = "08/07/1998",
                    bio = "Producteur podcast & analyste tech à Mahajanga.",
                    avatarUri = null,
                    coverUri = lagoonUri,
                    city = "Mahajanga, Madagascar",
                    isEmailVerified = true,
                    isCreator = true,
                    isOnline = true,
                    createdAt = now - 10 * 24 * hour
                )
            )
            dao.upsertUsers(users)

            // Mutual connections among community members for mutual friend calculations
            dao.upsertFriendEdges(
                listOf(
                    FriendEdgeEntity("user_feno", "user_niaina", now - 20 * hour),
                    FriendEdgeEntity("user_niaina", "user_feno", now - 20 * hour),
                    FriendEdgeEntity("user_feno", "user_tsiry", now - 18 * hour),
                    FriendEdgeEntity("user_tsiry", "user_feno", now - 18 * hour),
                    FriendEdgeEntity("user_niaina", "user_miora", now - 16 * hour),
                    FriendEdgeEntity("user_miora", "user_niaina", now - 16 * hour)
                )
            )

            dao.upsertFollowEdges(
                listOf(
                    FollowEdgeEntity("user_niaina", "user_feno", now - 15 * hour),
                    FollowEdgeEntity("user_tsiry", "user_feno", now - 14 * hour),
                    FollowEdgeEntity("user_miora", "user_niaina", now - 12 * hour)
                )
            )

            val posts = listOf(
                PostEntity(
                    id = "post_1",
                    authorId = "user_feno",
                    authorName = "Feno Rakoto",
                    authorAvatarUri = tanaUri,
                    isAuthorCreator = true,
                    content = "Coucher de soleil magique sur l'Allée des Baobabs ce soir. Madagascar a une lumière incomparable quand le ciel passe du doré au bleu nuit.",
                    postType = "PHOTO",
                    mediaUris = listOf(baobabUri),
                    taggedFriendIds = listOf("user_niaina"),
                    taggedFriendNames = listOf("Niaina Rasoa"),
                    visibility = "PUBLIC",
                    reactionsMap = mapOf("user_niaina" to "LOVE", "user_tsiry" to "LIKE", "user_miora" to "LOVE"),
                    commentsCount = 2,
                    sharesCount = 4,
                    savedByUserIds = emptyList(),
                    sharedFromAuthorName = null,
                    createdAt = now - 2 * hour,
                    updatedAt = null
                ),
                PostEntity(
                    id = "post_2",
                    authorId = "user_niaina",
                    authorName = "Niaina Rasoa",
                    authorAvatarUri = lagoonUri,
                    isAuthorCreator = true,
                    content = "Mini album de notre traversée matinale en pirogue sur le lagon turquoise de Nosy Be. Merci à toute la communauté pour vos étoiles et votre soutien !",
                    postType = "ALBUM",
                    mediaUris = listOf(lagoonUri, coverUri, baobabUri),
                    taggedFriendIds = listOf("user_feno", "user_miora"),
                    taggedFriendNames = listOf("Feno Rakoto", "Miora Rabe"),
                    visibility = "PUBLIC",
                    reactionsMap = mapOf("user_feno" to "LOVE", "user_lanto" to "HAHA", "user_tsiry" to "LIKE"),
                    commentsCount = 1,
                    sharesCount = 7,
                    savedByUserIds = emptyList(),
                    sharedFromAuthorName = null,
                    createdAt = now - 5 * hour,
                    updatedAt = null
                ),
                PostEntity(
                    id = "post_3",
                    authorId = "user_tsiry",
                    authorName = "Tsiry Andria",
                    authorAvatarUri = baobabUri,
                    isAuthorCreator = true,
                    content = "Session studio sur les hauteurs d'Antananarivo ce week-end pour enregistrer le nouvel EP acoustique. Qui est chaud pour un live MADA SOCIAL vendredi à 20h ?",
                    postType = "PHOTO",
                    mediaUris = listOf(tanaUri),
                    taggedFriendIds = emptyList(),
                    taggedFriendNames = emptyList(),
                    visibility = "PUBLIC",
                    reactionsMap = mapOf("user_feno" to "LIKE", "user_niaina" to "LOVE"),
                    commentsCount = 0,
                    sharesCount = 2,
                    savedByUserIds = emptyList(),
                    sharedFromAuthorName = null,
                    createdAt = now - 9 * hour,
                    updatedAt = null
                )
            )
            dao.upsertPosts(posts)

            dao.upsertComments(
                listOf(
                    CommentEntity(
                        id = "cmt_1",
                        postId = "post_1",
                        parentCommentId = null,
                        authorId = "user_niaina",
                        authorName = "Niaina Rasoa",
                        authorAvatarUri = lagoonUri,
                        content = "Cette lumière bleue est incroyable Feno ! Bravo pour le cadrage.",
                        createdAt = now - 90 * 60_000L
                    ),
                    CommentEntity(
                        id = "cmt_2",
                        postId = "post_1",
                        parentCommentId = "cmt_1",
                        authorId = "user_feno",
                        authorName = "Feno Rakoto",
                        authorAvatarUri = tanaUri,
                        content = "Misaotra betsaka Niaina ! À bientôt sur Nosy Be.",
                        createdAt = now - 60 * 60_000L
                    ),
                    CommentEntity(
                        id = "cmt_3",
                        postId = "post_2",
                        parentCommentId = null,
                        authorId = "user_miora",
                        authorName = "Miora Rabe",
                        authorAvatarUri = null,
                        content = "Magnifique lagon, ça donne tellement envie de voyager !",
                        createdAt = now - 3 * hour
                    )
                )
            )

            dao.upsertStories(
                listOf(
                    StoryEntity(
                        id = "story_1",
                        authorId = "user_niaina",
                        authorName = "Niaina Rasoa",
                        authorAvatarUri = lagoonUri,
                        mediaUri = lagoonUri,
                        isVideo = false,
                        caption = "Matinée calme sur le lagon de Nosy Be",
                        createdAt = now - 3 * hour,
                        expiresAt = now + 21 * hour,
                        viewerIds = listOf("user_feno", "user_miora"),
                        viewerNames = listOf("Feno Rakoto", "Miora Rabe"),
                        reactionsMap = mapOf("user_feno" to "LOVE")
                    ),
                    StoryEntity(
                        id = "story_2",
                        authorId = "user_feno",
                        authorName = "Feno Rakoto",
                        authorAvatarUri = tanaUri,
                        mediaUri = tanaUri,
                        isVideo = false,
                        caption = "Crépuscule depuis la terrasse studio à Tana",
                        createdAt = now - 1 * hour,
                        expiresAt = now + 23 * hour,
                        viewerIds = listOf("user_tsiry"),
                        viewerNames = listOf("Tsiry Andria"),
                        reactionsMap = mapOf("user_tsiry" to "LIKE")
                    )
                )
            )

            dao.upsertConversations(
                listOf(
                    ConversationEntity(
                        id = "conv_community_mada",
                        title = "Créateurs Madagascar 🇲🇬",
                        isGroup = true,
                        participantIds = listOf("user_feno", "user_niaina", "user_tsiry", "user_lanto"),
                        participantNames = listOf("Feno Rakoto", "Niaina Rasoa", "Tsiry Andria", "Lanto Randria"),
                        avatarUri = coverUri,
                        isOnline = true,
                        lastMessagePreview = "Bienvenue sur le groupe officiel des créateurs !",
                        lastMessageTime = now - 45 * 60_000L,
                        unreadCount = 1
                    )
                )
            )

            dao.upsertMessages(
                listOf(
                    MessageEntity(
                        id = "msg_seed_1",
                        conversationId = "conv_community_mada",
                        senderId = "user_feno",
                        senderName = "Feno Rakoto",
                        senderAvatarUri = tanaUri,
                        messageType = "TEXT",
                        content = "Tongasoa eto amin'ny MADA SOCIAL ! Partagez vos projets créatifs ici.",
                        attachmentUri = null,
                        attachmentName = null,
                        voiceDurationSec = 0,
                        reactionsMap = mapOf("user_niaina" to "❤️"),
                        createdAt = now - 50 * 60_000L
                    ),
                    MessageEntity(
                        id = "msg_seed_2",
                        conversationId = "conv_community_mada",
                        senderId = "user_niaina",
                        senderName = "Niaina Rasoa",
                        senderAvatarUri = lagoonUri,
                        messageType = "TEXT",
                        content = "Bienvenue sur le groupe officiel des créateurs !",
                        attachmentUri = null,
                        attachmentName = null,
                        voiceDurationSec = 0,
                        reactionsMap = emptyMap(),
                        createdAt = now - 45 * 60_000L
                    )
                )
            )
        }
    }
}
