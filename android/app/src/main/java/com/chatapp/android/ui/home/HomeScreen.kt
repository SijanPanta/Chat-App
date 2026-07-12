package com.chatapp.android.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.chatapp.android.di.AppContainer
import com.chatapp.android.ui.chat.ChatHubScreen
import com.chatapp.android.ui.feed.FeedScreen
import com.chatapp.android.ui.profile.ProfileScreen

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenChat: (String, String) -> Unit,
    onLoggedOut: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    colors = navItemColors,
                    icon = {
                        Icon(
                            if (tab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "Feed",
                        )
                    },
                    label = { Text("Feed") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    colors = navItemColors,
                    icon = {
                        Icon(
                            if (tab == 1) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Chat",
                        )
                    },
                    label = { Text("Chat") },
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    colors = navItemColors,
                    icon = {
                        Icon(
                            if (tab == 2) Icons.Filled.Person else Icons.Outlined.Person,
                            contentDescription = "Profile",
                        )
                    },
                    label = { Text("Profile") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            Crossfade(
                targetState = tab,
                animationSpec = tween(180),
                label = "HomeTabCrossfade",
            ) { currentTab ->
                when (currentTab) {
                    0 -> FeedScreen(container, onOpenChat)
                    1 -> ChatHubScreen(container, onOpenChat)
                    else -> ProfileScreen(container, onLoggedOut)
                }
            }
        }
    }
}
