# 2.2.0 디버깅 이어하기

2026-12-24 기준 인수인계 문서다. 새 PC(WSL2)나 새 Claude 세션에서 이 문서부터 읽는다. 2.2.0 확인이
끝나면 남길 내용만 [프로젝트 상태](PROJECT_STATUS.md)로 옮기고 이 파일은 지운다.

## 현재 상태

- 2.2.0(`versionCode 34`)의 리액션·소식·전시 디자인 구현이 `main`에 있다(`c9ed6ec`, `b081e1e`).
- `./scripts/check.sh`를 통과했고 서명된 AAB를 만들어 `jar verified.`를 확인했다. SHA-256은
  `59ec5e9d4816794ba08a23505157a1f83350e4cca285ad408e08d36e6a43e6f8`이다.
- 버그를 고치면 그 AAB는 쓰지 말고 다시 만든다. Play에 이미 올린 뒤라면 `versionCode`도 올린다.
- 업로드 키 인증서를 Play Console과 대조했는지, 2.2.0을 Play에 올렸는지는 기록된 것이 없다.
- **실제 기기에서는 한 번도 실행하지 않았다.** 로그인한 상태의 동작도 확인하지 않았다.

## 1. WSL에서 준비하기

```bash
git pull
./scripts/bootstrap-wsl.sh        # JDK 17과 Android SDK가 없을 때만
source ./scripts/android-env.sh
./gradlew :app:assembleDebug
```

아래 파일은 Git에 없으므로 PC마다 직접 옮긴다. 채팅이나 저장소에는 올리지 않는다.

| 파일 | 필요한 때 |
| --- | --- |
| `app/google-services.json` | 실시간 푸시 확인. 없으면 주기 조회로 동작 |
| `~/.gradle/gradle.properties`의 `SENSTA_*` 네 줄 | 출시용 서명 빌드만. `SENSTA_STORE_FILE`은 그 PC의 경로로 수정 |
| 업로드 키 `.jks` | 출시용 서명 빌드만 |

