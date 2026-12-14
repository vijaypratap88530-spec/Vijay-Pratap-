package com.example.ui

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.PublicProfile
import com.example.data.SocialRepository
import com.example.data.UiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VijayMediaViewModel(
    private val repository: SocialRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(
        initial: UiState<T> = UiState.Loading,
        errorFallback: String
    ): StateFlow<UiState<T>> = this
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, errorFallback, rootError)
            emit(UiState.Error(rootError.localizedMessage ?: errorFallback))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = initial
        )

    val postsState: StateFlow<UiState<List<Post>>> =
        repository.observePublicPosts().toUiStateFlow(
            errorFallback = "फ़ीड लोड करने में समस्या आई।"
        )

    val myPostsState: StateFlow<UiState<List<Post>>> =
        repository.observePostsByAuthor(currentUserId).toUiStateFlow(
            errorFallback = "आपकी पोस्ट लोड नहीं हो सकीं।"
        )

    val profilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles().toUiStateFlow(
            errorFallback = "रचनाकार सूची लोड नहीं हो सकी।"
        )

    val myProfileState: StateFlow<UiState<PublicProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow(
            errorFallback = "प्रोफ़ाइल लोड नहीं हो सकी।"
        )

    val likedPostIds: StateFlow<Set<String>> =
        repository.observeLikedPostIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing liked posts", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet()
            )

    val bookmarkedPostIds: StateFlow<Set<String>> =
        repository.observeBookmarkedPostIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing bookmarks", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet()
            )

    val followingIds: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing following", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet()
            )

    private val _activePostId = MutableStateFlow<String?>(null)
    val commentsState: StateFlow<UiState<List<PostComment>>> =
        _activePostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeComments(postId)
                    .map<List<PostComment>, UiState<List<PostComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing comments", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "टिप्पणियाँ लोड नहीं हो सकीं।"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectPostForComments(postId: String?) {
        _activePostId.value = postId
    }

    fun initializeUserProfile(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureUserProfileInitialized(user)
                .onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "प्रोफ़ाइल प्रारंभ नहीं हो सकी।"
                }
        }
    }

    fun createPost(
        content: String,
        category: String,
        visibility: String,
        presetImageKey: String?,
        imageData: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = (myProfileState.value as? UiState.Success)?.data
            val result = repository.createPost(
                content = content,
                category = category,
                visibility = visibility,
                presetImageKey = presetImageKey,
                imageData = imageData,
                profile = profile
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _statusMessage.value = "आपकी पोस्ट प्रकाशित हो गई!"
                    onSuccess()
                },
                onFailure = { e ->
                    _statusMessage.value = e.localizedMessage ?: "पोस्ट प्रकाशित नहीं हो सकी।"
                }
            )
        }
    }

    fun updatePost(
        postId: String,
        content: String,
        category: String,
        visibility: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updatePost(postId, content, category, visibility)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _statusMessage.value = "पोस्ट अपडेट हो गई!"
                    onSuccess()
                },
                onFailure = { e ->
                    _statusMessage.value = e.localizedMessage ?: "पोस्ट अपडेट नहीं हो सकी।"
                }
            )
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val currentPostsCount = (myProfileState.value as? UiState.Success)?.data?.postsCount ?: 0L
            repository.deletePost(postId, currentPostsCount).fold(
                onSuccess = { _statusMessage.value = "पोस्ट हटा दी गई।" },
                onFailure = { e -> _statusMessage.value = e.localizedMessage ?: "पोस्ट नहीं हटाई जा सकी।" }
            )
        }
    }

    fun toggleLike(post: Post) {
        viewModelScope.launch {
            val isLiked = post.id in likedPostIds.value
            repository.toggleLike(post, isLiked).onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "पसंद अपडेट नहीं हो सकी।"
            }
        }
    }

    fun toggleBookmark(postId: String) {
        viewModelScope.launch {
            val isSaved = postId in bookmarkedPostIds.value
            repository.toggleBookmark(postId, isSaved).fold(
                onSuccess = {
                    _statusMessage.value = if (isSaved) "सहेजी गई सूची से हटाया गया।" else "पोस्ट सहेजी गई!"
                },
                onFailure = { e ->
                    _statusMessage.value = e.localizedMessage ?: "बुकमार्क अपडेट नहीं हो सका।"
                }
            )
        }
    }

    fun toggleFollow(targetUserId: String) {
        if (targetUserId == currentUserId) return
        viewModelScope.launch {
            val isFollowing = targetUserId in followingIds.value
            repository.toggleFollow(targetUserId, isFollowing).onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "फ़ॉलो स्थिति बदल नहीं सकी।"
            }
        }
    }

    fun addComment(post: Post, text: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val profile = (myProfileState.value as? UiState.Success)?.data
            repository.addComment(post, text, profile).fold(
                onSuccess = { onSuccess() },
                onFailure = { e -> _statusMessage.value = e.localizedMessage ?: "टिप्पणी नहीं जोड़ी जा सकी।" }
            )
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(postId, commentId).onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "टिप्पणी हटाई नहीं जा सकी।"
            }
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfile(displayName, handle, bio)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _statusMessage.value = "प्रोफ़ाइल सहेजी गई!"
                    onSuccess()
                },
                onFailure = { e ->
                    _statusMessage.value = e.localizedMessage ?: "प्रोफ़ाइल सहेजी नहीं जा सकी।"
                }
            )
        }
    }

    fun sharePost(context: Context, post: Post) {
        val shareText = buildString {
            append("${post.authorName} (${post.authorHandle}) — विजय मीडिया\n\n")
            append(post.content)
            append("\n\n#${post.category}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "विजय मीडिया पोस्ट साझा करें"))
    }

    private companion object {
        const val TAG = "VijayMediaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
