package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Post
import com.example.data.PostCategories
import com.example.data.PublicProfile
import com.example.data.UiState

@Composable
fun HomeFeedTab(
    postsState: UiState<List<Post>>,
    currentUserId: String,
    likedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    followingIds: Set<String>,
    onCreatePostClick: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    onToggleLike: (Post) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onShare: (Post) -> Unit,
    onEditPost: (Post) -> Unit,
    onDeletePost: (String) -> Unit
) {
    var feedMode by remember { mutableIntStateOf(0) } // 0 = सभी पोस्ट, 1 = फ़ॉलोइंग
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Editorial Top Brand Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_vijay_media_logo),
                            contentDescription = stringResource(R.string.cd_app_logo),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ताज़ा विचार और रचनात्मक कहानियाँ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Feed Scope Toggle Pills
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FeedScopePill(
                            label = stringResource(R.string.feed_tab_all),
                            selected = feedMode == 0,
                            onClick = { feedMode = 0 },
                            tag = "feed_scope_all"
                        )
                        FeedScopePill(
                            label = stringResource(R.string.feed_tab_following),
                            selected = feedMode == 1,
                            onClick = { feedMode = 1 },
                            tag = "feed_scope_following"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Category Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("सभी") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                    items(PostCategories.ALL) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = if (selectedCategory == category) null else category
                            },
                            label = { Text(category) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        }

        when (postsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is UiState.Error -> {
                ErrorStateCard(message = postsState.message)
            }
            is UiState.Success -> {
                val filteredPosts = remember(postsState.data, feedMode, selectedCategory, followingIds, currentUserId) {
                    postsState.data.filter { post ->
                        val matchesMode = if (feedMode == 1) {
                            post.authorId in followingIds || post.authorId == currentUserId
                        } else true
                        val matchesCat = selectedCategory == null || post.category == selectedCategory
                        matchesMode && matchesCat
                    }
                }

                if (filteredPosts.isEmpty()) {
                    EmptyStateCard(
                        title = stringResource(
                            if (feedMode == 1 && followingIds.isEmpty()) R.string.feed_following_empty_title
                            else R.string.feed_empty_title
                        ),
                        subtitle = stringResource(
                            if (feedMode == 1 && followingIds.isEmpty()) R.string.feed_following_empty_subtitle
                            else R.string.feed_empty_subtitle
                        ),
                        actionLabel = stringResource(R.string.action_create_post),
                        onActionClick = onCreatePostClick
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filteredPosts, key = { it.id }) { post ->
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
                                onDeletePost = onDeletePost
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedScopePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun ExploreTab(
    postsState: UiState<List<Post>>,
    profilesState: UiState<List<PublicProfile>>,
    currentUserId: String,
    likedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    followingIds: Set<String>,
    onAuthorClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    onToggleLike: (Post) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onShare: (Post) -> Unit,
    onEditPost: (Post) -> Unit,
    onDeletePost: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.nav_explore),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.explore_search_hint)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "साफ़ करें")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Creators Section
            if (profilesState is UiState.Success && profilesState.data.isNotEmpty()) {
                val cleanQuery = query.trim().lowercase()
                val matchingProfiles = profilesState.data.filter { profile ->
                    cleanQuery.isEmpty() ||
                        profile.displayName.lowercase().contains(cleanQuery) ||
                        profile.handle.lowercase().contains(cleanQuery) ||
                        profile.bio.lowercase().contains(cleanQuery)
                }
                if (matchingProfiles.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.explore_creators_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(matchingProfiles, key = { it.userId }) { profile ->
                                CreatorPreviewCard(
                                    profile = profile,
                                    isCurrentUser = profile.userId == currentUserId,
                                    isFollowing = profile.userId in followingIds,
                                    onCardClick = { onAuthorClick(profile.userId) },
                                    onFollowClick = { onToggleFollow(profile.userId) }
                                )
                            }
                        }
                    }
                }
            }

            // Trending Categories
            item {
                Text(
                    text = stringResource(R.string.explore_trending_topics),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PostCategories.ALL) { category ->
                        FilterChip(
                            selected = selectedTopic == category,
                            onClick = {
                                selectedTopic = if (selectedTopic == category) null else category
                            },
                            label = { Text("#$category") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }

            // Posts Search Results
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
                    val cleanQuery = query.trim().lowercase()
                    val matchedPosts = postsState.data.filter { post ->
                        val matchesTopic = selectedTopic == null || post.category == selectedTopic
                        val matchesText = cleanQuery.isEmpty() ||
                            post.content.lowercase().contains(cleanQuery) ||
                            post.authorName.lowercase().contains(cleanQuery) ||
                            post.authorHandle.lowercase().contains(cleanQuery) ||
                            post.category.lowercase().contains(cleanQuery)
                        matchesTopic && matchesText
                    }

                    if (matchedPosts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = stringResource(R.string.explore_no_results),
                                subtitle = "कोई अलग शब्द या श्रेणी आज़माएँ।"
                            )
                        }
                    } else {
                        items(matchedPosts, key = { it.id }) { post ->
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
                                onDeletePost = onDeletePost
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorPreviewCard(
    profile: PublicProfile,
    isCurrentUser: Boolean,
    isFollowing: Boolean,
    onCardClick: () -> Unit,
    onFollowClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(168.dp)
            .clickable { onCardClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UserAvatar(
                photoUrl = profile.photoUrl,
                displayName = profile.displayName,
                size = 54.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = profile.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = profile.handle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${profile.followersCount} फ़ॉलोअर्स",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (!isCurrentUser) {
                if (isFollowing) {
                    OutlinedButton(
                        onClick = onFollowClick,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.profile_following),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                } else {
                    Button(
                        onClick = onFollowClick,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.profile_follow),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = CircleShape
                ) {
                    Text(
                        text = "आप",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SavedTab(
    postsState: UiState<List<Post>>,
    currentUserId: String,
    likedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    followingIds: Set<String>,
    onAuthorClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    onToggleLike: (Post) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onShare: (Post) -> Unit,
    onEditPost: (Post) -> Unit,
    onDeletePost: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.saved_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        when (postsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateCard(message = postsState.message)
            }
            is UiState.Success -> {
                val savedPosts = remember(postsState.data, bookmarkedPostIds) {
                    postsState.data.filter { it.id in bookmarkedPostIds }
                }
                if (savedPosts.isEmpty()) {
                    EmptyStateCard(
                        title = stringResource(R.string.saved_empty_title),
                        subtitle = stringResource(R.string.saved_empty_subtitle)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(savedPosts, key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                currentUserId = currentUserId,
                                isLiked = post.id in likedPostIds,
                                isBookmarked = true,
                                isFollowingAuthor = post.authorId in followingIds,
                                onAuthorClick = onAuthorClick,
                                onPostClick = onPostClick,
                                onToggleLike = onToggleLike,
                                onToggleBookmark = onToggleBookmark,
                                onToggleFollow = onToggleFollow,
                                onShare = onShare,
                                onEditPost = onEditPost,
                                onDeletePost = onDeletePost
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onActionClick,
                    shape = CircleShape,
                    modifier = Modifier.testTag("empty_state_action_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ErrorStateCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}