휴대전화 연결과 설치는 [실제 기기 테스트](DEVICE_TESTING.md) 2~3장을 따른다. PC마다 debug 키가 달라
설치가 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`로 실패하거나 Google 로그인이 안 될 수 있다. 이때는 Firebase에
등록된 debug 키를 쓰는지 먼저 본다. QA 빌드는 `SENSTA_QA_STORE_FILE`로 키를 지정할 수 있다.

## 2. 확인 순서

debug 앱에서 먼저 보고, 마지막에 `assembleQa`로 만든 축소 앱에서 한 번 더 본다. 과거에 축소 빌드에서만
API가 깨진 적이 있다. 테스트도 운영 `sensta.me`에 기록되므로 테스트 계정과 테스트 글을 쓴다.

- [ ] 로그인 전 리액션을 누르면 로그인 안내가 나오고 `로그인`으로 이동한다.
- [ ] 사진·소식·댓글에 리액션을 남기고, 다른 것으로 바꾸고, 취소한다. 웹에서도 같은 값이 보인다.
- [ ] 리액션을 남긴 뒤 홈·탐색·상세를 오가도 개수가 되돌아가지 않는다.
- [ ] 비행기 모드에서 리액션을 누르면 원래 값으로 돌아가고 안내가 나온다.
- [ ] 리액션 선택 창에 20종이 잘리지 않고 보인다. 열리는 것만 확인했고 모양은 보지 못했다.
- [ ] 홈 사진을 두 번 누르면 좋아요가 남고, 다시 두 번 눌러도 취소되지 않는다. 한 번·길게 누르기도 된다.
- [ ] 홈을 넘길 때 시차와 확대가 끊기거나 가장자리에 빈틈이 보이지 않는다.
- [ ] 홈 소식 띠가 약 5초마다 바뀌고, 제목은 기사로, `소식`은 목록으로 간다.
- [ ] 소식을 끝까지 넘기고, 당겨서 새로고침하고, 태그로 거른 뒤 뒤로 가기로 푼다.
- [ ] 기사의 원문 링크·공유·댓글·답글이 되고, 댓글이 사진 게시판이 아닌 그 기사에 달린다.
- [ ] 소식 댓글 알림을 앱 안 목록과 푸시에서 각각 눌러 그 기사가 열린다.
- [ ] 가로·세로·여러 장 사진의 상세 액자 높이가 자연스럽고, 탐색 그리드가 스크롤 중 튀지 않는다.
- [ ] 밝은·어두운 테마의 로그인·가입·업로드·프로필·메시지 화면에서 글자가 잘 보인다. 새 색상으로 본 적이 없다.
- [ ] 기존 기능인 사진 업로드, Google 로그인, 푸시 알림이 그대로 된다.

## 3. 문제를 찾을 때

```bash
adb logcat -c
adb logcat -s Sensta-App AndroidRuntime
```

토큰이나 이메일이 보이면 지우고 공유한다. 증상, 화면, 앱 종류(debug·qa), 로그인 여부를 함께 적는다.

| 증상 | 먼저 볼 곳(`app/src/main/java/me/sensta/`) |
| --- | --- |
| 리액션 전송·되돌림 | `viewmodel/ReactionViewModel.kt`, `sync/BoardStateSync.kt` |
| 리액션 칩·선택 창 | `ui/common/ReactionBar.kt` |
| 소식 목록·태그 | `viewmodel/NewsViewModel.kt`, `ui/screen/NewsScreen.kt` |
| 기사 본문 | `article/ArticleBlock.kt`, `article/ArticleBody.kt` |
| 알림이 잘못된 글로 이동 | `viewmodel/PostViewViewModel.kt`, `ui/screen/notification/NotificationList.kt` |
| 홈 움직임·두 번 누르기 | `ui/screen/home/post/FeedCover.kt`, `PostCard.kt` |
| 색상·글꼴 | `ui/theme/DesignTokens.kt`, `ui/theme/Type.kt` |
| 요청·응답 형식 | `data` 모듈의 `remote/dto/board/ReactionDto.kt` |

## 4. 휴대전화 없이 화면 보기

에뮬레이터 없이 Robolectric으로 실제 화면을 PNG로 그릴 수 있다. 운영 서버의 공개 데이터를 읽고 조회수가
조금 늘어난다. 임시 설정이므로 **커밋하지 않는다**.

<details>
<summary>임시 설정과 코드</summary>

`app/build.gradle.kts` 끝에 붙인다.

```kotlin
android { testOptions { unitTests { isIncludeAndroidResources = true } } }
dependencies {
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation(libs.androidx.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
}
tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
    maxParallelForks = 2
    if (project.hasProperty("snap")) filter { includeTestsMatching("me.sensta.Snap*") }
}
```

`app/src/test/java/me/sensta/SnapTest.kt`로 저장한다. 작가 이름처럼 그때의 데이터에 기대는 부분은 고친다.

```kotlin
package me.sensta

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import me.sensta.ui.MainActivity
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.*
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
abstract class SnapTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val out = File("build/shots").apply { mkdirs() }

    private fun settle(seconds: Double) {
        repeat((seconds * 10).toInt()) {
            Thread.sleep(100); shadowOf(Looper.getMainLooper()).idle(); rule.mainClock.advanceTimeBy(50)
        }
    }
    private fun shot(name: String) {
        val v = rule.activity.window.decorView
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(Canvas(b)) }
        File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    protected fun run(p: String) {
        rule.mainClock.autoAdvance = false
        settle(4.0)
        rule.onNodeWithText("소식").performClick(); settle(1.0)
        rule.onAllNodesWithText("탐색").onFirst().performClick(); settle(4.0); shot("$p-5explore")
        rule.onAllNodesWithText("사진줍는다람쥐").onFirst().performClick(); settle(4.0); shot("$p-6view")
        rule.onAllNodesWithContentDescription("리액션 추가").onFirst().performClick(); settle(1.5); shot("$p-7picker")
        val roots = rule.onAllNodesWithText("마음에 드는 반응을 골라 보세요").fetchSemanticsNodes().size
        println("picker nodes: $roots")
    }
}
class SnapLightTest : SnapTest() { @Test fun light() = run("l") }
@Config(sdk = [35], qualifiers = "w411dp-h891dp-night-xhdpi")
class SnapDarkTest : SnapTest() { @Test fun dark() = run("d") }
```

```bash
./gradlew :app:testDebugUnitTest -Psnap   # 결과: app/build/shots
```

별도 창으로 뜨는 리액션 선택 창은 이 방법으로 찍히지 않는다.

</details>

## 새 세션을 시작할 때

> docs/HANDOFF.md를 읽고 2.2.0 실제 기기 테스트를 이어서 하자.
