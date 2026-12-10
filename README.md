# 붕어빵 타이쿤 (Jetpack Compose + 코루틴)

## 여는 법
1. Android Studio → File → Open → 이 폴더(BungeoTycoon) 선택
2. Gradle Sync가 끝나면 ▶ Run (minSdk 26, compileSdk 35)
3. Logcat 필터: `tag:Bungeo`

## 파일 구성
- game/GameModels.kt   : 상수, 업그레이드 종류, Customer
- game/GameViewModel.kt: 게임 상태와 규칙 (시간 개념 없음)
- ui/GameScreen.kt     : 코루틴 1~4 (생산/손님/프레임 루프, 클리어 감지)
- ui/GameComponents.kt : 화면 조각들, 코루틴 5 (굽기 팝업)
- ui/MenuScreens.kt    : 타이틀, 클리어 화면
