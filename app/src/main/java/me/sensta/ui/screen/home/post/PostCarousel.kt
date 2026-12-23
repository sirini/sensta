package me.sensta.ui.screen.home.post

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.distinctUntilChanged
import me.data.env.Env
import me.domain.model.photo.NuboImage
import me.sensta.diagnostics.AppDiagnostics
import me.sensta.viewmodel.local.LocalCommonViewModel
import me.sensta.ui.theme.LocalSenstaExtendedColors

@Composable
fun PostCarousel(images: List<NuboImage>, postTitle: String) {
    val pagerState = rememberPagerState(0) { images.size }
    val commonViewModel = LocalCommonViewModel.current
    val extendedColors = LocalSenstaExtendedColors.current
    val ratios = remember(images) { mutableStateMapOf<Int, Float>() }
    // 사진을 자르지 않고, 보고 있는 사진의 비율에 맞춰 액자 높이를 바꾼다.
    val frameRatio by animateFloatAsState(
        targetValue = ratios[pagerState.currentPage] ?: 1.5f,
        label = "사진 비율"
    )

    // 보고 있는 페이지가 변경되면 인덱스를 공용 뷰모델에 저장한다.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page -> commonViewModel.updatePagerIndex(page) }
    }

    // 게시글 번호가 바뀌면 첫 사진으로 돌아간다.
    LaunchedEffect(commonViewModel.postUid) {
        pagerState.scrollToPage(0)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(frameRatio)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val image = images[page]
            val imagePath = image.thumbnail.large
            val imageDescription = image.description.ifBlank {
                "$postTitle 사진 ${page + 1}"
            }
            AsyncImage(
                model = Env.DOMAIN + imagePath,
                contentDescription = imageDescription,
                onSuccess = { state ->
                    val size = state.painter.intrinsicSize
                    if (size.isSpecified && size.height > 0f) {
                        ratios[page] = (size.width / size.height).coerceIn(0.6f, 2.2f)
                    }
                },
                onError = { state ->
                    AppDiagnostics.reportImage(imagePath, state.result.throwable)
                },
                modifier = Modifier.fillMaxSize().pointerInput(imagePath) {
                    detectTapGestures {
                        commonViewModel.openFullScreen(imagePath, imageDescription)
                    }
                },
                contentScale = ContentScale.Fit
            )
        }

        if (images.size > 1) {
            Row(
                modifier = Modifier
                    .wrapContentHeight()
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pagerState.pageCount) { index ->
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == index) {
                                    extendedColors.onMedia
                                } else {
                                    extendedColors.onMedia.copy(alpha = 0.4f)
                                }
                            )
                            .size(if (pagerState.currentPage == index) 6.dp else 5.dp)
                    )
                }
            }
        }
    }
}
