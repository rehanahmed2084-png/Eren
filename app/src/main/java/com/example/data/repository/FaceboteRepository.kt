package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.CommentEntity
import com.example.data.local.FaceboteDao
import com.example.data.local.PostEntity
import com.example.data.local.ThemePreferences
import com.example.data.local.UserProfileEntity
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class FaceboteRepository(
    private val appContext: Context,
    private val dao: FaceboteDao,
    private val themePreferences: ThemePreferences,
) {
    val themeMode: Flow<ThemeMode> = themePreferences.themeMode

    val profile: Flow<UserProfileEntity> = dao.observeProfile().map { existing ->
        existing ?: UserProfileEntity(
            id = 1,
            displayName = DEFAULT_DISPLAY_NAME,
            bio = DEFAULT_BIO,
            avatarColorHex = AvatarPalette.first(),
            joinedAtMillis = System.currentTimeMillis(),
        )
    }

    val allPosts: Flow<List<PostEntity>> = dao.observeAllPosts()

    val allCommentsByPost: Flow<Map<Long, List<CommentEntity>>> =
        dao.observeAllComments().map { list -> list.groupBy { it.postId } }

    fun observeComments(postId: Long): Flow<List<CommentEntity>> =
        dao.observeCommentsForPost(postId)

    suspend fun ensureDefaultProfile() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(
                UserProfileEntity(
                    id = 1,
                    displayName = DEFAULT_DISPLAY_NAME,
                    bio = DEFAULT_BIO,
                    avatarColorHex = AvatarPalette.first(),
                    joinedAtMillis = System.currentTimeMillis(),
                )
            )
        }
        ensureStarterFeedSeeded()
        ensureStarterVideosSeeded()
        repairLegacyStarterVideoUrls()
    }

    private suspend fun repairLegacyStarterVideoUrls() {
        LEGACY_VIDEO_URL_REPLACEMENTS.forEach { (oldUrl, newUrl) ->
            dao.replaceVideoSourceUrl(oldUrl, newUrl)
        }
    }

    private suspend fun ensureStarterFeedSeeded() {
        if (themePreferences.isStarterFeedSeeded()) return
        if (dao.getPostCount() == 0) {
            val now = System.currentTimeMillis()
            val post1Id = dao.insertPost(
                PostEntity(
                    authorName = "Maya Lin",
                    authorColorHex = 0xFF8B5CF6L,
                    content = "Morning coffee and a fresh notebook—trying out Facebote Lite today and loving how fast everything feels.",
                    feeling = "Drinking coffee",
                    cardStyle = "default",
                    visibility = "public",
                    likesCount = 14,
                    isLikedByMe = false,
                    commentsCount = 2,
                    createdAtMillis = now - 12 * 60_000L,
                    updatedAtMillis = now - 12 * 60_000L,
                )
            )
            dao.insertComment(
                CommentEntity(
                    postId = post1Id,
                    authorName = "Daniel Ortiz",
                    authorColorHex = 0xFF06B6D4L,
                    text = "Right? Super clean feed layout!",
                    createdAtMillis = now - 8 * 60_000L,
                )
            )
            dao.insertComment(
                CommentEntity(
                    postId = post1Id,
                    authorName = "Sofia Patel",
                    authorColorHex = 0xFFEC4899L,
                    text = "Love the dark mode colors too.",
                    createdAtMillis = now - 4 * 60_000L,
                )
            )

            val post2Id = dao.insertPost(
                PostEntity(
                    authorName = "Daniel Ortiz",
                    authorColorHex = 0xFF06B6D4L,
                    content = "Small steps every day add up faster than you think.",
                    feeling = "Inspired",
                    cardStyle = "ocean",
                    visibility = "public",
                    likesCount = 28,
                    isLikedByMe = true,
                    commentsCount = 1,
                    createdAtMillis = now - 54 * 60_000L,
                    updatedAtMillis = now - 54 * 60_000L,
                )
            )
            dao.insertComment(
                CommentEntity(
                    postId = post2Id,
                    authorName = "Maya Lin",
                    authorColorHex = 0xFF8B5CF6L,
                    text = "Needed this reminder today!",
                    createdAtMillis = now - 40 * 60_000L,
                )
            )

            val post3Id = dao.insertPost(
                PostEntity(
                    authorName = "Sofia Patel",
                    authorColorHex = 0xFFEC4899L,
                    content = "Weekend trail walk before sunset. Drop a favorite place you visited recently in the comments!",
                    feeling = "Relaxed",
                    cardStyle = "default",
                    visibility = "public",
                    likesCount = 19,
                    isLikedByMe = false,
                    commentsCount = 1,
                    createdAtMillis = now - 3 * 3_600_000L,
                    updatedAtMillis = now - 3 * 3_600_000L,
                )
            )
            dao.insertComment(
                CommentEntity(
                    postId = post3Id,
                    authorName = "Liam Brooks",
                    authorColorHex = 0xFF42B72AL,
                    text = "The botanical gardens downtown were gorgeous last Sunday.",
                    createdAtMillis = now - 2 * 3_600_000L,
                )
            )

            dao.insertPost(
                PostEntity(
                    authorName = "Liam Brooks",
                    authorColorHex = 0xFF42B72AL,
                    content = "Just organized my weekend reading list. Two mystery novels and a short book on design systems.",
                    feeling = "Focused",
                    cardStyle = "cobalt",
                    visibility = "public",
                    likesCount = 9,
                    isLikedByMe = false,
                    commentsCount = 0,
                    createdAtMillis = now - 6 * 3_600_000L,
                    updatedAtMillis = now - 6 * 3_600_000L,
                )
            )
        }
        themePreferences.markStarterFeedSeeded()
    }

    private suspend fun ensureStarterVideosSeeded() {
        if (themePreferences.isStarterVideosSeeded()) return
        if (dao.countVideoPosts() == 0) {
            val now = System.currentTimeMillis()
            val gaming1Id = dao.insertPost(
                PostEntity(
                    authorName = "Facebote Gaming",
                    authorColorHex = 0xFF7C3AEDL,
                    content = "Pro Arena Gaming Highlights — Clutch Finals & Speedrun Plays",
                    feeling = "Playing",
                    cardStyle = "default",
                    videoSource = VIDEO_URL_GAMING_1,
                    videoCategory = "gaming",
                    externalWatchUrl = "https://www.youtube.com/gaming",
                    visibility = "public",
                    likesCount = 142,
                    isLikedByMe = false,
                    commentsCount = 1,
                    createdAtMillis = now - 18 * 60_000L,
                    updatedAtMillis = now - 18 * 60_000L,
                )
            )
            dao.insertComment(
                CommentEntity(
                    postId = gaming1Id,
                    authorName = "Maya Lin",
                    authorColorHex = 0xFF8B5CF6L,
                    text = "That clutch timing at the end was unreal!",
                    createdAtMillis = now - 10 * 60_000L,
                )
            )

            val mrBeastId = dao.insertPost(
                PostEntity(
                    authorName = "MrBeast Hub",
                    authorColorHex = 0xFF06B6D4L,
                    content = "MrBeast Challenge Reel — Survive 24 Hours & Last To Leave Wins",
                    feeling = "Excited",
                    cardStyle = "default",
                    videoSource = VIDEO_URL_MRBEAST,
                    videoCategory = "mrbeast",
                    externalWatchUrl = "https://www.youtube.com/@MrBeast",
                    visibility = "public",
                    likesCount = 389,
                    isLikedByMe = false,
                    commentsCount = 1,
                    createdAtMillis = now - 35 * 60_000L,
                    updatedAtMillis = now - 35 * 60_000L,
                )
            )
            dao.insertComment(
                CommentEntity(
                    postId = mrBeastId,
                    authorName = "Daniel Ortiz",
                    authorColorHex = 0xFF06B6D4L,
                    text = "MrBeast challenges never miss!",
                    createdAtMillis = now - 25 * 60_000L,
                )
            )

            val bigBossId = dao.insertPost(
                PostEntity(
                    authorName = "Big Boss Watch",
                    authorColorHex = 0xFFE41E3FL,
                    content = "Big Boss House Highlights — Weekend Task Twist & Nominations Drama",
                    feeling = "Watching",
                    cardStyle = "default",
                    videoSource = VIDEO_URL_BIG_BOSS,
                    videoCategory = "big_boss",
                    externalWatchUrl = "https://www.youtube.com/results?search_query=Bigg+Boss+highlights",
                    visibility = "public",
                    likesCount = 264,
                    isLikedByMe = false,
                    commentsCount = 1,
                    createdAtMillis = now - 70 * 60_000L,
                    updatedAtMillis = now - 70 * 60_000L,
                )
            )
            dao.insertComment(
                CommentEntity(
                    postId = bigBossId,
                    authorName = "Sofia Patel",
                    authorColorHex = 0xFFEC4899L,
                    text = "Weekend episode was full of surprises!",
                    createdAtMillis = now - 50 * 60_000L,
                )
            )

            dao.insertPost(
                PostEntity(
                    authorName = "Arcade Legends",
                    authorColorHex = 0xFF1877F2L,
                    content = "Boss Fight Walkthrough & Next-Gen Gameplay FPS Showcase",
                    feeling = "Focused",
                    cardStyle = "default",
                    videoSource = VIDEO_URL_GAMING_2,
                    videoCategory = "gaming",
                    externalWatchUrl = "https://www.youtube.com/results?search_query=gaming+highlights",
                    visibility = "public",
                    likesCount = 95,
                    isLikedByMe = false,
                    commentsCount = 0,
                    createdAtMillis = now - 2 * 3_600_000L,
                    updatedAtMillis = now - 2 * 3_600_000L,
                )
            )
        }
        themePreferences.markStarterVideosSeeded()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        themePreferences.setThemeMode(mode)
    }

    suspend fun updateProfile(displayName: String, bio: String, avatarColorHex: Long) {
        val current = dao.getProfileOnce()
        val oldName = current?.displayName ?: DEFAULT_DISPLAY_NAME
        val cleanName = displayName.trim().take(40).ifBlank { DEFAULT_DISPLAY_NAME }
        val cleanBio = bio.trim().take(160)
        val updated = UserProfileEntity(
            id = 1,
            displayName = cleanName,
            bio = cleanBio,
            avatarColorHex = avatarColorHex,
            joinedAtMillis = current?.joinedAtMillis ?: System.currentTimeMillis(),
        )
        dao.updateProfileAndSyncAuthor(oldName, updated)
    }

    suspend fun createPost(
        content: String,
        feeling: String?,
        cardStyle: String,
        imagePath: String?,
        videoSource: String? = null,
        videoCategory: String? = null,
        visibility: String,
    ) {
        ensureDefaultProfile()
        val currentProfile = dao.getProfileOnce()!!
        val now = System.currentTimeMillis()
        val hasMedia = imagePath != null || videoSource != null
        dao.insertPost(
            PostEntity(
                authorName = currentProfile.displayName,
                authorColorHex = currentProfile.avatarColorHex,
                content = content.trim().take(2000),
                feeling = feeling?.trim()?.takeIf { it.isNotEmpty() },
                cardStyle = if (hasMedia) "default" else cardStyle,
                imagePath = imagePath,
                videoSource = videoSource,
                videoCategory = if (videoSource != null) (videoCategory ?: "general") else null,
                visibility = visibility,
                likesCount = 0,
                isLikedByMe = false,
                commentsCount = 0,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
    }

    suspend fun updatePost(
        postId: Long,
        content: String,
        feeling: String?,
        cardStyle: String,
        imagePath: String?,
        videoSource: String? = null,
        videoCategory: String? = null,
        visibility: String,
    ) {
        val existing = dao.getPostById(postId) ?: return
        if (existing.imagePath != null && existing.imagePath != imagePath) {
            deleteLocalMediaFile(existing.imagePath, "post_images")
        }
        if (existing.videoSource != null && existing.videoSource != videoSource) {
            deleteLocalMediaFile(existing.videoSource, "post_videos")
        }
        val hasMedia = imagePath != null || videoSource != null
        dao.updatePost(
            existing.copy(
                content = content.trim().take(2000),
                feeling = feeling?.trim()?.takeIf { it.isNotEmpty() },
                cardStyle = if (hasMedia) "default" else cardStyle,
                imagePath = imagePath,
                videoSource = videoSource,
                videoCategory = if (videoSource != null) (videoCategory ?: "general") else null,
                visibility = visibility,
                updatedAtMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deletePost(post: PostEntity) {
        post.imagePath?.let { deleteLocalMediaFile(it, "post_images") }
        post.videoSource?.let { deleteLocalMediaFile(it, "post_videos") }
        dao.deletePostById(post.id)
    }

    suspend fun toggleLike(postId: Long) {
        dao.toggleLikePost(postId)
    }

    suspend fun addComment(postId: Long, text: String) {
        val trimmed = text.trim().take(500)
        if (trimmed.isEmpty()) return
        ensureDefaultProfile()
        val currentProfile = dao.getProfileOnce()!!
        dao.addCommentAndSyncCount(
            CommentEntity(
                postId = postId,
                authorName = currentProfile.displayName,
                authorColorHex = currentProfile.avatarColorHex,
                text = trimmed,
                createdAtMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteComment(comment: CommentEntity) {
        dao.deleteCommentAndSyncCount(comment.id, comment.postId)
    }

    suspend fun copyPickedImageToInternalStorage(uri: Uri): String? =
        copyPickedMedia(uri, "post_images", "post", "jpg")

    suspend fun copyPickedVideoToInternalStorage(uri: Uri): String? =
        copyPickedMedia(uri, "post_videos", "video", "mp4")

    private suspend fun copyPickedMedia(
        uri: Uri,
        folderName: String,
        prefix: String,
        ext: String,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(appContext.filesDir, folderName).apply { mkdirs() }
            val dest = File(dir, "${prefix}_${UUID.randomUUID()}.$ext")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun deleteLocalMediaFile(path: String, expectedFolder: String) {
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == expectedFolder) {
                file.delete()
            }
        }
    }

    private companion object {
        const val DEFAULT_DISPLAY_NAME = "Facebote User"
        const val DEFAULT_BIO = "Sharing quick moments on Facebote Lite."

        const val VIDEO_URL_GAMING_1 =
            "https://storage.googleapis.com/exoplayer-test-media-0/shortform_1.mp4"
        const val VIDEO_URL_MRBEAST =
            "https://storage.googleapis.com/exoplayer-test-media-0/shortform_2.mp4"
        const val VIDEO_URL_BIG_BOSS =
            "https://storage.googleapis.com/exoplayer-test-media-0/shortform_3.mp4"
        const val VIDEO_URL_GAMING_2 =
            "https://storage.googleapis.com/exoplayer-test-media-1/mp4/android-screens-25s.mp4"

        val LEGACY_VIDEO_URL_REPLACEMENTS = mapOf(
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4" to VIDEO_URL_GAMING_1,
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4" to VIDEO_URL_MRBEAST,
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4" to VIDEO_URL_BIG_BOSS,
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4" to VIDEO_URL_GAMING_2,
        )
    }
}
