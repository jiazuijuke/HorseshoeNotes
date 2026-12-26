package com.shiguang.notes.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.shiguang.notes.ui.screens.*
import com.shiguang.notes.ui.Brand

/** 路由表（方案 §3：6 页面） */
object Routes {
    const val LIST = "list"
    const val ROAM = "roam"
    const val RANKING = "ranking"
    const val EDIT = "edit"               // edit?noteId={id} 新建无参
    const val MANAGE = "manage"
    const val SETTINGS = "settings"
    const val HELP = "help"
}

private data class TabItem(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val tabs = listOf(
    TabItem(Routes.LIST, "笔记", Icons.Filled.Menu),
    TabItem(Routes.ROAM, "漫游", Icons.Filled.AutoStories),
    TabItem(Routes.RANKING, "落花榜", BlossomBranch),
    TabItem(Routes.MANAGE, "管理", Icons.Filled.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiguangApp() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val showBottomBar = currentRoute in listOf(
        Routes.LIST, Routes.ROAM, Routes.RANKING, Routes.MANAGE
    )

    Scaffold(
        topBar = {
            if (showBottomBar) {
                TopAppBar(
                    title = {
                        Text(
                            Brand.NAME,
                            fontFamily = FontFamily.Serif,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(Routes.LIST) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.LIST,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.LIST) { NoteListScreen(nav) }
            composable(Routes.ROAM) { RoamScreen(nav) }
            composable(Routes.RANKING) { RankingScreen() }
            composable(Routes.MANAGE) { ManageScreen(nav) }
            composable(
                route = "${Routes.EDIT}?noteId={noteId}",
                arguments = listOf(navArgument("noteId") {
                    type = NavType.LongType; defaultValue = -1L
                })
            ) { entry ->
                val noteId = entry.arguments?.getLong("noteId") ?: -1L
                NoteEditScreen(nav, if (noteId > 0) noteId else null)
            }
            composable(Routes.SETTINGS) { SettingsScreen(nav) }
            composable(Routes.HELP) { HelpScreen(nav) }
        }
    }
}

/** 编辑页等子页面的返回按钮 */
@Composable
fun BackButton(nav: NavHostController) {
    IconButton(onClick = { nav.popBackStack() }) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
    }
}
