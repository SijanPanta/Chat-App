package com.chatapp.android.ui.feed

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ModeComment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.chatapp.android.data.remote.Urls
import com.chatapp.android.data.remote.dto.Author
import com.chatapp.android.data.remote.dto.Category
import com.chatapp.android.data.remote.dto.Post
import com.chatapp.android.data.socket.ChatRooms
import com.chatapp.android.di.AppContainer
import com.chatapp.android.ui.common.AppTopBar
import com.chatapp.android.ui.common.Avatar
import com.chatapp.android.ui.common.EmptyState
import com.chatapp.android.ui.common.ErrorBlock
import com.chatapp.android.ui.common.formatDate
import com.chatapp.android.ui.theme.ChatAppTheme
import com.chatapp.android.ui.theme.Spacing
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(container: AppContainer, onOpenChat: (String, String) -> Unit) {
    val viewModel: FeedViewModel = viewModel { FeedViewModel(container.postRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val me by container.sessionStore.userFlow.collectAsStateWithLifecycle(initialValue = null)
    val listState = rememberLazyListState()
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var commentsPost by remember { mutableStateOf<Post?>(null) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .collect { last ->
                if (last >= viewModel.uiState.value.posts.lastIndex - 2) viewModel.loadMore()
            }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("New post") },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            AppTopBar(
                title = "Feed",
                windowInsets = WindowInsets(0, 0, 0, 0),
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                },
            )
            state.error?.let {
                ErrorBlock(it, Modifier.padding(horizontal = Spacing.Md, vertical = Spacing.Xs))
            }
            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.loading && state.posts.isEmpty() -> {
                        Box(
                            Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                    !state.refreshing && !state.loading && state.posts.isEmpty() && state.error == null -> {
                        Box(
                            Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            EmptyState(
                                "No posts yet. Be the first to post!",
                                icon = Icons.Outlined.ChatBubbleOutline,
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = Spacing.Md,
                                end = Spacing.Md,
                                top = Spacing.Xs,
                                bottom = 88.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Sm),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(state.posts, key = { it.postId }) { post ->
                                PostCard(
                                    post = post,
                                    canDelete = post.userId == me?.userId || me?.role?.lowercase() == "admin",
                                    canChat = me != null && post.userId != me?.userId,
                                    onLike = { viewModel.toggleLike(post) },
                                    onComments = { commentsPost = post },
                                    onDelete = { viewModel.delete(post) },
                                    onAuthorChat = {
                                        me?.let { my -> onOpenChat(ChatRooms.dm(my.userId, post.userId), post.userName) }
                                    },
                                )
                            }
                            if (state.loading) {
                                item {
                                    Box(
                                        Modifier.fillMaxWidth().padding(Spacing.Sm),
                                        contentAlignment = Alignment.Center,
                                    ) { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreatePostSheet(
            onDismiss = { showCreate = false },
            onCreate = { content, categories, uri ->
                viewModel.createPost(content, categories, uri) { showCreate = false }
            },
        )
    }

    commentsPost?.let { post ->
        CommentsSheet(
            post = post,
            repository = container.postRepository,
            onDismiss = { commentsPost = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostCard(
    post: Post,
    canDelete: Boolean,
    canChat: Boolean,
    onLike: () -> Unit,
    onComments: () -> Unit,
    onDelete: () -> Unit,
    onAuthorChat: () -> Unit,
) {
    val likeContainerColor by animateColorAsState(
        targetValue = if (post.isLiked) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "LikeContainerColor",
    )
    val likeContentColor by animateColorAsState(
        targetValue = if (post.isLiked) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "LikeContentColor",
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(Modifier.padding(Spacing.Md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(post.author?.profilePicture, post.userName, size = 42.dp)
                Spacer(Modifier.width(Spacing.Sm))
                Column(Modifier.weight(1f)) {
                    Text(post.userName, style = MaterialTheme.typography.titleSmall)
                    formatDate(post.createdAt)?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (canChat) {
                    FilledTonalIconButton(
                        onClick = onAuthorChat,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Message author",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.Sm))
            Text(post.content, style = MaterialTheme.typography.bodyLarge)
            post.imageUrl?.let { image ->
                AsyncImage(
                    model = Urls.image(image),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.Sm)
                        .clip(MaterialTheme.shapes.medium),
                )
            }
            if (post.categories.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    modifier = Modifier.padding(top = Spacing.Sm),
                ) {
                    post.categories.forEach { category ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Text(
                                "#${category.name}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = Spacing.Sm, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.Sm))
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onLike,
                    shape = CircleShape,
                    color = likeContainerColor,
                    contentColor = likeContentColor,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.Sm, vertical = Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            if (post.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like",
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            "${post.likesCount}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Surface(
                    onClick = onComments,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.Sm, vertical = Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Outlined.ModeComment,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text("Comments", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private val previewPost = Post(
    postId = 1,
    userId = "u1",
    userName = "Ada Lovelace",
    content = "Just shipped the new Material You theme. Calm surfaces, one clear action, no clutter.",
    likesCount = 12,
    isLiked = true,
    createdAt = "2026-12-11T10:00:00Z",
    categories = listOf(Category(1, "design"), Category(2, "android")),
    author = Author("u1", "Ada Lovelace"),
)

@Preview(name = "Post - light", showBackground = true)
@Preview(name = "Post - dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Post - large font", showBackground = true, fontScale = 1.5f)
@Composable
private fun PostCardPreview() {
    ChatAppTheme(dynamicColor = false) {
        PostCard(
            post = previewPost,
            canDelete = true,
            canChat = true,
            onLike = {},
            onComments = {},
            onDelete = {},
            onAuthorChat = {},
        )
    }
}
