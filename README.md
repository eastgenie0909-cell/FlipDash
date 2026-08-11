# FlipDash v3

Galaxy Z Flip4 커버화면을 Tesla 보조 미니 디스플레이처럼 쓰기 위한 단일 Android 앱 프로젝트입니다.

## 핵심 기능

- 512×260 비율 커버 대시보드
- FlipDash 내부 UI 전체 180° 회전 (ADB 디스플레이 회전 불필요)
- 시간 / 날짜
- `DATA (16%)` + `3.27/20 GB`를 게이지 바로 위에 표시
- 게이지는 화면 최하단에 배치해 중앙 GIF 공간 최대화
- 우상단 `HOT ●` 또는 `✈ AIR`
- 사용자가 선택한 GIF/이미지 배경
- 데이터 한도, 초기화일, 현재 사용량 보정
- Android `TrafficStats` 기반 모바일 트래픽 누적 추적
- 내부 3페이지 스와이프 UI
  - 가운데: DATA 대시보드
  - **왼쪽으로 스와이프:** 알림 요약
  - **오른쪽으로 스와이프:** 사용자가 선택한 Android 보조 위젯
- 알림 페이지는 Notification Listener 권한을 이용해 최대 3개 알림을 요약
- 보조 위젯 페이지는 실제 `AppWidgetHost`를 사용하므로 일반 Android 위젯 하나를 선택 가능

## 180° 동작 범위

세 스와이프 페이지(대시보드 / 알림 / 보조 위젯)는 모두 FlipDash 앱 내부에 있으므로 `커버 앱 180° 뒤집기`가 함께 적용됩니다.

단, FlipDash 앱 밖으로 나가 삼성 기본 커버 런처가 그리는 알림 목록, 기본 위젯, 빠른 설정으로 이동하면 그 화면은 Samsung System UI이므로 FlipDash가 회전시킬 수 없습니다. 이 버전은 그 문제를 피하기 위해 필요한 알림/위젯 경험을 앱 내부 페이지로 제공합니다.

## Flip4에서 쓰는 방법

1. Android Studio에서 APK를 빌드/설치합니다.
2. 메인 화면에서 FlipDash를 한 번 실행합니다.
3. `커버 앱 180° 뒤집기`를 켭니다 (기본 ON).
4. 데이터 한도(기본 20GB), 초기화일, 현재 통신사 사용량을 입력하고 `수치 저장 / 보정`을 누릅니다.
5. `배경 GIF / 이미지 선택`으로 배경을 고릅니다.
6. `알림 접근 권한 허용`을 눌러 FlipDash 알림 접근을 허용합니다.
7. `보조 위젯 선택`에서 원하는 Android 위젯 하나를 고릅니다.
8. Good Lock → MultiStar → I ♡ Galaxy Foldable → Launcher Widget에서 FlipDash를 커버 실행 앱으로 추가합니다.
9. 커버에서 FlipDash를 실행합니다.

## 커버 조작

- 시작 화면: DATA 대시보드
- 왼쪽 스와이프: FlipDash 알림 요약
- 오른쪽 스와이프: 보조 위젯
- 길게 누르기: FlipDash 설정
- 대시보드 우상단 상태 영역 탭: 핫스팟 또는 비행기 모드 관련 시스템 설정 열기

## 데이터 사용량 정확도

특별한 Usage Access/ADB 권한 없이 `TrafficStats.getMobileRxBytes()+getMobileTxBytes()` 증가량을 저장합니다. 처음 설치할 때 통신사 앱의 현재 사용량으로 한 번 보정하는 방식입니다.

- 앱 실행 시 즉시 샘플링
- 추적 ON 시 JobScheduler 주기 샘플링
- 재부팅 시 커널 카운터 재기준화
- 통신사 과금 수치와 차이가 생기면 설정의 `현재 사용량 보정`으로 재보정

## 핫스팟 상태

일반 서드파티 앱은 테더링 상태/제어에 대한 완전한 공개 권한이 없습니다. FlipDash는 Samsung/Android에서 흔히 보이는 AP 인터페이스 및 시스템 상태값으로 HOT 상태를 best-effort 감지합니다. One UI 버전에 따라 정확도가 달라질 수 있습니다.

## 비행기 모드 / 핫스팟 직접 ON/OFF

일반 앱 하나만으로 비행기 모드나 인터넷 테더링을 임의로 직접 토글하는 것은 Android 보안 정책상 제한됩니다. FlipDash는 상태를 표시하고 관련 시스템 설정을 바로 여는 방식입니다. 직접 토글까지 원하면 Shizuku/ADB/루팅 같은 추가 권한이 필요합니다.

## 빌드

- minSdk 31
- targetSdk 33
- compileSdk 35
- Java
- 외부 라이브러리 없음

Android Studio에서 `Build > Build APK(s)`로 빌드할 수 있습니다.

## GitHub Actions 빌드

저장소에 포함된 `.github/workflows/android-build.yml`은 Ubuntu GitHub Actions에서 JDK 17, Android SDK 35, Gradle 8.9를 준비한 뒤 `:app:assembleDebug`를 실행합니다. 성공하면 `FlipDash-debug-apk` 아티팩트로 `app-debug.apk`를 업로드합니다.
