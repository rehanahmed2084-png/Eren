package com.example.ui.state

import com.example.data.local.CommentEntity
import com.example.data.local.PostEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.ThemeMode

enum class FeedFilter(val label: String) {
    ALL("All"),
    PUBLIC("Public"),
    PRIVATE("Only Me"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
}

enum class VideoCategory(val key: String, val label: String, val youtubeUrl: String?) {
    ALL("all", "All Videos", null),
    GAMING("gaming", "Gaming", "https://www.youtube.com/gaming"),
    MRBEAST("mrbeast", "MrBeast", "https://www.youtube.com/@MrBeast"),
    BIG_BOSS("big_boss", "Big Boss", "https://www.youtube.com/results?search_query=Bigg+Boss+highlights"),
    GENERAL("general", "Uploads", null);

    companion object {
        fun fromKey(key: String?): VideoCategory =
            entries.firstOrNull { it.key == key } ?: GENERAL
    }
}

enum class PostCardStyle(val key: String, val label: String) {
    DEFAULT("default", "Clean"),
    OCEAN("ocean", "Ocean"),
    COBALT("cobalt", "Cobalt"),
    SUNSET("sunset", "Sunset"),
    MIDNIGHT("midnight", "Midnight");

    companion object {
        fun fromKey(key: String?): PostCardStyle =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class AppTab {
    FEED,
    VIDEOS,
    PROFILE,
}

sealed interface FeedContentState {
    data object Loading : FeedContentState
    data class Success(
        val feedPosts: List<PostEntity>,
        val videoPosts: List<PostEntity>,
        val totalPostCount: Int,
        val totalLikesReceived: Int,
    ) : FeedContentState
}

data class FaceboteUiState(
    val profile: UserProfileEntity = UserProfileEntity(
        id = 1,
        displayName = "Facebote User",
        bio = "Sharing quick moments on Facebote Lite.",
        avatarColorHex = AvatarPalette.first(),
        joinedAtMillis = 0L,
    ),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val searchQuery: String = "",
    val selectedFilter: FeedFilter = FeedFilter.ALL,
    val selectedVideoCategory: VideoCategory = VideoCategory.ALL,
    val contentState: FeedContentState = FeedContentState.Loading,
    val allUserPosts: List<PostEntity> = emptyList(),
    val commentsByPostId: Map<Long, List<CommentEntity>> = emptyMap(),
)

val FeelingOptions = listOf(
    "Happy",
    "Playing",
    "Watching",
    "Inspired",
    "Focused",
    "Grateful",
    "Relaxed",
    "Excited",
    "Drinking coffee",
)
