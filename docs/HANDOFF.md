# 다음 버전 이어하기: 동의·소식 받기와 웹 새 기능

2026-12-28 기준 인수인계 문서다. 새 세션은 이 문서부터 읽는다. 작업을 마치면 남길 내용만
[프로젝트 상태](PROJECT_STATUS.md)로 옮기고 이 파일은 지운다. iOS에만 해당하는 내용은 형제 저장소의
`sensta-ios.git/docs/HANDOFF.md`에 있다.

> 새 세션을 시작할 때: **docs/HANDOFF.md를 읽고 1단계부터 이어서 하자.**

## 시작하기 전에

- 네 저장소(`sensta.git`, `sensta-ios.git`, `nubo.git`, `goapi.git`)는 같은 폴더에 있다. 여러 PC에서 작업하므로
  **먼저 네 곳 모두 `git pull --ff-only`를 한다.** 2026-12-28에도 앱 저장소가 며칠 뒤처져 있었다.
- 협업 규칙은 `../nubo.git/AGENTS.md`를 따른다. 대답은 한국어로 하고, `main`에서 작업 단위마다 검증·커밋·푸시한다.
  이 저장소는 공개되어 있으므로 실제 접속 계정, 서버 경로, 키를 적지 않는다.
- API의 기준은 `../nubo.git/docs/API_CONTRACT_V1.md`의 "동의 기록·소식 받기·연락받을 메일" 절이고,
  동의 규칙의 기준은 `../nubo.git/docs/LEGAL_POLICIES.md`다. 웹 구현은 `../nubo.git/app/components/consent/`에 있다.
- iOS는 Mac과 Xcode가 있어야 빌드할 수 있다. 리눅스에서는 Android와 서버·웹만 확인할 수 있다.
- 스토어 상태를 먼저 확인한다. 마지막 기록은 Android 2.2.0(`versionCode 34`) Play 검토 중(2026-12-24),
  iOS 1.1(3) 심사 중(2026-12-25)이다. 이 작업은 **그다음 버전**에 담는다.
  번호 제안은 Android 2.3.0(`versionCode 35`), iOS 1.2(4)다.

## 지금 상태

- 웹과 서버는 2026-12-28에 `sensta.me`에 배포했다. 새 이용약관과 개인정보처리방침(문서 날짜 `2026-12-28`)은
  **2027-01-06에 시행한다.** 그 전까지는 `2026-12-25` 문서가 시행 중이다.
- 지금 앱은 고치지 않아도 가입, 로그인, 글쓰기가 그대로 된다. 서버는 동의가 없다고 거부하지 않는다.
- 다만 앱에서 가입한 회원은 서버에 동의 기록이 남지 않는다. 앱의 체크는 기기 안에만 저장된다
  (`CommunityPolicyManager`, 버전 `2026-08-21` 고정). 이 회원이 웹에 처음 로그인하면 웹이 대신 물어본다.
- 소식 메일은 아직 꺼져 있다. 켜는 때와 안내 문구는 제품 소유자가 정한다.

## 정해진 규칙 (웹과 같게)

- 동의하지 않아도 **로그인과 읽기는 막지 않는다.** "나중에"를 고르면 앱을 켜 둔 동안 다시 묻지 않고, 사진을 올리려 할 때 다시 묻는다.
- 가입에 꼭 필요한 것은 이용약관 동의와 만 14세 이상 확인 두 가지다. 개인정보처리방침은 동의가 아니라 안내이므로
  링크만 보여 준다. 소식 받기는 선택이고 **처음에 꺼져 있어야 한다.**
- 소식 받기에 답하지 않은 회원에게는 보내지 않는다. "괜찮아요"를 고르면 182일 동안 묻지 않고, 프로필이나 메일에서
  스스로 끈 회원(`source`가 `profile`, `mail`)에게는 다시 묻지 않는다. 대가로 포인트를 주지 않는다.
- 소식 받기를 켜거나 끄면 바뀐 날짜를 알려 준다("12월 28일, 소식 받기를 시작했어요").
- 약관이 조금 바뀌면(`minor`) 알리기만 한다. 중요한 변경(`major`)만 글을 쓸 때 다시 동의를 받는다. 이번 개정은 `minor`다.
- 문구는 웹의 `../nubo.git/app/locales/ko.ts`에 있는 `consent`를 그대로 쓴다.

## 1단계. 앱이 읽을 약관 정보를 웹에 추가

앱은 지금 시행 중인 문서의 날짜를 알아야 동의를 바르게 기록할 수 있다. 문서 목록은 웹의
`app/utils/legalVersions.ts`에만 있고, 서버의 `/skin/settings`는 사이트가 정한 시행일만 준다. 앱에 목록을 넣으면
약관을 고칠 때마다 앱을 새로 내야 한다.

