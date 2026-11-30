package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FaceboteDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM posts ORDER BY createdAtMillis DESC")
    fun observeAllPosts(): Flow<List<PostEntity>>

    @Query("SELECT COUNT(*) FROM posts")
    suspend fun getPostCount(): Int

    @Query("SELECT COUNT(*) FROM posts WHERE videoSource IS NOT NULL")
    suspend fun countVideoPosts(): Int

    @Query("SELECT * FROM posts WHERE id = :postId LIMIT 1")
    suspend fun getPostById(postId: Long): PostEntity?

    @Insert
    suspend fun insertPost(post: PostEntity): Long

    @Update
    suspend fun updatePost(post: PostEntity)

    @Query("DELETE FROM posts WHERE id = :postId")
    suspend fun deletePostById(postId: Long)

    @Query(
        "UPDATE posts SET isLikedByMe = :isLiked, likesCount = CASE WHEN :likesCount < 0 THEN 0 ELSE :likesCount END WHERE id = :postId"
    )
    suspend fun updateLikeState(postId: Long, isLiked: Boolean, likesCount: Int)

    @Transaction
    suspend fun toggleLikePost(postId: Long) {
        val post = getPostById(postId) ?: return
        val nextLiked = !post.isLikedByMe
        val nextCount = if (nextLiked) post.likesCount + 1 else (post.likesCount - 1).coerceAtLeast(0)
        updateLikeState(postId, nextLiked, nextCount)
    }

    @Query("SELECT * FROM comments ORDER BY createdAtMillis ASC")
    fun observeAllComments(): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments WHERE postId = :postId ORDER BY createdAtMillis ASC")
    fun observeCommentsForPost(postId: Long): Flow<List<CommentEntity>>

    @Insert
    suspend fun insertComment(comment: CommentEntity): Long

    @Query("DELETE FROM comments WHERE id = :commentId")
    suspend fun deleteCommentById(commentId: Long)

    @Query("SELECT COUNT(*) FROM comments WHERE postId = :postId")
    suspend fun countCommentsForPost(postId: Long): Int

    @Query("UPDATE posts SET commentsCount = :count WHERE id = :postId")
    suspend fun updateCommentsCount(postId: Long, count: Int)

    @Transaction
    suspend fun addCommentAndSyncCount(comment: CommentEntity) {
        insertComment(comment)
        val count = countCommentsForPost(comment.postId)
        updateCommentsCount(comment.postId, count)
    }

    @Transaction
    suspend fun deleteCommentAndSyncCount(commentId: Long, postId: Long) {
        deleteCommentById(commentId)
        val count = countCommentsForPost(postId)
        updateCommentsCount(postId, count)
    }

    @Query("UPDATE posts SET authorName = :newName, authorColorHex = :colorHex WHERE authorName = :oldName")
    suspend fun syncAuthorOnPosts(oldName: String, newName: String, colorHex: Long)

    @Query("UPDATE comments SET authorName = :newName, authorColorHex = :colorHex WHERE authorName = :oldName")
    suspend fun syncAuthorOnComments(oldName: String, newName: String, colorHex: Long)

    @Transaction
    suspend fun updateProfileAndSyncAuthor(oldName: String, profile: UserProfileEntity) {
        upsertProfile(profile)
        syncAuthorOnPosts(oldName, profile.displayName, profile.avatarColorHex)
        syncAuthorOnComments(oldName, profile.displayName, profile.avatarColorHex)
    }

    @Query("UPDATE posts SET videoSource = :newUrl WHERE videoSource = :oldUrl")
    suspend fun replaceVideoSourceUrl(oldUrl: String, newUrl: String)
}
