package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CommentEntity
import com.example.data.local.PostEntity
import com.example.data.local.UserProfileEntity
import com.example.data.repository.FaceboteRepository
import com.example.ui.state.FaceboteUiState
import com.example.ui.state.FeedContentState
import com.example.ui.state.FeedFilter
import com.example.ui.state.VideoCategory
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FaceboteViewModel(
    private val repository: FaceboteRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(FeedFilter.ALL)
    private val selectedVideoCategory = MutableStateFlow(VideoCategory.ALL)
    private val activeCommentsPostId = MutableStateFlow<Long?>(null)

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile()
        }
    }

    val uiState: StateFlow<FaceboteUiState> = combine(
        combine(
            repository.profile,
            repository.themeMode,
            repository.allPosts,
            repository.allCommentsByPost,
        ) { profile, themeMode, allPosts, commentsMap ->
            CoreSnapshot(profile, themeMode, allPosts, commentsMap)
        },
        combine(
            searchQuery,
            selectedFilter,
            selectedVideoCategory,
        ) { query, filter, videoCat ->
            FilterSnapshot(query, filter, videoCat)
        },
    ) { core, filters ->
        val trimmedQuery = filters.query.trim()
        val filteredFeed = core.allPosts.filter { post ->
            val matchesFilter = when (filters.filter) {
                FeedFilter.ALL -> true
                FeedFilter.PUBLIC -> post.visibility == "public"
                FeedFilter.PRIVATE -> post.visibility == "private"
                FeedFilter.PHOTOS -> !post.imagePath.isNullOrBlank()
                FeedFilter.VIDEOS -> !post.videoSource.isNullOrBlank()
            }
            val matchesQuery = matchesSearchQuery(post, trimmedQuery)
            matchesFilter && matchesQuery
        }

        val filteredVideos = core.allPosts.filter { post ->
            !post.videoSource.isNullOrBlank() &&
                (filters.videoCat == VideoCategory.ALL || post.videoCategory == filters.videoCat.key) &&
                matchesSearchQuery(post, trimmedQuery)
        }

        val ownPosts = core.allPosts.filter { it.authorName == core.profile.displayName }
        val totalLikes = ownPosts.sumOf { it.likesCount }
        FaceboteUiState(
            profile = core.profile,
            themeMode = core.themeMode,
            searchQuery = filters.query,
            selectedFilter = filters.filter,
            selectedVideoCategory = filters.videoCat,
            contentState = FeedContentState.Success(
                feedPosts = filteredFeed,
                videoPosts = filteredVideos,
                totalPostCount = ownPosts.size,
                totalLikesReceived = totalLikes,
            ),
            allUserPosts = ownPosts,
            commentsByPostId = core.commentsMap,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FaceboteUiState(),
    )

    private fun matchesSearchQuery(post: PostEntity, trimmedQuery: String): Boolean {
        if (trimmedQuery.isEmpty()) return true
        return post.content.contains(trimmedQuery, ignoreCase = true) ||
            post.authorName.contains(trimmedQuery, ignoreCase = true) ||
            (post.feeling?.contains(trimmedQuery, ignoreCase = true) == true) ||
            (post.videoCategory?.contains(trimmedQuery, ignoreCase = true) == true)
    }

    private data class CoreSnapshot(
        val profile: UserProfileEntity,
        val themeMode: ThemeMode,
        val allPosts: List<PostEntity>,
        val commentsMap: Map<Long, List<CommentEntity>>,
    )

    private data class FilterSnapshot(
        val query: String,
        val filter: FeedFilter,
        val videoCat: VideoCategory,
    )

    val activeCommentsPost: StateFlow<PostEntity?> = combine(
        activeCommentsPostId,
        repository.allPosts,
    ) { targetId, posts ->
        if (targetId == null) null else posts.firstOrNull { it.id == targetId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null,
    )

    val activeComments: StateFlow<List<CommentEntity>> = activeCommentsPostId
        .flatMapLatest { postId ->
            if (postId == null) flowOf(emptyList()) else repository.observeComments(postId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setFeedFilter(filter: FeedFilter) {
        selectedFilter.value = filter
    }

    fun setVideoCategory(category: VideoCategory) {
        selectedVideoCategory.value = category
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun cycleThemeMode() {
        val next = when (uiState.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
        val label = when (next) {
            ThemeMode.SYSTEM -> "System theme"
            ThemeMode.LIGHT -> "Light mode"
            ThemeMode.DARK -> "Dark mode"
        }
        _snackbarMessages.tryEmit("Switched to $label")
    }

    fun createPost(
        content: String,
        feeling: String?,
        cardStyle: String,
        imagePath: String?,
        videoSource: String? = null,
        videoCategory: String? = null,
        visibility: String,
    ) {
        if (content.isBlank() && imagePath.isNullOrBlank() && videoSource.isNullOrBlank()) {
            _snackbarMessages.tryEmit("Write something or attach media first.")
            return
        }
        viewModelScope.launch {
            repository.createPost(
                content = content,
                feeling = feeling,
                cardStyle = cardStyle,
                imagePath = imagePath,
                videoSource = videoSource,
                videoCategory = videoCategory,
                visibility = visibility,
            )
            _snackbarMessages.tryEmit(if (videoSource != null) "Video posted" else "Post published")
        }
    }

    fun updatePost(
        postId: Long,
        content: String,
        feeling: String?,
        cardStyle: String,
        imagePath: String?,
        videoSource: String? = null,
        videoCategory: String? = null,
        visibility: String,
    ) {
        if (content.isBlank() && imagePath.isNullOrBlank() && videoSource.isNullOrBlank()) {
            _snackbarMessages.tryEmit("Post cannot be empty.")
            return
        }
        viewModelScope.launch {
            repository.updatePost(
                postId = postId,
                content = content,
                feeling = feeling,
                cardStyle = cardStyle,
                imagePath = imagePath,
                videoSource = videoSource,
                videoCategory = videoCategory,
                visibility = visibility,
            )
            _snackbarMessages.tryEmit("Post updated")
        }
    }

    fun deletePost(post: PostEntity) {
        viewModelScope.launch {
            if (activeCommentsPostId.value == post.id) {
                activeCommentsPostId.value = null
            }
            repository.deletePost(post)
            _snackbarMessages.tryEmit("Post deleted")
        }
    }

    fun toggleLike(postId: Long) {
        viewModelScope.launch {
            repository.toggleLike(postId)
        }
    }

    fun openComments(postId: Long) {
        activeCommentsPostId.value = postId
    }

    fun closeComments() {
        activeCommentsPostId.value = null
    }

    fun addComment(postId: Long, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addComment(postId, text)
        }
    }

    fun deleteComment(comment: CommentEntity) {
        viewModelScope.launch {
            repository.deleteComment(comment)
        }
    }

    fun updateProfile(displayName: String, bio: String, avatarColorHex: Long) {
        viewModelScope.launch {
            repository.updateProfile(displayName, bio, avatarColorHex)
            _snackbarMessages.tryEmit("Profile saved")
        }
    }

    suspend fun copyPickedImage(uri: Uri): String? =
        repository.copyPickedImageToInternalStorage(uri)

    suspend fun copyPickedVideo(uri: Uri): String? =
        repository.copyPickedVideoToInternalStorage(uri)

    class Factory(private val repository: FaceboteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FaceboteViewModel(repository) as T
        }
    }
}