그래서 웹에 공개 조회 하나를 먼저 만드는 것을 권한다. **아직 없는 기능이다.**

```
GET https://sensta.me/api/legal/status
{ "terms":   { "current": "2026-12-25", "upcoming": { "version": "2026-12-28", "effective": "2027-01-06", "change": "minor", "notice": "…" } },
  "privacy": { … }, "mailReady": false, "newsletterIntro": "" }
```

- `resolveLegal`과 `parseLegalSchedule`을 서버에서도 그대로 쓴다. 다시 만들지 않는다.
- `mailReady`는 방침 `2026-12-28`을 시행한 뒤 참이다. 거짓이면 소식 받기와 연락받을 메일을 보여 주지 않는다.
- `newsletterIntro`가 비어 있으면 소식 메일을 끈 것이므로 소식 받기를 묻지 않는다.
- 다시 동의가 필요한지(`needsTermsAgreement`)를 앱이 판단할 수 있게 문서 목록의 `change`도 함께 줄지 정한다.
- 앱이 이 정보를 읽지 못하면 가입과 로그인을 막지 말고 동의 기록만 건너뛴다. 웹이 나중에 물어본다.

## 2단계. 동의 남기기 (두 앱 공통)

1. **가입 화면**: 체크를 "이용약관에 동의합니다(필수)", "만 14세 이상입니다(필수)", "소식 받기(선택)"로 나누고
   가입할 때 `consent`를 함께 보낸다. 이메일 인증을 거치면 `POST /auth/verify`에, 초대로 바로 가입되면
   `POST /auth/signup`에 실린 값이 기록된다. 어느 쪽이 될지 앱은 모르므로 **둘 다에 넣는다.**
2. **소셜 로그인 뒤 한 번**: 로그인하면 `GET /auth/user/consent`를 읽는다. `newMember`가 참이고 `latest.terms`가
   없으면 환영 창에서 같은 두 가지를 묻고 `POST /auth/user/consent`에 `source: "welcome"`으로 남긴다.
   `newMember`가 거짓인 기존 회원에게는 묻지 않는다.
3. **사진 올리기**: 필요한 동의가 없으면 이때 다시 묻고 `source: "write"`로 남긴다. 업로드 화면에 있는
   커뮤니티 운영 원칙 체크와 겹치지 않게 하나로 합친다.
4. **약관 변경 안내 카드**: 예정되거나 시행한 지 30일이 안 된 변경을 닫을 수 있는 카드로 보여 준다. 회원이
   "확인했어요"를 누르면 `terms_seen`과 `privacy`를 `source: "notice"`로 남긴다. 비회원은 기기에 기억한다.
   사진 감상을 가리지 않게 첫 피드의 전체 화면 위에는 띄우지 않는다.
5. **설정**: 내 정보에 소식 받기 켜고 끄기, 연락받을 메일(6자리 코드), 내 동의 기록을 넣는다. `blocked`가 비어 있지
   않으면 지금 주소로는 메일이 닿지 않는다고 알리고 다른 주소를 권한다. 애플 가리기 메일(`relay`)이 대표적이다.

### 꼭 지킬 것: 가입 요청은 JSON으로

지금 앱은 `auth/signup`과 `auth/verify`를 `application/x-www-form-urlencoded`로 보낸다. 이 형식에 `consent`를 넣으면
**오류 없이 약관과 방침의 날짜만 사라진다**(만 14세 확인과 소식 받기만 남는다). 2026-12-28에 시험으로 확인했다.
두 요청을 `application/json`으로 바꾼다. 서버는 이미 JSON을 받으며 웹도 그렇게 보낸다.

```json
{ "target": 12, "code": "123456", "id": "a@example.com", "password": "…", "name": "이름",
  "consent": { "termsVersion": "2026-12-28", "privacyVersion": "2026-12-28", "age14": true, "newsletter": false } }
```

`newsletter`는 물어봤을 때만 넣는다. 묻지 않았는데 `false`를 보내면 거절로 기록된다. 본문에 이 네 이름이
그대로 들어가는지 계약 테스트로 고정한다.

### Android에서 바꿀 곳

