package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("डेटा एक्सेस करने से पहले Google से साइन इन करना आवश्यक है।")
    }

    private fun handleStreamError(
        error: Throwable,
        uid: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun observePublicPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePostsByAuthor(authorId: String): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("authorId", authorId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.visibility == "public" || it.authorId == uid }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<PublicProfile> { it.followersCount }
                                .thenByDescending { it.postsCount }
                        )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeProfile(userId: String): Flow<PublicProfile?> = flow {
        val uid = requireUserId()
        val path = "public_profiles/$userId"
        emitAll(
            db.collection("public_profiles")
                .document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeLikedPostIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Unauthorized user scope" }
        val path = "users/$userId/liked_posts"
        emitAll(
            db.collection("users").document(userId).collection("liked_posts")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { it.id }.toSet()
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBookmarkedPostIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Unauthorized user scope" }
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { it.id }.toSet()
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeFollowingIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Unauthorized user scope" }
        val path = "users/$userId/following"
        emitAll(
            db.collection("users").document(userId).collection("following")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { it.id }.toSet()
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postVisibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileInitialized(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "email" to user.email?.take(254),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                privateRef.set(privatePayload).await()
            }

            val publicRef = db.collection("public_profiles").document(uid)
            val publicSnap = publicRef.get().await()
            if (!publicSnap.exists()) {
                val rawName = user.displayName?.trim().orEmpty()
                val displayName = rawName.ifBlank { "विजय मीडिया सदस्य" }.take(60)
                val baseHandle = rawName
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .ifBlank { "vijayuser" }
                    .take(20)
                val handle = "@${baseHandle}_${uid.take(4).lowercase()}".take(32)
                val photoUrl = user.photoUrl?.toString()?.take(500)

                val publicPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "handle" to handle,
                    "bio" to "विजय मीडिया पर अपने विचार और कहानियाँ साझा कर रहा हूँ ✨",
                    "photoUrl" to photoUrl,
                    "visibility" to "public",
                    "postsCount" to 0L,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                publicRef.set(publicPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        handle: String,
        bio: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "public_profiles/${uid ?: "unauthenticated"}"
        return try {
            val validUid = requireUserId()
            val cleanName = displayName.trim()
            val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
            val cleanBio = bio.trim()

            require(cleanName.length in 1..60) { "नाम 1 से 60 अक्षरों के बीच होना चाहिए।" }
            require(cleanHandle.length in 2..32) { "हैंडल 2 से 32 अक्षरों के बीच होना चाहिए।" }
            require(cleanBio.length <= 200) { "परिचय अधिकतम 200 अक्षरों का हो सकता है।" }

            db.collection("public_profiles").document(validUid)
                .update(
                    mapOf(
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to cleanBio,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        content: String,
        category: String,
        visibility: String = "public",
        presetImageKey: String? = null,
        imageData: String? = null,
        profile: PublicProfile?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        var path = "posts"
        return try {
            val validUid = requireUserId()
            val cleanContent = content.trim()
            require(cleanContent.length in 1..500) { "पोस्ट 1 से 500 अक्षरों के बीच होनी चाहिए।" }
            require(category in PostCategories.ALL) { "अमान्य श्रेणी चुनी गई है।" }
            require(visibility == "public" || visibility == "private") { "अमान्य दृश्यता।" }
            if (imageData != null) {
                require(imageData.length <= 200_000) { "चयनित फ़ोटो बहुत बड़ी है।" }
            }

            val postRef = db.collection("posts").document()
            path = postRef.path
            val profileRef = db.collection("public_profiles").document(validUid)

            val fallbackName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "विजय मीडिया सदस्य"
            val fallbackHandle = "@user_${validUid.take(5).lowercase()}"

            val postPayload = mapOf(
                "authorId" to validUid,
                "authorName" to (profile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackName).take(60),
                "authorHandle" to (profile?.handle?.takeIf { it.length >= 2 } ?: fallbackHandle).take(32),
                "authorPhotoUrl" to (profile?.photoUrl ?: auth.currentUser?.photoUrl?.toString())?.take(500),
                "content" to cleanContent,
                "category" to category,
                "visibility" to visibility,
                "presetImageKey" to presetImageKey?.take(64),
                "imageData" to imageData,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(postRef, postPayload)
            if (profile != null) {
                batch.update(
                    profileRef,
                    mapOf(
                        "postsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePost(
        postId: String,
        content: String,
        category: String,
        visibility: String = "public"
    ): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "अमान्य पोस्ट आईडी।" }
            val cleanContent = content.trim()
            require(cleanContent.length in 1..500) { "पोस्ट 1 से 500 अक्षरों के बीच होनी चाहिए।" }
            require(category in PostCategories.ALL) { "अमान्य श्रेणी।" }
            require(visibility == "public" || visibility == "private") { "अमान्य दृश्यता।" }

            db.collection("posts").document(postId)
                .update(
                    mapOf(
                        "content" to cleanContent,
                        "category" to category,
                        "visibility" to visibility,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String, currentPostsCount: Long): Result<Unit> {
        val path = "posts/$postId"
        return try {
            val validUid = requireUserId()
            require(postId.isNotBlank()) { "अमान्य पोस्ट आईडी।" }

            val batch = db.batch()
            batch.delete(db.collection("posts").document(postId))
            if (currentPostsCount > 0L) {
                batch.update(
                    db.collection("public_profiles").document(validUid),
                    mapOf(
                        "postsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, currentlyLiked: Boolean): Result<Unit> {
        val path = "posts/${post.id}/likes"
        return try {
            val validUid = requireUserId()
            require(post.id.isNotBlank()) { "अमान्य पोस्ट आईडी।" }

            val postRef = db.collection("posts").document(post.id)
            val likeRef = postRef.collection("likes").document(validUid)
            val userLikedRef = db.collection("users").document(validUid)
                .collection("liked_posts").document(post.id)

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.delete(userLikedRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to validUid,
                        "postId" to post.id,
                        "postVisibility" to post.visibility,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userLikedRef,
                    mapOf(
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(postId: String, currentlyBookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/bookmarks/$postId"
        return try {
            val validUid = requireUserId()
            require(postId.isNotBlank()) { "अमान्य पोस्ट आईडी।" }
            val ref = db.collection("users").document(validUid)
                .collection("bookmarks").document(postId)
            if (currentlyBookmarked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        targetUserId: String,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/following/$targetUserId"
        return try {
            val validUid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != validUid) { "अमान्य उपयोगकर्ता।" }

            val followRef = db.collection("users").document(validUid)
                .collection("following").document(targetUserId)
            val myProfileRef = db.collection("public_profiles").document(validUid)
            val targetProfileRef = db.collection("public_profiles").document(targetUserId)

            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(followRef)
                batch.update(
                    myProfileRef,
                    mapOf(
                        "followingCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    targetProfileRef,
                    mapOf(
                        "followersCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    followRef,
                    mapOf(
                        "targetUserId" to targetUserId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    myProfileRef,
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    targetProfileRef,
                    mapOf(
                        "followersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        post: Post,
        text: String,
        profile: PublicProfile?
    ): Result<Unit> {
        val path = "posts/${post.id}/comments"
        return try {
            val validUid = requireUserId()
            val cleanText = text.trim()
            require(post.id.isNotBlank()) { "अमान्य पोस्ट आईडी।" }
            require(cleanText.length in 1..300) { "टिप्पणी 1 से 300 अक्षरों के बीच होनी चाहिए।" }

            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()

            val fallbackName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "विजय मीडिया सदस्य"
            val fallbackHandle = "@user_${validUid.take(5).lowercase()}"

            val payload = mapOf(
                "postId" to post.id,
                "authorId" to validUid,
                "authorName" to (profile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackName).take(60),
                "authorHandle" to (profile?.handle?.takeIf { it.length >= 2 } ?: fallbackHandle).take(32),
                "authorPhotoUrl" to (profile?.photoUrl ?: auth.currentUser?.photoUrl?.toString())?.take(500),
                "text" to cleanText,
                "postVisibility" to post.visibility,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(commentRef, payload)
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        val path = "posts/$postId/comments/$commentId"
        return try {
            requireUserId()
            require(postId.isNotBlank() && commentId.isNotBlank()) { "अमान्य टिप्पणी।" }
            db.collection("posts").document(postId)
                .collection("comments").document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
