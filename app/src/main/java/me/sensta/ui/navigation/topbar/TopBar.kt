package me.sensta.ui.navigation.topbar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.currentBackStackEntryAsState
import me.data.env.Env
import me.sensta.ui.common.LocalScrollBehavior
import me.sensta.ui.navigation.Screen
import me.sensta.ui.navigation.common.LocalNavController
import me.sensta.ui.theme.displayFontFamily
import me.sensta.viewmodel.local.LocalNotificationViewModel

// 목록에서 한 단계 들어온 화면에만 뒤로 가기를 보여 준다.
private val detailRoutes = setOf(
    Screen.View.route,
    Screen.News.ARTICLE_ROUTE,
    Screen.User.route,
    Screen.UserMessage.route,
    Screen.Messages.route,
    Screen.Notification.route,
    Screen.Version.route,
    Screen.PasswordReset.route
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar() {
    val navController = LocalNavController.current
    val notiViewModel = LocalNotificationViewModel.current
    val scrollBehavior = LocalScrollBehavior.current
    val hasNotification by notiViewModel.hasUncheckedNotification
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val showNotificationIcon = currentRoute != Screen.Login.route
    val sectionTitle = when (currentRoute) {
        Screen.Explorer.route -> "DISCOVER"
        Screen.News.route, Screen.News.ARTICLE_ROUTE -> "NEWSROOM"
        Screen.Messages.route -> "DIRECT MESSAGES"
        Screen.Upload.route -> "PUBLISH"
        Screen.Profile.route -> "PROFILE"
        Screen.Notification.route -> "ACTIVITY"
        Screen.PasswordReset.route -> "RESET PASSWORD"
        Screen.View.route -> "PHOTO STORY"
        Screen.User.route -> "PHOTOGRAPHER"
        Screen.UserMessage.route -> "MESSAGE"
        Screen.Version.route -> "ABOUT"
        else -> "CURATED PHOTOGRAPHY"
    }

    TopAppBar(
        navigationIcon = {
            if (currentRoute in detailRoutes && navController.previousBackStackEntry != null) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.ArrowBack,
                        contentDescription = "뒤로"
                    )
                }
            }
        },
        title = {
            Column(
                modifier = Modifier.clickable {
                    navController.navigate(Screen.Home.route) {
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            ) {
                Text(
                    text = Env.TITLE.uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = displayFontFamily,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp
                    )
                )
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 1.3.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background
        ),
        actions = {
            if (showNotificationIcon) {
                NotificationIcon(hasNotification)
            }
        }
    )
}
