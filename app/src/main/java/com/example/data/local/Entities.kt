package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String,
    val bio: String,
    val avatarColorHex: Long,
    val joinedAtMillis: Long,
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val authorName: String,
    val authorColorHex: Long,
    val content: String,
    val feeling: String? = null,
    val cardStyle: String = "default",
    val imagePath: String? = null,
    val videoSource: String? = null,
    val videoCategory: String? = null,
    val externalWatchUrl: String? = null,
    val visibility: String = "public",
    val likesCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val commentsCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "comments",
    foreignKeys = [
        ForeignKey(
            entity = PostEntity::class,
            parentColumns = ["id"],
            childColumns = ["postId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["postId"])],
)
data class CommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val postId: Long,
    val authorName: String,
    val authorColorHex: Long,
    val text: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
