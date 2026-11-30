package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CommentEntity
import com.example.data.local.PostEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.EmptyFeedView
import com.example.ui.components.PostCard
import com.example.ui.components.rememberViewportAutoPlayController
import com.example.ui.components.unclippedBoundsInRoot
import com.example.ui.state.FeedContentState
import com.example.ui.state.VideoCategory

@Composable
fun VideosScreen(
    profile: UserProfileEntity,
    contentState: FeedContentState,
    commentsByPostId: Map<Long, List<CommentEntity>>,
    selectedCategory: VideoCategory,
    isScreenActive: Boolean,
    onCategorySelected: (VideoCategory) -> Unit,
    onUploadVideoClick: (VideoCategory) -> Unit,
    onLikeClick: (Long) -> Unit,
    onCommentClick: (Long) -> Unit,
    onEditPost: (PostEntity) -> Unit,
    onDeletePost: (PostEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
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
            .testTag("videos_lazy_column"),
    ) {
        // Watch Hub Header & Upload CTA
        item(key = "videos_hub_header") {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Facebote Watch",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.videos_header_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { onUploadVideoClick(selectedCategory) },
                        modifier = Modifier.testTag("videos_upload_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoCall,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.videos_upload_button))
                    }
                }
            }
        }

        // Featured Channels Row: Gaming, MrBeast, Big Boss
        item(key = "channel_spotlights") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                ChannelSpotlightCard(
                    title = "Gaming",
                    subtitle = "Highlights & FPS",
                    icon = Icons.Filled.SportsEsports,
                    gradient = Brush.linearGradient(listOf(Color(0xFF4C1D95), Color(0xFF7C3AED))),
                    selected = selectedCategory == VideoCategory.GAMING,
                    onFilterClick = {
                        onCategorySelected(
                            if (selectedCategory == VideoCategory.GAMING) VideoCategory.ALL else VideoCategory.GAMING
                        )
                    },
                    onOpenYouTube = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(VideoCategory.GAMING.youtubeUrl))
                            )
                        }
                    },
                )
                ChannelSpotlightCard(
                    title = "MrBeast",
                    subtitle = "Mega Challenges",
                    icon = Icons.Filled.Whatshot,
                    gradient = Brush.linearGradient(listOf(Color(0xFF0369A1), Color(0xFF06B6D4))),
                    selected = selectedCategory == VideoCategory.MRBEAST,
                    onFilterClick = {
                        onCategorySelected(
                            if (selectedCategory == VideoCategory.MRBEAST) VideoCategory.ALL else VideoCategory.MRBEAST
                        )
                    },
                    onOpenYouTube = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(VideoCategory.MRBEAST.youtubeUrl))
                            )
                        }
                    },
                )
                ChannelSpotlightCard(
                    title = "Big Boss",
                    subtitle = "House Highlights",
                    icon = Icons.Filled.LiveTv,
                    gradient = Brush.linearGradient(listOf(Color(0xFF991B1B), Color(0xFFEA580C))),
                    selected = selectedCategory == VideoCategory.BIG_BOSS,
                    onFilterClick = {
                        onCategorySelected(
                            if (selectedCategory == VideoCategory.BIG_BOSS) VideoCategory.ALL else VideoCategory.BIG_BOSS
                        )
                    },
                    onOpenYouTube = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(VideoCategory.BIG_BOSS.youtubeUrl))
                            )
                        }
                    },
                )
            }
        }

        // Category Filter Chips
        item(key = "video_category_chips") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                VideoCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { onCategorySelected(category) },
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("video_chip_${category.key}"),
                    )
                }
            }
        }

        when (contentState) {
            FeedContentState.Loading -> {
                item(key = "videos_loading") {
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
                if (contentState.videoPosts.isEmpty()) {
                    item(key = "videos_empty") {
                        EmptyFeedView(
                            title = "No videos in ${selectedCategory.label}",
                            subtitle = "Pick a video from your device or switch channels to watch Gaming, MrBeast, and Big Boss clips.",
                            actionLabel = stringResource(R.string.videos_upload_button),
                            onActionClick = { onUploadVideoClick(selectedCategory) },
                        )
                    }
                } else {
                    items(
                        items = contentState.videoPosts,
                        key = { "video_${it.id}" },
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
private fun ChannelSpotlightCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: Brush,
    selected: Boolean,
    onFilterClick: () -> Unit,
    onOpenYouTube: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .width(168.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onFilterClick)
            .testTag("channel_card_${title.lowercase().replace(" ", "_")}"),
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
                Surface(
                    shape = CircleShapeCompat,
                    color = Color.Black.copy(alpha = 0.28f),
                    modifier = Modifier
                        .clip(CircleShapeCompat)
                        .clickable(role = Role.Button, onClick = onOpenYouTube),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open $title on YouTube",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(14.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

private val CircleShapeCompat = RoundedCornerShape(50)