| 할 일 | 파일 |
| --- | --- |
| 가입·인증 요청을 `@Body` JSON으로, 동의 API 추가 | `data/…/remote/api/NuboAuthApi.kt`, `dto/auth/`, `NuboAuthRepositoryImpl.kt` |
| 인증 파라미터에 동의 추가 | `domain/…/model/auth/NuboVerifyCodeParam.kt`, `SignUpUseCase.kt` |
| 가입 체크 나누기 | `app/…/ui/screen/signup/SignupInputName.kt`, `viewmodel/AuthViewModel.kt` |
| 기기에만 저장하던 동의를 서버 기록으로 | `app/…/policy/CommunityPolicyManager.kt` |
| 업로드 전 확인 | `app/…/ui/screen/upload/UploadInputTag.kt`, `viewmodel/UploadViewModel.kt` |
| 소식 받기, 연락받을 메일, 동의 기록 | `app/…/ui/screen/profile/ProfileView.kt` |

새 Retrofit 선언은 `NuboApiDeclarationTest`로 확인하고, 축소한 QA 빌드에서도 가입과 동의 저장을 본다. 예전에
축소 빌드에서만 API가 깨진 적이 있다.

## 3단계. 바로 고칠 잘못된 표시 (두 앱 공통)

- **모르는 알림이 메시지로 보인다.** 서버는 type 5~17(찜, 거래, 키워드, 레벨, 다시 알림, 이모티콘 등)도 보내는데 두 앱은
  0~3이 아니면 모두 "나에게 메시지를 보냈습니다"로 적는다. type 4만 메시지로 두고 5~17의 문구를 넣으며, 그 밖은
  "새 알림이 있습니다"로 적는다. 14와 17은 `postUid`가 0이므로 글을 열지 않는다. 11, 12, 14~17은 보낸 사람이 본인이라
  "OO님이"를 붙이지 않는다. Android는 `NotificationViewModel.kt`, `AppNotification.kt`, `NotificationList.kt`다.
- **이모티콘만 있는 댓글이 제대로 보이지 않는다.** 댓글 본문 끝에 `<img class="nubo-sticker" …>`가 붙는데 Android는
  그림을 그리지 않고 iOS는 태그를 지운다. 두 앱 모두 코드로만 확인했고 실제 화면은 보지 않았다. 그림을 표시하고 화면
  읽기에는 `alt`를 쓴다. Android는 `CommentCardBody.kt`다.
- 푸시의 `boardId`로 소식 기사를 바로 연다. iOS는 이미 하고 있고 Android에 남아 있다.

## 4단계. 고를 수 있는 새 기능

아래는 웹에만 있다. 한꺼번에 넣지 말고 제품 소유자와 고른다. 사진 앱에 어울리는 순서로 적었다.

1. 이모티콘 고르기와 내 묶음 (`GET /sticker/mine`, 댓글의 `stickerUid`)
2. 출석과 오늘의 활동 (`GET /auth/user/daily`, `POST /auth/user/checkin`)
3. 관심 키워드 알림 (`GET·PUT /auth/user/keywords`)
4. 다시 알림과 지난 글 다시 소개 (`/board/reminder`, `/home/spotlight`)
5. 회원 메모 (`GET /auth/user/memos`), 글·댓글·메시지 신고의 사유 고르기 (`POST /auth/user/report/content`)
6. 써 본 카메라와 렌즈 (`/item/*`). `sensta.me`에 등록된 아이템이 생긴 뒤에 한다.

거래와 구매 게시판은 `sensta.me` 앱 범위에 넣지 않는 것을 권한다.

## 확인할 것

- [ ] 이메일로 가입하면 웹의 `/admin` 회원 관리에 약관, 방침, 만 14세 확인이 문서 날짜와 함께 남는다.
- [ ] 소식 받기를 묻지 않은 가입에는 `newsletter` 기록이 없다.
- [ ] Google로 처음 가입하면 환영 창이 한 번 뜨고, "나중에"를 골라도 사진을 볼 수 있다.
- [ ] 기존 회원에게는 환영 창이 뜨지 않는다.
- [ ] 앱에서 동의한 회원이 웹에 로그인하면 웹이 다시 묻지 않는다.
- [ ] 약관 정보를 읽지 못해도 가입, 로그인, 업로드가 된다.
- [ ] 알림 type 5 이상이 메시지로 보이지 않는다.

테스트도 운영 `sensta.me`에 기록되므로 테스트 계정을 쓴다. 동의 기록은 고치거나 지울 수 없다.

## 스토어에 낼 때

- 연락받을 메일과 소식 메일 때문에 이메일 주소의 쓰임에 마케팅이 더해진다. Google Play의 데이터 보안과 App Store의
  앱 개인정보 답변을 제출 전에 다시 확인한다.
- **실제 회원에게 메일을 보내기 전에는 제품 소유자에게 문구를 먼저 확인받는다.**
