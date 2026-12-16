# Eum ShoppingMall Android

이음산업건설 쇼핑몰의 상품 탐색, 장바구니, 주문 흐름을 제공하는 Kotlin·Jetpack Compose Android 앱입니다. 건설 자재 구매 담당자(B2B)와 일반 소비자(B2C)를 대상으로 하며, 현재는 화면 흐름과 단계적으로 연결 중인 서버 기능을 함께 제공합니다.

## 프로젝트 현황

- `:app`은 앱 시작 설정, 장바구니 DataStore, build type별 화면 데이터 제공자와 Navigation 3의 `EumMainNavDisplay`를 조립합니다.
- 화면 흐름에는 홈, 카테고리, 상품 목록·상세, 검색·검색 결과·빈 결과, 브랜드, 장바구니, 로그인, 주문·결제·주문 상세, 마이페이지 및 고객 지원이 포함됩니다.
- 하단의 홈·카테고리·검색·장바구니·마이 탭은 각각 back stack을 유지합니다. 흐름 상세는 [`docs/APP_FLOW.md`](docs/APP_FLOW.md)에 있습니다.
- 장바구니 항목은 Preferences DataStore에 로컬로 저장됩니다. 서버와 동기화되지는 않습니다.
- 공통 API 기반은 Retrofit·OkHttp·Kotlin Serialization과 `ApiExecutor`를 제공합니다. 고객지원 API는 비회원 문의 접수(`POST /api/v1/support/inquiries`), 공지 목록·상세, FAQ, 공개 법적 문서·버전, 회사 정보, 고정 콘텐츠를 연결합니다. 할인·배송 정책은 각각 `:feature:events`와 앱 시작 흐름에서 조회합니다.
- #80의 실제 token provider는 연결되어 있지만, 회원 문의 내역·상세 API의 endpoint와 응답 계약은 없어 해당 화면은 아직 서버에 연결되지 않았습니다. 알림함 API는 명세에 없어 알림 화면은 서버 연동으로 표시하지 않습니다. 회사·고정 콘텐츠의 빈 응답과 법적 문서 미등록(404)은 통신 오류와 구분해 안내합니다. 개인정보처리방침은 유효한 본문을 조회한 뒤에만 비회원 문의 동의와 접수를 허용하며, 미등록(404)·빈 본문·조회 오류 상태에서는 접수를 차단합니다.
- Debug 빌드는 API 연결 범위 밖의 화면에 샘플 데이터를 사용하고 Release 빌드는 빈 데이터 제공자를 사용합니다. 이메일 로그인과 암호화 세션은 연결되어 있으며 결제·주문 저장은 연결되지 않았습니다.
- 햄버거 버튼은 5개 탭 루트의 왼쪽에 있고, 왼쪽에서 슬라이드 인하는 사이드바에서 베스트·추천·할인 목록, 찜 목록, 공지, 고객센터·FAQ, 이용안내·약관, 알림, 설정으로 이동합니다. 알림과 설정은 서버 연동 전이라 빈 상태·"준비 중" 고지로 열립니다.
- 회원가입은 이메일·이름, 비밀번호, 휴대폰 인증, 약관 동의의 4단계로 진행하며, 앱 로고는 "안전맛집"으로 통일되어 있습니다.
- 가격이 표시되지 않는 상품은 상품 상세·옵션 시트·검색 결과 없음·장바구니에서 개인정보 동의를 거치는 1:1 문의 작성 화면으로 연결됩니다. 상품 문의 API는 로그인한 회원의 상품별 문의에 사용합니다.
- 상품 이미지 요청은 인증 API 클라이언트와 분리되어 있습니다. 현재 확인한 서버 이미지 asset 경로는 무인증 요청에 `401`을 반환해 이미지가 표시되지 않을 수 있습니다. 서버의 이미지 접근 정책 확인이 필요합니다.
- Swagger에서 CAPTCHA 발급 API 계약을 확인하지 못했습니다. 로그인 API가 `CAPTCHA_REQUIRED`를 반환하는 계정에서는 CAPTCHA 완료 방식이 확인될 때까지 로그인을 끝낼 수 없습니다.
- Debug 화면 갤러리에는 A-01~A-57(A-15·A-25 제외)의 Preview fixture가 있습니다. Fixture 제공 여부는 production 화면 연결이나 시각 검증 완료를 뜻하지 않습니다.
- `docs/FIGMA_APP_RESPONSIVE_AUDIT.md`에는 320dp·390dp·800dp 및 큰 글자 배율의 Preview·캡처 근거가 있습니다. 캡처가 있는 상태도 전체 Figma pixel 비교 완료를 뜻하지 않으며, 일부 overlay 캡처와 110개 node의 런타임 전수 검증은 미완료입니다.
- 전수 시각·반응형 비교는 미완료입니다. 스크롤·IME 입력과 모든 프레임·상태 조합이 검증된 것은 아닙니다.
- Figma Light 디자인 토큰과 공통 Android 리소스가 반영되어 있습니다.
- 제품 의도 브리프는 [`docs/PRODUCT_BRIEF.md`](docs/PRODUCT_BRIEF.md)에 있습니다. 별도 제품 요구사항 문서(PRD)는 저장소에서 확인되지 않았습니다.

