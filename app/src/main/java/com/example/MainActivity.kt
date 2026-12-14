package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.Post
import com.example.data.PublicProfile
import com.example.data.SocialRepository
import com.example.data.UiState
import com.example.ui.AuthScreen
import com.example.ui.ComposePostScreen
import com.example.ui.EditProfileDialog
import com.example.ui.ExploreTab
import com.example.ui.HomeFeedTab
import com.example.ui.PostDetailScreen
import com.example.ui.ProfileTab
import com.example.ui.SavedTab
import com.example.ui.VijayMediaViewModel
import com.example.ui.theme.VijayMediaTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val APP_CHECK_TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(APP_CHECK_TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(APP_CHECK_TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(APP_CHECK_TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(APP_CHECK_TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(APP_CHECK_TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(APP_CHECK_TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(APP_CHECK_TAG, "Failed to initialize Firebase App Check", e)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            VijayMediaTheme {
                AppNavigation()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private enum class BottomTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    EXPLORE(R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    SAVED(R.string.nav_saved, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_saved"),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            VijayMediaAppShell(currentUser = user)
        }
    }
}

@Composable
private fun VijayMediaAppShell(currentUser: FirebaseUser) {
    val currentUserId = currentUser.uid
    val viewModel: VijayMediaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VijayMediaViewModel(SocialRepository(db), currentUserId)
            }
        }
    )

    LaunchedEffect(currentUserId) {
        viewModel.initializeUserProfile(currentUser)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPostsState.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val bookmarkedPostIds by viewModel.bookmarkedPostIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    var selectedTab by remember { mutableStateOf(BottomTab.HOME) }
    var showComposer by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var selectedPostId by remember { mutableStateOf<String?>(null) }
    var viewingCreatorId by remember { mutableStateOf<String?>(null) }
    var editingProfile by remember { mutableStateOf<PublicProfile?>(null) }

    LaunchedEffect(selectedPostId) {
        viewModel.selectPostForComments(selectedPostId)
    }

    if (editingProfile != null) {
        EditProfileDialog(
            profile = editingProfile!!,
            isBusy = isBusy,
            onDismiss = { editingProfile = null },
            onSave = { displayName, handle, bio ->
                viewModel.updateProfile(displayName, handle, bio) {
                    editingProfile = null
                }
            }
        )
    }

    // Secondary full-screen routes (with BackHandler inside each composable)
    val activePost = remember(selectedPostId, postsState, myPostsState) {
        if (selectedPostId == null) null
        else {
            (postsState as? UiState.Success)?.data?.firstOrNull { it.id == selectedPostId }
                ?: (myPostsState as? UiState.Success)?.data?.firstOrNull { it.id == selectedPostId }
        }
    }

    when {
        showComposer || editingPost != null -> {
            ComposePostScreen(
                editingPost = editingPost,
                isBusy = isBusy,
                onBack = {
                    showComposer = false
                    editingPost = null
                },
                onSubmitNew = { content, category, visibility, presetKey, imageData ->
                    viewModel.createPost(content, category, visibility, presetKey, imageData) {
                        showComposer = false
                    }
                },
                onSubmitEdit = { postId, content, category, visibility ->
                    viewModel.updatePost(postId, content, category, visibility) {
                        editingPost = null
                    }
                }
            )
        }
        activePost != null -> {
            PostDetailScreen(
                post = activePost,
                commentsState = commentsState,
                currentUserId = currentUserId,
                isLiked = activePost.id in likedPostIds,
                isBookmarked = activePost.id in bookmarkedPostIds,
                isFollowingAuthor = activePost.authorId in followingIds,
                onBack = { selectedPostId = null },
                onAuthorClick = { authorId ->
                    selectedPostId = null
                    if (authorId == currentUserId) {
                        selectedTab = BottomTab.PROFILE
                    } else {
                        viewingCreatorId = authorId
                    }
                },
                onToggleLike = { viewModel.toggleLike(it) },
                onToggleBookmark = { viewModel.toggleBookmark(it) },
                onToggleFollow = { viewModel.toggleFollow(it) },
                onShare = { viewModel.sharePost(context, it) },
                onEditPost = { editingPost = it },
                onDeletePost = { viewModel.deletePost(it) },
                onSendComment = { text, onDone -> viewModel.addComment(activePost, text, onDone) },
                onDeleteComment = { commentId -> viewModel.deleteComment(activePost.id, commentId) }
            )
        }
        viewingCreatorId != null -> {
            val creatorId = viewingCreatorId!!
            val creatorProfile = remember(creatorId, profilesState) {
                (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == creatorId }
            }
            val creatorPosts = remember(creatorId, postsState) {
                when (val s = postsState) {
                    is UiState.Success -> UiState.Success(s.data.filter { it.authorId == creatorId })
                    is UiState.Loading -> UiState.Loading
                    is UiState.Error -> UiState.Error(s.message)
                }
            }
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ProfileTab(
                        profileState = UiState.Success(creatorProfile),
                        postsState = creatorPosts,
                        currentUserId = currentUserId,
                        likedPostIds = likedPostIds,
                        bookmarkedPostIds = bookmarkedPostIds,
                        followingIds = followingIds,
                        isOwnProfile = false,
                        onBack = { viewingCreatorId = null },
                        onEditProfile = {},
                        onSignOut = {},
                        onToggleFollow = { viewModel.toggleFollow(it) },
                        onAuthorClick = {},
                        onPostClick = { selectedPostId = it.id },
                        onToggleLike = { viewModel.toggleLike(it) },
                        onToggleBookmark = { viewModel.toggleBookmark(it) },
                        onShare = { viewModel.sharePost(context, it) },
                        onEditPost = {},
                        onDeletePost = {}
                    )
                }
            }
        }
        else -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar {
                                BottomTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        if (selectedTab != BottomTab.SAVED) {
                            ExtendedFloatingActionButton(
                                onClick = { showComposer = true },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text("पोस्ट") },
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_create_post")
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(modifier = Modifier.weight(1f))
                                BottomTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val openAuthor: (String) -> Unit = { authorId ->
                                if (authorId == currentUserId) {
                                    selectedTab = BottomTab.PROFILE
                                } else {
                                    viewingCreatorId = authorId
                                }
                            }

                            when (selectedTab) {
                                BottomTab.HOME -> HomeFeedTab(
                                    postsState = postsState,
                                    currentUserId = currentUserId,
                                    likedPostIds = likedPostIds,
                                    bookmarkedPostIds = bookmarkedPostIds,
                                    followingIds = followingIds,
                                    onCreatePostClick = { showComposer = true },
                                    onAuthorClick = openAuthor,
                                    onPostClick = { selectedPostId = it.id },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                                    onToggleFollow = { viewModel.toggleFollow(it) },
                                    onShare = { viewModel.sharePost(context, it) },
                                    onEditPost = { editingPost = it },
                                    onDeletePost = { viewModel.deletePost(it) }
                                )
                                BottomTab.EXPLORE -> ExploreTab(
                                    postsState = postsState,
                                    profilesState = profilesState,
                                    currentUserId = currentUserId,
                                    likedPostIds = likedPostIds,
                                    bookmarkedPostIds = bookmarkedPostIds,
                                    followingIds = followingIds,
                                    onAuthorClick = openAuthor,
                                    onPostClick = { selectedPostId = it.id },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                                    onToggleFollow = { viewModel.toggleFollow(it) },
                                    onShare = { viewModel.sharePost(context, it) },
                                    onEditPost = { editingPost = it },
                                    onDeletePost = { viewModel.deletePost(it) }
                                )
                                BottomTab.SAVED -> SavedTab(
                                    postsState = postsState,
                                    currentUserId = currentUserId,
                                    likedPostIds = likedPostIds,
                                    bookmarkedPostIds = bookmarkedPostIds,
                                    followingIds = followingIds,
                                    onAuthorClick = openAuthor,
                                    onPostClick = { selectedPostId = it.id },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                                    onToggleFollow = { viewModel.toggleFollow(it) },
                                    onShare = { viewModel.sharePost(context, it) },
                                    onEditPost = { editingPost = it },
                                    onDeletePost = { viewModel.deletePost(it) }
                                )
                                BottomTab.PROFILE -> ProfileTab(
                                    profileState = myProfileState,
                                    postsState = myPostsState,
                                    currentUserId = currentUserId,
                                    likedPostIds = likedPostIds,
                                    bookmarkedPostIds = bookmarkedPostIds,
                                    followingIds = followingIds,
                                    isOwnProfile = true,
                                    onEditProfile = { editingProfile = it },
                                    onSignOut = {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    },
                                    onToggleFollow = {},
                                    onAuthorClick = openAuthor,
                                    onPostClick = { selectedPostId = it.id },
                                    onToggleLike = { viewModel.toggleLike(it) },
                                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                                    onShare = { viewModel.sharePost(context, it) },
                                    onEditPost = { editingPost = it },
                                    onDeletePost = { viewModel.deletePost(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
