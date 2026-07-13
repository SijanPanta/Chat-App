package com.chatapp.android.ui

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chatapp.android.di.AppContainer
import com.chatapp.android.data.socket.ChatRooms
import com.chatapp.android.ui.auth.LoginScreen
import com.chatapp.android.ui.auth.RegisterScreen
import com.chatapp.android.ui.chat.ConversationScreen
import com.chatapp.android.ui.home.HomeScreen

private enum class StartState { Loading, LoggedOut, LoggedIn }

@Composable
fun AppNavHost(container: AppContainer) {
    var startState by remember { mutableStateOf(StartState.Loading) }

    LaunchedEffect(Unit) {
        val user = container.authRepository.restoreSession()
        startState = if (container.sessionStore.token() != null && user != null) {
            StartState.LoggedIn
        } else {
            StartState.LoggedOut
        }
    }

    if (startState == StartState.Loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()

    LaunchedEffect(Unit) {
        container.sessionExpired.collect {
            navController.navigate("login") {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (startState == StartState.LoggedIn) "home" else "login",
        enterTransition = {
            fadeIn(animationSpec = tween(220)) + slideInHorizontally(
                animationSpec = tween(260),
                initialOffsetX = { it / 10 },
            )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(180))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220))
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(200)) + slideOutHorizontally(
                animationSpec = tween(240),
                targetOffsetX = { it / 10 },
            )
        },
    ) {
        composable("login") {
            LoginScreen(
                repository = container.authRepository,
                onLoggedIn = {
                    navController.navigate("home") {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onRegister = { navController.navigate("register") },
            )
        }
        composable("register") {
            RegisterScreen(
                repository = container.authRepository,
                onRegistered = {
                    navController.navigate("home") {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable("home") {
            HomeScreen(
                container = container,
                onOpenChat = { roomId, title ->
                    navController.navigate("chat/${Uri.encode(roomId)}?title=${Uri.encode(title)}")
                },
                onLoggedOut = {
                    navController.navigate("login") {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = "chat/{roomId}?title={title}",
            arguments = listOf(
                navArgument("roomId") { type = NavType.StringType },
                navArgument("title") {
                    type = NavType.StringType
                    defaultValue = "Chat"
                },
            ),
        ) { entry ->
            ConversationScreen(
                container = container,
                roomId = entry.arguments?.getString("roomId") ?: ChatRooms.GENERAL,
                title = entry.arguments?.getString("title") ?: "Chat",
                onBack = { navController.popBackStack() },
            )
        }
    }
}
