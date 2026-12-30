package com.inboxdeck.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.inboxdeck.ui.backlog.BacklogScreen
import com.inboxdeck.ui.components.RoundIconButton
import com.inboxdeck.ui.detail.DetailScreen
import com.inboxdeck.ui.lists.DoneScreen
import com.inboxdeck.ui.lists.SearchScreen
import com.inboxdeck.ui.lists.TodosScreen
import com.inboxdeck.ui.settings.SettingsScreen
import com.inboxdeck.ui.signin.SignInScreen
import com.inboxdeck.ui.stack.StackScreen
import com.inboxdeck.ui.theme.InboxDeckTheme

@Composable
fun InboxDeckApp(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val signedIn by vm.signedIn.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    var viewAsList by rememberSaveable { mutableStateOf(false) }

    InboxDeckTheme(settings.appearance, theme) {
        if (!signedIn) {
            SignInScreen(vm)
            return@InboxDeckTheme
        }
        val backStackEntry by navController.currentBackStackEntryAsState()
        val route = backStackEntry?.destination?.route.orEmpty()
        val showBottomBar = route in setOf("stack", "todos", "done", "backlog")

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    InboxDeckBottomBar(
                        currentRoute = route,
                        onNavigate = { target ->
                            navController.navigate(target) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onSearch = { navController.navigate("search") },
                        onSettings = { navController.navigate("settings") },
                    )
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                NavHost(
                    navController = navController,
                    startDestination = "stack",
                    enterTransition = {
                        fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 14 }
                    },
                    exitTransition = { fadeOut(tween(120)) },
                    popEnterTransition = { fadeIn(tween(180)) },
                    popExitTransition = {
                        fadeOut(tween(140)) + slideOutHorizontally(tween(220)) { it / 14 }
                    },
                ) {
                    composable("stack") {
                        StackScreen(
                            vm = vm,
                            viewAsList = viewAsList,
                            onToggleViewAsList = { viewAsList = !viewAsList },
                            onOpenThread = { id -> navController.navigate("detail/$id") },
                            onOpenReply = { thread -> navController.navigate("detail/${thread.id}?reply=true") },
                            onOpenDone = { navController.navigate("done") },
                        )
                    }
                    composable("todos") {
                        TodosScreen(vm, onOpenThread = { id -> navController.navigate("detail/$id") })
                    }
                    composable("done") {
                        DoneScreen(vm, onOpenThread = { id -> navController.navigate("detail/$id") })
                    }
                    composable("backlog") {
                        BacklogScreen(vm)
                    }
                    composable("search") {
                        SearchScreen(
                            vm = vm,
                            onOpenThread = { id -> navController.navigate("detail/$id") },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("settings") {
                        SettingsScreen(vm, onBack = { navController.popBackStack() })
                    }
                    composable("detail/{threadId}?reply={reply}") { entry ->
                        val threadId = entry.arguments?.getString("threadId").orEmpty()
                        val openReply = entry.arguments?.getString("reply") == "true"
                        DetailScreen(vm = vm, threadId = threadId, onBack = { navController.popBackStack() }, openReply = openReply)
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxDeckBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)),
        ) {
            Row(Modifier.padding(4.dp)) {
                BottomTab(Icons.Rounded.Inbox, "New", currentRoute == "stack") { onNavigate("stack") }
                BottomTab(Icons.Rounded.Schedule, "Todos", currentRoute == "todos") { onNavigate("todos") }
                BottomTab(Icons.Rounded.CheckCircle, "Done", currentRoute == "done") { onNavigate("done") }
                BottomTab(Icons.Rounded.UnfoldMore, "Backlog", currentRoute == "backlog") { onNavigate("backlog") }
            }
        }
        Spacer(Modifier.weight(1f))
        RoundIconButton(Icons.Rounded.Search, "Search", onClick = onSearch, size = 42.dp)
        Spacer(Modifier.width(8.dp))
        RoundIconButton(Icons.Rounded.AccountCircle, "Settings", onClick = onSettings, size = 42.dp)
    }
}

@Composable
private fun BottomTab(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(2.dp)
            .background(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                CircleShape,
            )
            .size(40.dp)
            .clickable(onClick = onClick),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
    }
}
