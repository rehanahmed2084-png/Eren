package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CommentEntity
import com.example.data.local.PostEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.ComposerInitialMedia
import com.example.ui.components.EmptyFeedView
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.rememberViewportAutoPlayController
import com.example.ui.components.unclippedBoundsInRoot
import com.example.ui.state.FeedContentState
import com.example.ui.state.FeedFilter

@Composable
fun FeedScreen(
    profile: UserProfileEntity,
    contentState: FeedContentState,
    commentsByPostId: Map<Long, List<CommentEntity>>,
    selectedFilter: FeedFilter,
    searchQuery: String,
    isScreenActive: Boolean,
    onFilterSelected: (FeedFilter) -> Unit,
    onOpenComposer: (ComposerInitialMedia) -> Unit,
    onLikeClick: (Long) -> Unit,
    onCommentClick: (Long) -> Unit,
    onEditPost: (PostEntity) -> Unit,
    onDeletePost: (PostEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoPlayController = rememberViewportAutoPlayController(isScreenActive = isScreenActive)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { coords ->
                autoPlayController.viewportBounds = coords.unclippedBoundsInRoot()
            }
            .testTag("feed_lazy_column"),
    ) {
        // Quick "What's on your mind?" composer strip
        item(key = "composer_strip") {
            ComposerQuickCard(
                profile = profile,
                onTextClick = { onOpenComposer(ComposerInitialMedia.NONE) },
                onPhotoClick = { onOpenComposer(ComposerInitialMedia.PHOTO) },
                onVideoClick = { onOpenComposer(ComposerInitialMedia.VIDEO) },
                onFeelingClick = { onOpenComposer(ComposerInitialMedia.NONE) },
            )
        }

        // Lite Filter Chips Row
        item(key = "filter_row") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp),
            ) {
                FeedFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterSelected(filter) },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        when (contentState) {
            FeedContentState.Loading -> {
                item(key = "loading") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is FeedContentState.Success -> {
                if (contentState.feedPosts.isEmpty()) {
                    item(key = "empty_feed") {
                        val isFiltered = searchQuery.isNotBlank() || selectedFilter != FeedFilter.ALL
                        EmptyFeedView(
                            title = stringResource(
                                if (isFiltered) R.string.feed_empty_filtered_title else R.string.feed_empty_title
                            ),
                            subtitle = stringResource(
                                if (isFiltered) R.string.feed_empty_filtered_subtitle else R.string.feed_empty_subtitle
                            ),
                            actionLabel = if (isFiltered) null else stringResource(R.string.composer_title_new),
                            onActionClick = if (isFiltered) null else { { onOpenComposer(ComposerInitialMedia.NONE) } },
                        )
                    }
                } else {
                    items(
                        items = contentState.feedPosts,
                        key = { it.id },
                    ) { post ->
                        PostCard(
                            post = post,
                            currentUserProfile = profile,
                            comments = commentsByPostId[post.id].orEmpty(),
                            shouldAutoPlayVideo = autoPlayController.activeVideoPostId == post.id,
                            onVideoBoundsChanged = { bounds ->
                                autoPlayController.updateVideoBounds(post.id, bounds)
                            },
                            onLikeClick = { onLikeClick(post.id) },
                            onCommentClick = { onCommentClick(post.id) },
                            onEditClick = { onEditPost(post) },
                            onDeleteClick = { onDeletePost(post) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerQuickCard(
    profile: UserProfileEntity,
    onTextClick: () -> Unit,
    onPhotoClick: () -> Unit,
    onVideoClick: () -> Unit,
    onFeelingClick: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                UserAvatar(
                    name = profile.displayName,
                    colorHex = profile.avatarColorHex,
                    size = 42.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onTextClick)
                        .testTag("feed_composer_trigger"),
                ) {
                    Text(
                        text = stringResource(R.string.composer_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 14.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPhotoClick)
                        .padding(vertical = 10.dp)
                        .testTag("feed_quick_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = stringResource(R.string.cd_pick_photo),
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.composer_photo),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onVideoClick)
                        .padding(vertical = 10.dp)
                        .testTag("feed_quick_video_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VideoLibrary,
                        contentDescription = stringResource(R.string.cd_pick_video),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.composer_video),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onFeelingClick)
                        .padding(vertical = 10.dp)
                        .testTag("feed_quick_feeling_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEmotions,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.composer_feeling),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
