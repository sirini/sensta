package me.sensta.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import me.domain.model.auth.hasCompleteSession
import me.sensta.ui.common.LocalScrollBehavior
import me.sensta.ui.common.AchievementCelebrationDialog
import me.sensta.ui.consent.PolicyNoticeCard
import me.sensta.ui.consent.WelcomeConsentDialog
import me.sensta.ui.navigation.common.LocalNavController
import me.sensta.ui.navigation.common.LocalSnackbar
import me.sensta.ui.navigation.topbar.TopBar
import me.sensta.ui.screen.ConfigScreen
import me.sensta.ui.screen.DirectMessageListScreen
import me.sensta.ui.screen.ExplorerScreen
import me.sensta.ui.screen.HomeScreen
import me.sensta.ui.screen.LoginScreen
import me.sensta.ui.screen.NewsArticleScreen
import me.sensta.ui.screen.NewsScreen
import me.sensta.ui.screen.NotificationScreen
import me.sensta.ui.screen.PasswordResetScreen
import me.sensta.ui.screen.ProfileScreen
import me.sensta.ui.screen.SignupScreen
import me.sensta.ui.screen.UploadScreen
import me.sensta.ui.screen.UserChatScreen
import me.sensta.ui.screen.VersionScreen
import me.sensta.ui.screen.ViewScreen
import me.sensta.ui.screen.home.post.PostCardFullScreen
import me.sensta.ui.screen.view.ViewPostCommentDialog
import me.sensta.push.PushDestination
import me.sensta.push.PushDestinationResolver
import me.sensta.push.PushEvent
import me.sensta.viewmodel.AuthViewModel
import me.sensta.viewmodel.AchievementViewModel
import me.sensta.viewmodel.CommentViewModel
import me.sensta.viewmodel.CommonViewModel
import me.sensta.viewmodel.ConsentViewModel
import me.sensta.viewmodel.ExplorerViewModel
import me.sensta.viewmodel.HomeViewModel
import me.sensta.viewmodel.NewsArticleViewModel
import me.sensta.viewmodel.NewsViewModel
import me.sensta.viewmodel.NotificationViewModel
import me.sensta.viewmodel.PostViewViewModel
import me.sensta.viewmodel.ReactionViewModel
import me.sensta.viewmodel.UploadViewModel
import me.sensta.viewmodel.UserChatViewModel
import me.sensta.viewmodel.local.LocalAuthViewModel
import me.sensta.viewmodel.local.LocalAchievementViewModel
import me.sensta.viewmodel.local.LocalCommentViewModel
import me.sensta.viewmodel.local.LocalCommonViewModel
import me.sensta.viewmodel.local.LocalConsentViewModel
import me.sensta.viewmodel.local.LocalExplorerViewModel
import me.sensta.viewmodel.local.LocalHomeViewModel
import me.sensta.viewmodel.local.LocalNewsViewModel
import me.sensta.viewmodel.local.LocalNotificationViewModel
import me.sensta.viewmodel.local.LocalPostViewViewModel
import me.sensta.viewmodel.local.LocalReactionViewModel
import me.sensta.viewmodel.local.LocalUploadViewModel
import me.sensta.viewmodel.local.LocalUserChatViewModel
import me.sensta.viewmodel.uievent.CommentUiEvent
import me.sensta.viewmodel.uievent.ReactionUiEvent
import me.sensta.viewmodel.uievent.UploadUiEvent

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Config : Screen("config", "설정", Icons.Default.Settings)
    data object Explorer : Screen("explorer", "탐색", Icons.Default.Search)
    data object Home : Screen("home", "홈", Icons.Default.Home)
    data object Login : Screen("login", "로그인", Icons.AutoMirrored.Default.Login)
    data object Messages : Screen("messages", "1:1 메시지", Icons.Default.ChatBubbleOutline)
    data object News : Screen("news", "소식", Icons.Outlined.Newspaper) {
        const val ARTICLE_ROUTE = "news/{${NewsArticleViewModel.POST_UID}}"

        fun article(postUid: Int) = "news/$postUid"
    }
    data object Notification : Screen("notification", "알림", Icons.Default.Notifications)
    data object PasswordReset : Screen("password-reset", "비밀번호 재설정", Icons.Default.LockReset)
    data object Profile : Screen("profile", "내정보", Icons.Default.AccountCircle)
    data object Signup : Screen("signup", "회원가입", Icons.Default.GroupAdd)
    data object Upload : Screen("upload", "업로드", Icons.Default.AddCircleOutline)
    data object User : Screen("user", "사용자", Icons.Default.AccountBox)
    data object UserMessage : Screen("user-message", "메시지", Icons.Default.ChatBubbleOutline)
    data object View : Screen("view", "게시글", Icons.AutoMirrored.Default.Article)
    data object Version : Screen("version", "버전", Icons.Default.Verified)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(startDestination: String, initialPushEvent: PushEvent? = null) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = hiltViewModel()
    val achievementViewModel: AchievementViewModel = hiltViewModel()
    val commonViewModel: CommonViewModel = hiltViewModel()
    val commentViewModel: CommentViewModel = hiltViewModel()
    val consentViewModel: ConsentViewModel = hiltViewModel()
    val explorerViewmodel: ExplorerViewModel = hiltViewModel()
    val homeViewModel: HomeViewModel = hiltViewModel()
    val newsViewModel: NewsViewModel = hiltViewModel()
    val notiViewModel: NotificationViewModel = hiltViewModel()
    val postViewViewModel: PostViewViewModel = hiltViewModel()
    val reactionViewModel: ReactionViewModel = hiltViewModel()
    val userChatViewModel: UserChatViewModel = hiltViewModel()
    val uploadViewModel: UploadViewModel = hiltViewModel()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val showFullScreen by commonViewModel.showFullScreen
    val showCommentDialog by commonViewModel.showCommentDialog
    val commentReplyTarget by commonViewModel.commentReplyTarget
    val commentPostUid by commonViewModel.commentPostUid
    val commentBoard by commonViewModel.commentBoard
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val user by authViewModel.user
    val achievementQueue by achievementViewModel.queue
    val showWelcome by consentViewModel.showWelcome
    val policyNotice by consentViewModel.policyNotice
    val newsletterIntro by consentViewModel.newsletterIntro
    val isSavingConsent by consentViewModel.isSaving
    var openedPushArticle by rememberSaveable { mutableStateOf(false) }
    val isHomeRoute = currentRoute == Screen.Home.route
    val isDarkTheme = isSystemInDarkTheme()
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val view = LocalView.current

    LaunchedEffect(startDestination, initialPushEvent?.postUid) {
        initialPushEvent?.postUid?.takeIf { startDestination == Screen.View.route && it > 0 }
            ?.let(commonViewModel::updatePostUid)
    }

    LaunchedEffect(initialPushEvent) {
        val event = initialPushEvent ?: return@LaunchedEffect
        if (!openedPushArticle && PushDestinationResolver.resolve(event) == PushDestination.News) {
            openedPushArticle = true
            navController.navigate(Screen.News.article(event.postUid))
        }
    }

    DisposableEffect(view, isHomeRoute, isDarkTheme) {
        val window = view.context.findActivity()?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        val useDarkSystemBarIcons = !isHomeRoute && !isDarkTheme

        insetsController?.isAppearanceLightStatusBars = useDarkSystemBarIcons
        insetsController?.isAppearanceLightNavigationBars = useDarkSystemBarIcons

        onDispose {
            if (isHomeRoute) {
                insetsController?.isAppearanceLightStatusBars = !isDarkTheme
                insetsController?.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        authViewModel.refreshIfNeeded()
        consentViewModel.loadLegal()
    }

    LaunchedEffect(user.uid, user.token) {
        consentViewModel.onSession(user.uid, user.token)
        if (user.uid > 0 && user.token.isNotBlank()) {
            achievementViewModel.loadProfileAchievements(user.uid)
            achievementViewModel.check(user.token)
        } else {
            achievementViewModel.reset()
        }
    }

    LaunchedEffect(currentRoute, user.uid, user.token, user.refresh) {
        val previousRoute = navController.previousBackStackEntry?.destination?.route
        if (shouldResumeUploadAfterLogin(user.hasCompleteSession, currentRoute, previousRoute)) {
            navController.popBackStack()
        }
    }

    // 댓글 작성 다이얼로그는 모든 화면에서 열릴 수 있으므로 결과도 앱 공통 영역에서 처리한다.
    LaunchedEffect(commentViewModel, snackbarHostState) {
        commentViewModel.uiEvent.collect { event ->
            when (event) {
                CommentUiEvent.CommentRemoved -> Toast.makeText(
                    context,
                    "댓글이 삭제되었습니다",
                    Toast.LENGTH_SHORT
                ).show()
                CommentUiEvent.WroteComment -> {
                    Toast.makeText(context, "댓글을 작성했습니다", Toast.LENGTH_SHORT).show()
                    achievementViewModel.check(authViewModel.user.value.token)
                }
                CommentUiEvent.CommentEdited -> Toast.makeText(
                    context,
                    "댓글을 수정했습니다",
                    Toast.LENGTH_SHORT
                ).show()
                is CommentUiEvent.FailedToRemoveComment -> snackbarHostState.showSnackbar(
                    "댓글 삭제에 실패했습니다 (${event.message})",
                    "확인",
                    duration = SnackbarDuration.Short
                )
                is CommentUiEvent.FailedToWriteComment -> snackbarHostState.showSnackbar(
                    "댓글 작성에 실패했습니다 (${event.message})",
                    "확인",
                    duration = SnackbarDuration.Short
                )
                is CommentUiEvent.FailedToEditComment -> snackbarHostState.showSnackbar(
                    "댓글 수정에 실패했습니다 (${event.message})",
                    "확인",
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    LaunchedEffect(reactionViewModel, snackbarHostState) {
        reactionViewModel.uiEvent.collect { event ->
            when (event) {
                ReactionUiEvent.LoginRequired -> {
                    val result = snackbarHostState.showSnackbar(
                        "로그인하면 리액션을 남길 수 있습니다",
                        "로그인",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        navController.navigate(Screen.Login.route) { launchSingleTop = true }
                    }
                }
                is ReactionUiEvent.Failed -> snackbarHostState.showSnackbar(
                    "리액션을 남기지 못했습니다 (${event.message})",
                    "확인",
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    LaunchedEffect(consentViewModel) {
        consentViewModel.message.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    LaunchedEffect(uploadViewModel, achievementViewModel) {
        uploadViewModel.uiEvent.collect { event ->
            if (event is UploadUiEvent.PostUploaded) {
                achievementViewModel.check(authViewModel.user.value.token)
            }
        }
    }

    CompositionLocalProvider(
        LocalAchievementViewModel provides achievementViewModel,
        LocalNavController provides navController,
        LocalAuthViewModel provides authViewModel,
        LocalCommonViewModel provides commonViewModel,
        LocalCommentViewModel provides commentViewModel,
        LocalConsentViewModel provides consentViewModel,
        LocalExplorerViewModel provides explorerViewmodel,
        LocalHomeViewModel provides homeViewModel,
        LocalNewsViewModel provides newsViewModel,
        LocalNotificationViewModel provides notiViewModel,
        LocalPostViewViewModel provides postViewViewModel,
        LocalReactionViewModel provides reactionViewModel,
        LocalSnackbar provides snackbarHostState,
        LocalUserChatViewModel provides userChatViewModel,
        LocalUploadViewModel provides uploadViewModel,
        LocalScrollBehavior provides scrollBehavior,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            Scaffold(
                topBar = {
                    if (!isHomeRoute) TopBar()
                },
                bottomBar = {
                    if (shouldShowBottomNavigation(currentRoute, isImeVisible)) {
                        BottomNavigationBar()
                    }
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .imePadding()
                            .then(if (isHomeRoute) Modifier.navigationBarsPadding() else Modifier)
                    )
                },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Column(modifier = Modifier.padding(innerPadding)) {
                    policyNotice?.takeIf { shouldShowPolicyNotice(currentRoute) }?.let { notice ->
                        PolicyNoticeCard(
                            notice = notice,
                            isSaving = isSavingConsent,
                            onAcknowledge = consentViewModel::acknowledgePolicyNotice,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier
                            .weight(1f)
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                    ) {
                        composable(Screen.Config.route) { ConfigScreen() }
                        composable(Screen.Explorer.route) { ExplorerScreen() }
                        composable(Screen.Home.route) { HomeScreen() }
                        composable(Screen.Login.route) { LoginScreen() }
                        composable(Screen.Messages.route) { DirectMessageListScreen() }
                        composable(Screen.News.route) { NewsScreen() }
                        composable(Screen.News.ARTICLE_ROUTE) { NewsArticleScreen() }
                        composable(Screen.Notification.route) { NotificationScreen() }
                        composable(Screen.PasswordReset.route) { PasswordResetScreen() }
                        composable(Screen.Profile.route) { ProfileScreen() }
                        composable(Screen.Signup.route) { SignupScreen() }
                        composable(Screen.Upload.route) { UploadScreen() }
                        composable(Screen.User.route) {
                            UserChatScreen(initialUserUid = initialPushEvent?.fromUserUid ?: 0)
                        }
                        composable(Screen.UserMessage.route) {
                            UserChatScreen(openMessageInitially = true)
                        }
                        composable(Screen.View.route) {
                            ViewScreen()
                        }
                        composable(Screen.Version.route) { VersionScreen() }
                    }
                }

                // 댓글 작성하기 다이얼로그
                if (showCommentDialog) {
                    ViewPostCommentDialog(
                        onDismissRequest = { commonViewModel.closeWriteCommentDialog() },
                        replyTarget = commentReplyTarget
                    ) { content ->
                        commentViewModel.write(
                            postUid = commentPostUid,
                            content = content.trim(),
                            replyTargetUid = commentReplyTarget?.uid,
                            board = commentBoard
                        )
                        commonViewModel.closeWriteCommentDialog()
                    }
                }
            }

            // 전체 화면 오버레이
            AnimatedVisibility(
                visible = showFullScreen,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
            ) {
                PostCardFullScreen()
            }

            // 업로드 화면에서는 같은 내용을 업로드 단계 안에서 묻는다.
            val welcomeVisible = showWelcome && currentRoute != Screen.Upload.route
            if (welcomeVisible) {
                WelcomeConsentDialog(
                    newsletterIntro = newsletterIntro,
                    isSaving = isSavingConsent,
                    onAgree = consentViewModel::agreeWelcome,
                    onLater = consentViewModel::postponeWelcome
                )
            }

            achievementQueue.firstOrNull()?.takeIf { !welcomeVisible }?.let { badge ->
                AchievementCelebrationDialog(
                    badge = badge,
                    remaining = achievementQueue.size - 1,
                    onConfirm = { achievementViewModel.acknowledgeCurrent(user.token) },
                    onDismissRequest = { achievementViewModel.acknowledgeCurrent(user.token) },
                    onViewProfile = {
                        achievementViewModel.acknowledgeCurrent(user.token) {
                            achievementViewModel.requestProfileAchievementTab()
                            navController.navigate(Screen.Profile.route) { launchSingleTop = true }
                        }
                    }
                )
            }
        }
    }
}

internal fun shouldShowBottomNavigation(
    currentRoute: String?,
    isImeVisible: Boolean = false
): Boolean = !isImeVisible && currentRoute != null && currentRoute != Screen.Home.route

// 약관 변경 안내는 첫 피드와 사진 화면을 가리지 않고 목록 화면에서만 보여 준다.
internal fun shouldShowPolicyNotice(currentRoute: String?): Boolean = currentRoute in setOf(
    Screen.Explorer.route,
    Screen.News.route,
    Screen.Notification.route,
    Screen.Messages.route,
    Screen.Profile.route
)

internal fun shouldResumeUploadAfterLogin(
    hasCompleteSession: Boolean,
    currentRoute: String?,
    previousRoute: String?
): Boolean = hasCompleteSession &&
    currentRoute == Screen.Login.route &&
    previousRoute == Screen.Upload.route

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
