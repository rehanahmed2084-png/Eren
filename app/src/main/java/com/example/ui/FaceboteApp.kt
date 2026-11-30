package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.PostEntity
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.ComposerInitialMedia
import com.example.ui.components.FaceboteTopBar
import com.example.ui.components.PostComposerSheet
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.state.AppTab
import com.example.ui.state.FeedContentState
import com.example.ui.state.VideoCategory
import com.example.ui.theme.FaceboteTheme
import com.example.ui.viewmodel.FaceboteViewModel

@Composable
fun FaceboteApp(viewModel: FaceboteViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeCommentsPost by viewModel.activeCommentsPost.collectAsStateWithLifecycle()
    val activeComments by viewModel.activeComments.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.FEED) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var composerInitialMedia by remember { mutableStateOf(ComposerInitialMedia.NONE) }
    var composerInitialVideoCat by remember { mutableStateOf(VideoCategory.GENERAL) }
    var editingPost by remember { mutableStateOf<PostEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Handle system back button cleanly across search / tabs
    BackHandler(enabled = isSearchOpen || currentTab != AppTab.FEED) {
        when {
            isSearchOpen -> {
                isSearchOpen = false
                viewModel.setSearchQuery("")
            }
            currentTab != AppTab.FEED -> {
                currentTab = AppTab.FEED
            }
        }
    }

    FaceboteTheme(themeMode = uiState.themeMode) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                FaceboteTopBar(
                    themeMode = uiState.themeMode,
                    isSearchOpen = isSearchOpen,
                    searchQuery = uiState.searchQuery,
                    onToggleSearch = {
                        isSearchOpen = !isSearchOpen
                        if (!isSearchOpen) {
                            viewModel.setSearchQuery("")
                        }
                    },
                    onSearchQueryChange = viewModel::setSearchQuery,
                    onCycleTheme = viewModel::cycleThemeMode,
                    onNewPostClick = {
                        editingPost = null
                        composerInitialMedia = if (currentTab == AppTab.VIDEOS) {
                            ComposerInitialMedia.VIDEO
                        } else {
                            ComposerInitialMedia.NONE
                        }
                        composerInitialVideoCat = uiState.selectedVideoCategory
                        showComposer = true
                    },
                    showFeedActions = currentTab != AppTab.PROFILE,
                )
            },
            bottomBar = {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    NavigationBarItem(
                        selected = currentTab == AppTab.FEED,
                        onClick = { currentTab = AppTab.FEED },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == AppTab.FEED) {
                                    Icons.Filled.DynamicFeed
                                } else {
                                    Icons.Outlined.DynamicFeed
                                },
                                contentDescription = stringResource(R.string.nav_feed),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_feed)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        modifier = Modifier.testTag("nav_feed_tab"),
                    )
                    NavigationBarItem(
                        selected = currentTab == AppTab.VIDEOS,
                        onClick = { currentTab = AppTab.VIDEOS },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == AppTab.VIDEOS) {
                                    Icons.Filled.OndemandVideo
                                } else {
                                    Icons.Outlined.OndemandVideo
                                },
                                contentDescription = stringResource(R.string.nav_videos),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_videos)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        modifier = Modifier.testTag("nav_videos_tab"),
                    )
                    NavigationBarItem(
                        selected = currentTab == AppTab.PROFILE,
                        onClick = { currentTab = AppTab.PROFILE },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == AppTab.PROFILE) {
                                    Icons.Filled.Person
                                } else {
                                    Icons.Outlined.Person
                                },
                                contentDescription = stringResource(R.string.nav_profile),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_profile)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        modifier = Modifier.testTag("nav_profile_tab"),
                    )
                }
            },
        ) { innerPadding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                ) {
                    val isTabForeground = !showComposer && activeCommentsPost == null
                    when (currentTab) {
                        AppTab.FEED -> {
                            FeedScreen(
                                profile = uiState.profile,
                                contentState = uiState.contentState,
                                commentsByPostId = uiState.commentsByPostId,
                                selectedFilter = uiState.selectedFilter,
                                searchQuery = uiState.searchQuery,
                                isScreenActive = isTabForeground,
                                onFilterSelected = viewModel::setFeedFilter,
                                onOpenComposer = { initialMedia ->
                                    editingPost = null
                                    composerInitialMedia = initialMedia
                                    composerInitialVideoCat = VideoCategory.GENERAL
                                    showComposer = true
                                },
                                onLikeClick = viewModel::toggleLike,
                                onCommentClick = viewModel::openComments,
                                onEditPost = { post ->
                                    editingPost = post
                                    composerInitialMedia = ComposerInitialMedia.NONE
                                    showComposer = true
                                },
                                onDeletePost = viewModel::deletePost,
                            )
                        }

                        AppTab.VIDEOS -> {
                            VideosScreen(
                                profile = uiState.profile,
                                contentState = uiState.contentState,
                                commentsByPostId = uiState.commentsByPostId,
                                selectedCategory = uiState.selectedVideoCategory,
                                isScreenActive = isTabForeground,
                                onCategorySelected = viewModel::setVideoCategory,
                                onUploadVideoClick = { category ->
                                    editingPost = null
                                    composerInitialMedia = ComposerInitialMedia.VIDEO
                                    composerInitialVideoCat = category
                                    showComposer = true
                                },
                                onLikeClick = viewModel::toggleLike,
                                onCommentClick = viewModel::openComments,
                                onEditPost = { post ->
                                    editingPost = post
                                    composerInitialMedia = ComposerInitialMedia.NONE
                                    showComposer = true
                                },
                                onDeletePost = viewModel::deletePost,
                            )
                        }

                        AppTab.PROFILE -> {
                            val totalLikes = (uiState.contentState as? FeedContentState.Success)
                                ?.totalLikesReceived ?: 0
                            ProfileScreen(
                                profile = uiState.profile,
                                themeMode = uiState.themeMode,
                                userPosts = uiState.allUserPosts,
                                commentsByPostId = uiState.commentsByPostId,
                                totalLikesReceived = totalLikes,
                                isScreenActive = isTabForeground,
                                onUpdateProfile = viewModel::updateProfile,
                                onThemeModeSelected = viewModel::setThemeMode,
                                onOpenComposer = {
                                    editingPost = null
                                    composerInitialMedia = ComposerInitialMedia.NONE
                                    showComposer = true
                                },
                                onLikeClick = viewModel::toggleLike,
                                onCommentClick = viewModel::openComments,
                                onEditPost = { post ->
                                    editingPost = post
                                    composerInitialMedia = ComposerInitialMedia.NONE
                                    showComposer = true
                                },
                                onDeletePost = viewModel::deletePost,
                            )
                        }
                    }
                }
            }
        }

        if (showComposer) {
            PostComposerSheet(
                profile = uiState.profile,
                editingPost = editingPost,
                initialMedia = composerInitialMedia,
                initialVideoCategory = composerInitialVideoCat,
                onCopyPickedImage = viewModel::copyPickedImage,
                onCopyPickedVideo = viewModel::copyPickedVideo,
                onDismiss = {
                    showComposer = false
                    editingPost = null
                    composerInitialMedia = ComposerInitialMedia.NONE
                },
                onSubmit = { content, feeling, cardStyle, imagePath, videoSource, videoCategory, visibility ->
                    val target = editingPost
                    if (target == null) {
                        viewModel.createPost(
                            content = content,
                            feeling = feeling,
                            cardStyle = cardStyle,
                            imagePath = imagePath,
                            videoSource = videoSource,
                            videoCategory = videoCategory,
                            visibility = visibility,
                        )
                    } else {
                        viewModel.updatePost(
                            postId = target.id,
                            content = content,
                            feeling = feeling,
                            cardStyle = cardStyle,
                            imagePath = imagePath,
                            videoSource = videoSource,
                            videoCategory = videoCategory,
                            visibility = visibility,
                        )
                    }
                    showComposer = false
                    editingPost = null
                    composerInitialMedia = ComposerInitialMedia.NONE
                },
            )
        }

        val commentsPost = activeCommentsPost
        if (commentsPost != null) {
            CommentsBottomSheet(
                post = commentsPost,
                profile = uiState.profile,
                comments = activeComments,
                onDismiss = viewModel::closeComments,
                onAddComment = { text -> viewModel.addComment(commentsPost.id, text) },
                onDeleteComment = viewModel::deleteComment,
            )
        }
    }
}
