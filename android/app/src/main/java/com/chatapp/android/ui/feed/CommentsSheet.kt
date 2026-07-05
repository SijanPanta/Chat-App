package com.chatapp.android.ui.feed

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chatapp.android.data.remote.dto.Author
import com.chatapp.android.data.remote.dto.Comment
import com.chatapp.android.data.remote.dto.Post
import com.chatapp.android.data.repository.PostRepository
import com.chatapp.android.ui.common.Avatar
import com.chatapp.android.ui.common.InlineError
import com.chatapp.android.ui.theme.ChatAppTheme
import com.chatapp.android.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    post: Post,
    repository: PostRepository,
    onDismiss: () -> Unit,
) {
    val viewModel: CommentsViewModel = viewModel(key = "comments-${post.postId}") {
        CommentsViewModel(repository, post.postId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = Spacing.Md)
                .imePadding()
                .fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Comments", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(Spacing.Xs))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        "${state.comments.size}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = Spacing.Xs, vertical = 2.dp),
                    )
                }
            }
            InlineError(state.error, Modifier.padding(top = Spacing.Xs))
            LazyColumn(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .padding(vertical = Spacing.Sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                items(state.comments, key = { it.id }) { comment ->
                    CommentRow(
                        comment = comment,
                        onReply = { viewModel.onReplyTarget(comment) },
                        onDelete = { viewModel.delete(comment) },
                    )
                    comment.reply.forEach { reply ->
                        Spacer(Modifier.height(Spacing.Xxs))
                        CommentRow(
                            comment = reply,
                            onReply = {},
                            onDelete = { viewModel.delete(reply) },
                            indented = true,
                        )
                    }
                }
            }
            state.replyTarget?.let { target ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.Xs),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.Sm, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Replying to ${target.user?.username ?: "comment"}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { viewModel.onReplyTarget(null) },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Cancel reply",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = Spacing.Md),
            ) {
                TextField(
                    value = state.draft,
                    onValueChange = viewModel::onDraftChange,
                    placeholder = {
                        Text(
                            state.replyTarget?.let {
                                "Reply to ${it.user?.username ?: "comment"}"
                            } ?: "Add a comment",
                        )
                    },
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f),
                )
                FilledIconButton(
                    onClick = viewModel::submit,
                    enabled = state.draft.isNotBlank(),
                    modifier = Modifier.padding(start = Spacing.Xs).size(48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: Comment,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    indented: Boolean = false,
) {
    Surface(
        color = if (indented) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) Spacing.Lg else 0.dp)
            .clickable(onClick = onReply),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.Sm, vertical = Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(comment.user?.profilePicture, comment.user?.username ?: "?", size = 32.dp)
            Spacer(Modifier.width(Spacing.Xs))
            Column(Modifier.weight(1f)) {
                Text(
                    comment.user?.username ?: "user",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(comment.content, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Delete comment",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private val previewComment = Comment(
    id = 1,
    content = "Love the new look, much calmer.",
    user = Author("u1", "Ada Lovelace"),
)

@Preview(name = "Comment - light", showBackground = true)
@Preview(name = "Comment - dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Comment - large font", showBackground = true, fontScale = 1.5f)
@Composable
private fun CommentRowPreview() {
    ChatAppTheme(dynamicColor = false) {
        CommentRow(comment = previewComment, onReply = {}, onDelete = {})
    }
}