## 기술 구성

| 항목 | 설정 |
|---|---|
| 모듈 | `:app`, `:core:network`, `:core:model`, `:core:domain`, `:core:data`, `:core:session`, `:core:ui`, `:core:designsystem`, `:feature:startup`, `:feature:account`, `:feature:home`, `:feature:catalog`, `:feature:events`, `:feature:support`, `:feature:reviews` |
| UI | Kotlin, Jetpack Compose, Material 3 |
| Navigation | AndroidX Navigation 3 |
| 의존성 주입 | Koin |
| 네트워크 | Retrofit, OkHttp, kotlinx.serialization |
| 이미지 | Coil 3 |
| 로컬 저장소 | Preferences DataStore (장바구니), Android Keystore AES-GCM (세션 토큰) |
| Application ID | `com.nativelap.eumshoppingmall` |
| Compile SDK | Android SDK 37 |
| Min SDK | 34 |
| Target SDK | 36 |
| Java source/target compatibility | 11 |
| Android Gradle Plugin | 9.2.1 |
| Kotlin | 2.2.10 |
| Gradle wrapper | 9.4.1 |

## 아키텍처

- `:app`은 Navigation 3와 화면 진입점을 조립하고, `:feature:startup`은 시작 설정 조회 흐름을 담당합니다.
- `:feature:account`는 계정·마이페이지 화면과 계정 흐름을 담당합니다. Feature 모듈끼리는 직접 의존하지 않습니다. `:feature:home`과 `:feature:catalog`은 각각 홈과 상품 탐색 흐름을 담당합니다.
- `:feature:support`는 고객센터, 비회원 문의 접수, 공지·FAQ·공개 콘텐츠 화면을 담당합니다. #80의 실제 token provider는 연결되어 있지만 회원 문의 내역·상세 API의 endpoint 및 응답 계약은 없어 해당 화면은 미연결입니다. `:feature:events`는 이벤트 화면과 할인 정책 조회를 담당하며 feature 모듈끼리 서로 의존하지 않습니다.
- 상품 상세·리뷰·상품 문의 API는 연결되어 있습니다. 상품 문의와 비회원 고객지원 문의는 별도 흐름입니다.
- `:feature:reviews`는 리뷰 화면을 담당하며 다른 feature에 직접 의존하지 않습니다.
- `:core:ui`는 공통 Compose 테마·디자인 토큰과 Pretendard 글꼴의 단일 원본입니다. `:core:designsystem`은 앱과 feature가 공유하는 Compose UI 구성요소·리소스를 제공하고 `:core:ui`를 사용합니다.
- `:core:network`은 Retrofit·OkHttp, 인증/공개 요청 클라이언트, 공통 응답 처리(`ApiExecutor`)를 제공합니다. `:core:data`는 데이터 구현, `:core:domain`은 UseCase·Repository 계약, `:core:model`은 공통 모델, `:core:session`은 세션 기반 요소를 둡니다.
- 의존성 주입은 Koin을 사용합니다. API 기본 주소와 네트워크 로깅 설정은 앱 빌드 설정에서 전달합니다.
- 현재 모듈 구성은 다음과 같습니다.

```text
EumShoppingMall/
├── app/                 # 앱 진입점, Navigation 3, 화면 조립과 기존 UI
├── core/
│   ├── ui/              # 공유 Compose 테마·디자인 토큰·Pretendard 글꼴
│   ├── designsystem/     # 앱·feature 공유 Compose UI 구성요소·리소스
│   ├── network/         # Retrofit·OkHttp, 공통 API 실행 및 오류 처리
│   ├── model/           # 공통 모델
│   ├── domain/          # UseCase와 Repository 계약
│   ├── data/            # Repository·데이터 구현
│   └── session/         # 세션 기반 요소
├── feature/
│   ├── startup/         # 앱 시작 설정 조회
│   ├── account/         # 계정·마이페이지 화면과 계정 흐름
│   ├── home/            # 홈 화면과 홈 데이터 흐름
│   ├── catalog/         # 상품 탐색·카탈로그 흐름
│   ├── events/          # 이벤트 화면과 할인 정책 UI
│   ├── support/         # 고객센터·비회원 문의·공지·FAQ·공개 콘텐츠
│   └── reviews/         # 상품 리뷰
└── gradle/libs.versions.toml
```

## 시작하기

Android SDK 37과 JDK 21이 필요합니다. Gradle daemon은 `gradle/gradle-daemon-jvm.properties`에서 JDK 21을 사용하도록 고정되어 있습니다. Android Studio 최소 버전은 확인 필요입니다.

```bash
./gradlew :app:assembleDebug
```

## 빌드 및 테스트

