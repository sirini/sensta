package me.sensta.ui.screen.notification

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.domain.model.board.NuboBoard
import me.domain.model.home.NotificationType
import me.domain.model.home.NuboNotification
import me.sensta.ui.navigation.Screen
import me.sensta.ui.navigation.common.LocalNavController
import me.sensta.util.notificationText
import me.sensta.viewmodel.local.LocalCommonViewModel
import me.sensta.viewmodel.local.LocalNotificationViewModel
import me.sensta.viewmodel.local.LocalUserChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationList(notifications: List<NuboNotification>) {
    val navController = LocalNavController.current
    val notiViewModel = LocalNotificationViewModel.current
    val userViewModel = LocalUserChatViewModel.current
    val isLoading by notiViewModel.isLoading
    val commonViewModel = LocalCommonViewModel.current
    val pullToRefreshScreen = rememberPullToRefreshState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(
                state = pullToRefreshScreen,
                isRefreshing = isLoading,
                onRefresh = { notiViewModel.loadNotifications() }
            )
    ) {
        if (notifications.isEmpty()) {
            NotificationEmpty()
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    notifications.forEach { notification ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    notiViewModel.checkNotification(notification.uid)
                                    if (notification.type == NotificationType.NOTI_CHAT_MESSAGE) {
                                        userViewModel.loadOtherUserInfo(notification.fromUser)
                                        navController.navigate(Screen.UserMessage.route) {
                                            launchSingleTop = true
                                        }
                                    } else if (notification.postUid < 1) {
                                        // 레벨이나 이모티콘 검토 알림에는 열어 볼 글이 없다.
                                        return@clickable
                                    } else if (notification.id == NuboBoard.NEWS.id) {
                                        navController.navigate(
                                            Screen.News.article(notification.postUid)
                                        )
                                    } else {
                                        commonViewModel.apply {
                                            updatePagerIndex(0)
                                            updatePostUid(notification.postUid)
                                        }
                                        navController.navigate(Screen.View.route) {
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = notiViewModel.notificationIcon(notification.type),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 12.dp)
                                )

                                Text(
                                    text = notificationText(notification.fromUser.name, notification.type),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (notification.checked) {
                                        FontWeight.Normal
                                    } else {
                                        FontWeight.Bold
                                    }
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f)
                        )
                    }
                }

                Button(
                    onClick = { notiViewModel.checkAllNotifications() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Checklist,
                        contentDescription = "check all"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "모두 읽음으로 처리")
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // 당겨서 새로고침 중일 때 로딩 화면 제공
        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}
