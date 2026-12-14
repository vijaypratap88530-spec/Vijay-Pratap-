package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Post
import com.example.data.PostCategories
import com.example.data.PostComment
import com.example.data.PublicProfile
import com.example.data.UiState
import kotlinx.coroutines.launch

@Composable
fun ProfileTab(
    profileState: UiState<PublicProfile?>,
    postsState: UiState<List<Post>>,
    currentUserId: String,
    likedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    followingIds: Set<String>,
    isOwnProfile: Boolean,
    onBack: (() -> Unit)? = null,
    onEditProfile: (PublicProfile) -> Unit,
    onSignOut: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    onToggleLike: (Post) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onShare: (Post) -> Unit,
    onEditPost: (Post) -> Unit,
    onDeletePost: (String) -> Unit
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val profile = (profileState as? UiState.Success)?.data
    val isFollowing = profile != null && profile.userId in followingIds

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Warm Editorial Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                )

                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 86.dp, start = 20.dp, end = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        UserAvatar(
                            photoUrl = profile?.photoUrl,
                            displayName = profile?.displayName ?: "विजय मीडिया",
                            size = 86.dp
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isOwnProfile) {
                                if (profile != null) {
                                    OutlinedButton(
                                        onClick = { onEditProfile(profile) },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("edit_profile_button")
                                    ) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.profile_edit))
                                    }
                                }
                                IconButton(
                                    onClick = onSignOut,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = stringResource(R.string.profile_sign_out),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else if (profile != null) {
                                if (isFollowing) {
                                    OutlinedButton(
                                        onClick = { onToggleFollow(profile.userId) },
                                        shape = CircleShape
                                    ) {
                                        Text(stringResource(R.string.profile_following))
                                    }
                                } else {
                                    Button(
                                        onClick = { onToggleFollow(profile.userId) },
                                        shape = CircleShape
                                    ) {
                                        Text(stringResource(R.string.profile_follow))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = profile?.displayName ?: "लोड हो रहा है…",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (profile != null && profile.handle.isNotBlank()) {
                        Text(
                            text = profile.handle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (profile != null && profile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stats Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileStatCard(
                            count = profile?.postsCount ?: 0L,
                            label = stringResource(R.string.profile_posts_count),
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatCard(
                            count = profile?.followersCount ?: 0L,
                            label = stringResource(R.string.profile_followers_count),
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatCard(
                            count = profile?.followingCount ?: 0L,
                            label = stringResource(R.string.profile_following_count),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(
                            if (isOwnProfile) R.string.profile_my_posts else R.string.profile_creator_posts
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        when (postsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item { ErrorStateCard(message = postsState.message) }
            }
            is UiState.Success -> {
                if (postsState.data.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.profile_no_posts),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(postsState.data, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            currentUserId = currentUserId,
                            isLiked = post.id in likedPostIds,
                            isBookmarked = post.id in bookmarkedPostIds,
                            isFollowingAuthor = post.authorId in followingIds,
                            onAuthorClick = onAuthorClick,
                            onPostClick = onPostClick,
                            onToggleLike = onToggleLike,
                            onToggleBookmark = onToggleBookmark,
                            onToggleFollow = onToggleFollow,
                            onShare = onShare,
                            onEditPost = onEditPost,
                            onDeletePost = onDeletePost,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    count: Long,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ComposePostScreen(
    editingPost: Post?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitNew: (content: String, category: String, visibility: String, presetKey: String?, imageData: String?) -> Unit,
    onSubmitEdit: (postId: String, content: String, category: String, visibility: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var content by remember(editingPost) { mutableStateOf(editingPost?.content ?: "") }
    var selectedCategory by remember(editingPost) { mutableStateOf(editingPost?.category ?: PostCategories.ALL.first()) }
    var visibility by remember(editingPost) { mutableStateOf(editingPost?.visibility ?: "public") }
    var presetImageKey by remember(editingPost) { mutableStateOf(editingPost?.presetImageKey) }
    var imageData by remember(editingPost) { mutableStateOf(editingPost?.imageData) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    val encoded = compressImageUriToBase64(context, uri)
                    if (encoded != null) {
                        imageData = encoded
                        presetImageKey = null
                        photoError = null
                    } else {
                        photoError = "यह फ़ोटो संसाधित नहीं हो सकी। कृपया दूसरी फ़ोटो चुनें।"
                    }
                }
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (editingPost == null) R.string.compose_title else R.string.compose_edit_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (editingPost == null) {
                                onSubmitNew(content, selectedCategory, visibility, presetImageKey, imageData)
                            } else {
                                onSubmitEdit(editingPost.id, content, selectedCategory, visibility)
                            }
                        },
                        enabled = !isBusy && content.trim().length in 1..500,
                        shape = CircleShape,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("publish_post_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                stringResource(
                                    if (editingPost == null) R.string.compose_publish else R.string.compose_save_changes
                                )
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = content,
                onValueChange = { if (it.length <= 500) content = it },
                placeholder = { Text(stringResource(R.string.compose_hint)) },
                minLines = 5,
                maxLines = 10,
                shape = RoundedCornerShape(18.dp),
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.compose_char_limit_hint))
                        Text("${content.length}/500")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_content_input")
            )

            // Visibility Selector
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = visibility == "public",
                    onClick = { visibility = "public" },
                    label = { Text("सार्वजनिक") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                )
                FilterChip(
                    selected = visibility == "private",
                    onClick = { visibility = "private" },
                    label = { Text("केवल मैं (निजी)") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                )
            }

            // Category Selection
            Column {
                Text(
                    text = stringResource(R.string.compose_category_label),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PostCategories.ALL.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
            }

            // Media Attachment (only for new post creation)
            if (editingPost == null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.compose_media_label),
                        style = MaterialTheme.typography.titleSmall
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("pick_photo_button")
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.compose_pick_photo))
                        }

                        FilterChip(
                            selected = presetImageKey == "jaipur",
                            onClick = {
                                presetImageKey = if (presetImageKey == "jaipur") null else "jaipur"
                                imageData = null
                            },
                            label = { Text(stringResource(R.string.compose_preset_jaipur)) }
                        )

                        FilterChip(
                            selected = presetImageKey == "chai",
                            onClick = {
                                presetImageKey = if (presetImageKey == "chai") null else "chai"
                                imageData = null
                            },
                            label = { Text(stringResource(R.string.compose_preset_chai)) }
                        )
                    }

                    if (photoError != null) {
                        Text(
                            text = photoError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (!presetImageKey.isNullOrBlank() || !imageData.isNullOrBlank()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            PostMediaImage(
                                presetImageKey = presetImageKey,
                                imageData = imageData,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            )
                            IconButton(
                                onClick = {
                                    presetImageKey = null
                                    imageData = null
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.compose_remove_photo)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    post: Post,
    commentsState: UiState<List<PostComment>>,
    currentUserId: String,
    isLiked: Boolean,
    isBookmarked: Boolean,
    isFollowingAuthor: Boolean,
    onBack: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onToggleLike: (Post) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onShare: (Post) -> Unit,
    onEditPost: (Post) -> Unit,
    onDeletePost: (String) -> Unit,
    onSendComment: (String, () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var commentDraft by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.comments_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { if (it.length <= 300) commentDraft = it },
                        placeholder = { Text(stringResource(R.string.comments_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val clean = commentDraft.trim()
                            if (clean.isNotEmpty()) {
                                onSendComment(clean) { commentDraft = "" }
                            }
                        },
                        enabled = commentDraft.trim().isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (commentDraft.trim().isNotEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            )
                            .testTag("send_comment_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.comments_send),
                            tint = if (commentDraft.trim().isNotEmpty()) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PostCard(
                    post = post,
                    currentUserId = currentUserId,
                    isLiked = isLiked,
                    isBookmarked = isBookmarked,
                    isFollowingAuthor = isFollowingAuthor,
                    onAuthorClick = onAuthorClick,
                    onPostClick = {},
                    onToggleLike = onToggleLike,
                    onToggleBookmark = onToggleBookmark,
                    onToggleFollow = onToggleFollow,
                    onShare = onShare,
                    onEditPost = onEditPost,
                    onDeletePost = {
                        onDeletePost(it)
                        onBack()
                    }
                )
            }

            item {
                Text(
                    text = "${stringResource(R.string.comments_title)} (${post.commentsCount})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            when (commentsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item { ErrorStateCard(message = commentsState.message) }
                }
                is UiState.Success -> {
                    if (commentsState.data.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.comments_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    } else {
                        items(commentsState.data, key = { it.id }) { comment ->
                            CommentItemRow(
                                comment = comment,
                                canDelete = comment.authorId == currentUserId,
                                onAuthorClick = onAuthorClick,
                                onDelete = { onDeleteComment(comment.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentItemRow(
    comment: PostComment,
    canDelete: Boolean,
    onAuthorClick: (String) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            UserAvatar(
                photoUrl = comment.authorPhotoUrl,
                displayName = comment.authorName,
                size = 36.dp,
                modifier = Modifier.clickable { onAuthorClick(comment.authorId) }
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.clickable { onAuthorClick(comment.authorId) }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatRelativeTimeHindi(comment.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = comment.text,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (canDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "टिप्पणी हटाएँ",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EditProfileDialog(
    profile: PublicProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, handle: String, bio: String) -> Unit
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_profile_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 60) displayName = it },
                    label = { Text(stringResource(R.string.edit_profile_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { if (it.length <= 32) handle = it },
                    label = { Text(stringResource(R.string.edit_profile_handle_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 200) bio = it },
                    label = { Text(stringResource(R.string.edit_profile_bio_label)) },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, handle, bio) },
                enabled = !isBusy && displayName.trim().isNotEmpty() && handle.trim().length >= 2
            ) {
                Text(stringResource(R.string.edit_profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