```bash
# Debug 앱 빌드
./gradlew :app:assembleDebug

# 로컬 단위 테스트
./gradlew :app:testDebugUnitTest

# Android Lint
./gradlew :app:lintDebug

# Spotless 포맷 검사
./gradlew spotlessCheck

# Android 계측 테스트 (에뮬레이터 또는 연결된 기기 필요)
./gradlew :app:connectedDebugAndroidTest
```

### Debug 화면 갤러리

Figma 대조용으로 A-01~A-57 화면을 에뮬레이터에서 직접 열어볼 수 있다. `app/src/debug` 전용이라 release 빌드에는 포함되지 않으며 launcher에는 노출되지 않는다.

```bash
# 목록 열기
adb shell am start -n com.nativelap.eumshoppingmall/.debuggallery.ScreenGalleryActivity
# 화면 바로 열기 (폭 dp, 글자 배율은 선택)
adb shell am start -n com.nativelap.eumshoppingmall/.debuggallery.ScreenGalleryActivity --es screen A-33 --ei width 320 --ef fontScale 1.5
# 수동 확인: A-57을 열어 오픈소스 라이선스 목록이 렌더되는지 본다
adb shell am start -n com.nativelap.eumshoppingmall/.debuggallery.ScreenGalleryActivity --es screen A-57
```

- 800dp는 기기 폭에 맞춰 density를 줄인 축소 표시라 터치 영역 비율 검증에는 맞지 않는다.
- 화면 Preview를 리플렉션으로 호출하므로 Preview가 예외를 던지면 갤러리도 크래시한다(원인은 logcat `ScreenGallery` 태그에 남는다).
- 알 수 없는 `--es screen` id는 토스트와 `Log.w`로 알리고 목록을 연다.

## 디자인 시스템과 공통 리소스

- Compose 테마·토큰: `core/ui/src/main/java/com/nativelap/eumshoppingmall/ui/theme/Color.kt`, `Type.kt`, `EumSpacing.kt`, `Shapes.kt`, `Elevation.kt` (중립색은 Figma 변수 값, CTA 버튼 최소 높이 56dp, `labelSmall`은 12/16 Medium)
- Figma Light 팔레트와 타이포그래피를 기본 테마로 사용하며 Android 동적 색상은 사용하지 않습니다.
- Figma 화면은 390px 폭의 모바일 프레임이며 spacing 값은 해당 dp 기준과 1:1로 옮겼습니다.
- `core/ui/src/main/res/font/`의 Pretendard Regular·Medium·SemiBold·Bold 글꼴을 `core/ui/src/main/java/com/nativelap/eumshoppingmall/ui/theme/Type.kt`의 `EumTypographyTokens`에서 사용합니다.
- UI 문구는 주로 `app/src/main/res/values/strings.xml`에 있으며 일부 화면 문구는 코드에 남아 있습니다. Debug 앱에서는 샘플 상품·가격·사용자 데이터를 표시하며 실제 서비스 데이터와 구분해야 합니다.
- `app/src/main/res/drawable/`에는 `ic_*.xml` VectorDrawable 리소스 107개가 있으며 런처 아이콘 2개를 포함합니다. 원본 노드명 대응표는 `app/src/main/assets/figma_icon_map.csv`에 있고, CSV는 header를 포함해 103줄입니다.
- Figma 앱 페이지 이미지 7종은 `drawable-nodpi/figma_*.png`에 원본 픽셀로 보관합니다.
- Compose 기반 확인 명령: `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest`

## CI와 개발 스킬

- `.github/workflows/`에는 PR 빌드·테스트, 포맷 검사, PR 규칙 검사, Secret Scan, 비활성 기본값의 Claude/Codex 자동 수정 워크플로가 있습니다.
- CI는 JDK 21과 Android SDK 37을 설치합니다. 자동 수정은 저장소 변수 `AUTOFIX_PROVIDER` 및 승인자 보호가 설정된 `ci-autofix` Environment가 있어야 동작합니다.
- 자동 수정은 읽기 권한만 가진 작업에서 PR 수정·빌드·단위 테스트를 수행하고, 별도 작업이 허용 경로의 검증된 패치만 게시합니다. 자동 수정 API secret은 해당 공급자와 `ci-autofix` Environment가 설정되기 전에는 주입되지 않습니다.
- `.agents/skills/`에는 Android 개발용 HeartGuard 스킬 15개가 있습니다.

## 문서

- 화면 흐름과 알려진 구현 단계: [`docs/APP_FLOW.md`](docs/APP_FLOW.md)
- 제품 의도 브리프: [`docs/PRODUCT_BRIEF.md`](docs/PRODUCT_BRIEF.md)
- 제품 요구사항 문서(PRD): 저장소에서 찾지 못했습니다.

## 저장소

- GitHub: [team-nativeLab/Eum-ShoppingMall-Android](https://github.com/team-nativeLab/Eum-ShoppingMall-Android)
- 기초 설정 이슈: [#1](https://github.com/team-nativeLab/Eum-ShoppingMall-Android/issues/1)

## 라이선스

저장소에서 라이선스 파일을 확인하지 못했습니다. 라이선스는 확인 필요입니다.
