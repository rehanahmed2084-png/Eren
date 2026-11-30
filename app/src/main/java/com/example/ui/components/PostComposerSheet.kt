package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PostEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.state.FeelingOptions
import com.example.ui.state.PostCardStyle
import com.example.ui.state.VideoCategory
import kotlinx.coroutines.launch
import java.io.File

enum class ComposerInitialMedia {
    NONE,
    PHOTO,
    VIDEO,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostComposerSheet(
    profile: UserProfileEntity,
    editingPost: PostEntity?,
    initialMedia: ComposerInitialMedia = ComposerInitialMedia.NONE,
    initialVideoCategory: VideoCategory = VideoCategory.GENERAL,
    onCopyPickedImage: suspend (Uri) -> String?,
    onCopyPickedVideo: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSubmit: (
        content: String,
        feeling: String?,
        cardStyle: String,
        imagePath: String?,
        videoSource: String?,
        videoCategory: String?,
        visibility: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var content by remember(editingPost) { mutableStateOf(editingPost?.content ?: "") }
    var selectedFeeling by remember(editingPost) { mutableStateOf(editingPost?.feeling) }
    var selectedStyle by remember(editingPost) {
        mutableStateOf(PostCardStyle.fromKey(editingPost?.cardStyle))
    }
    var imagePath by remember(editingPost) { mutableStateOf(editingPost?.imagePath) }
    var videoSource by remember(editingPost) { mutableStateOf(editingPost?.videoSource) }
    var videoCategory by remember(editingPost, initialVideoCategory) {
        mutableStateOf(
            editingPost?.videoCategory?.let { VideoCategory.fromKey(it) }
                ?: if (initialVideoCategory == VideoCategory.ALL) VideoCategory.GENERAL else initialVideoCategory
        )
    }
    var visibility by remember(editingPost) {
        mutableStateOf(editingPost?.visibility ?: "public")
    }
    var showFeelingPicker by remember { mutableStateOf(editingPost?.feeling != null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onCopyPickedImage(uri)
                if (saved != null) {
                    imagePath = saved
                    videoSource = null
                    selectedStyle = PostCardStyle.DEFAULT
                }
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onCopyPickedVideo(uri)
                if (saved != null) {
                    videoSource = saved
                    imagePath = null
                    selectedStyle = PostCardStyle.DEFAULT
                }
            }
        }
    }

    LaunchedEffect(initialMedia) {
        if (editingPost == null) {
            when (initialMedia) {
                ComposerInitialMedia.PHOTO -> if (imagePath == null) {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
                ComposerInitialMedia.VIDEO -> if (videoSource == null) {
                    videoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                }
                ComposerInitialMedia.NONE -> Unit
            }
        }
    }

    val hasMedia = !imagePath.isNullOrBlank() || !videoSource.isNullOrBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            // Sheet Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        if (editingPost == null) R.string.composer_title_new else R.string.composer_title_edit
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Button(
                    onClick = {
                        onSubmit(
                            content,
                            selectedFeeling,
                            selectedStyle.key,
                            imagePath,
                            videoSource,
                            if (videoSource != null) videoCategory.key else null,
                            visibility,
                        )
                    },
                    enabled = content.isNotBlank() || hasMedia,
                    modifier = Modifier.testTag("composer_submit_button"),
                ) {
                    Text(
                        stringResource(
                            if (editingPost == null) R.string.composer_publish else R.string.composer_save
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // Author + Visibility + Feeling summary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                UserAvatar(
                    name = profile.displayName,
                    colorHex = profile.avatarColorHex,
                    size = 44.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            append(profile.displayName)
                            if (!selectedFeeling.isNullOrBlank()) {
                                append(" — feeling $selectedFeeling")
                            }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                visibility = if (visibility == "public") "private" else "public"
                            }
                            .testTag("composer_visibility_toggle"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = if (visibility == "private") Icons.Filled.Lock else Icons.Filled.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (visibility == "private") R.string.visibility_private else R.string.visibility_public
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Text Input
            val activeBrush = if (!hasMedia && content.length <= 220) {
                cardStyleBrush(selectedStyle)
            } else {
                null
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (activeBrush != null) {
                            Modifier.background(activeBrush)
                        } else {
                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        }
                    ),
            ) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 2000) content = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.composer_prompt),
                            color = if (activeBrush != null) {
                                Color.White.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = if (activeBrush != null) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (activeBrush != null) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = if (activeBrush != null) Color.White else MaterialTheme.colorScheme.primary,
                    ),
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_text_input"),
                )
            }

            // Picked Photo Preview
            if (!imagePath.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    AsyncImage(
                        model = File(imagePath!!),
                        contentDescription = "Selected photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 240.dp),
                    )
                    IconButton(
                        onClick = { imagePath = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            .testTag("composer_remove_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_remove_photo),
                            tint = Color.White,
                        )
                    }
                }
            }

            // Picked Video Preview + Category Picker
            if (!videoSource.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Video attached (${videoCategory.label})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        IconButton(
                            onClick = { videoSource = null },
                            modifier = Modifier.testTag("composer_remove_video_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_remove_video),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    listOf(
                        VideoCategory.GAMING,
                        VideoCategory.MRBEAST,
                        VideoCategory.BIG_BOSS,
                        VideoCategory.GENERAL,
                    ).forEach { cat ->
                        FilterChip(
                            selected = videoCategory == cat,
                            onClick = { videoCategory = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }

            // Card background style selector (only when no photo or video)
            if (!hasMedia) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    PostCardStyle.entries.forEach { style ->
                        val isSelected = selectedStyle == style
                        val swatchBrush = cardStyleBrush(style)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (swatchBrush != null) {
                                        Modifier.background(swatchBrush)
                                    } else {
                                        Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                    }
                                )
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedStyle = style }
                                .testTag("card_style_${style.key}"),
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = style.label,
                                    tint = if (swatchBrush != null) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Feeling chips
            if (showFeelingPicker) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    FeelingOptions.forEach { feeling ->
                        val selected = selectedFeeling == feeling
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedFeeling = if (selected) null else feeling
                            },
                            label = { Text(feeling) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick Attachment Row: Photo, Video, Feeling
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = stringResource(R.string.cd_pick_photo),
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.composer_photo))
                }
                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_video_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VideoLibrary,
                        contentDescription = stringResource(R.string.cd_pick_video),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.composer_video))
                }
                OutlinedButton(
                    onClick = { showFeelingPicker = !showFeelingPicker },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_feeling_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEmotions,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.composer_feeling))
                }
            }
        }
    }
}
