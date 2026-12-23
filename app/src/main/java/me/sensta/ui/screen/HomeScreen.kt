package me.sensta.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import me.domain.repository.NuboResponse
import me.sensta.ui.navigation.Screen
import me.sensta.ui.navigation.common.LocalNavController
import me.sensta.ui.screen.home.HomeNewsTicker
import me.sensta.ui.screen.home.HomeQuickActions
import me.sensta.ui.screen.home.PhotoError
import me.sensta.ui.screen.home.PhotoList
import me.sensta.util.AppNotification
import me.sensta.viewmodel.local.LocalAuthViewModel
import me.sensta.viewmodel.local.LocalHomeViewModel
import me.sensta.viewmodel.local.LocalNewsViewModel
import me.sensta.viewmodel.local.LocalNotificationViewModel

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val authViewModel = LocalAuthViewModel.current
    val homeViewModel = LocalHomeViewModel.current
    val notiViewModel = LocalNotificationViewModel.current
    val user by authViewModel.user
    val uncheckedNotification by notiViewModel.hasUncheckedNotification
    val posts by homeViewModel.posts
    val headlines by LocalNewsViewModel.current.headlines
    val navController = LocalNavController.current

    LaunchedEffect(user) {
        homeViewModel.refreshForUser(user.uid)

        if (user.token.isNotEmpty()) {
            notiViewModel.loadNotifications()
            if (uncheckedNotification) {
                val notifications = notiViewModel.getNotification(user.token, 20)
                AppNotification.check(context, notifications)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 사진 목록 가져오기
        when (val photoResponse = posts) {
            is NuboResponse.Loading -> LoadingScreen()
            is NuboResponse.Success -> PhotoList(photoResponse.data)
            is NuboResponse.Error -> PhotoError(
                message = photoResponse.message,
                onRetry = { homeViewModel.refresh(resetPaging = true) }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(1f)
        ) {
            HomeQuickActions(modifier = Modifier.align(Alignment.End))
            HomeNewsTicker(
                headlines = headlines,
                onOpenArticle = { navController.navigate(Screen.News.article(it.uid)) },
                onOpenList = { navController.navigate(Screen.News.route) { launchSingleTop = true } },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}
