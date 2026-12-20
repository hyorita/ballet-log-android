# Ballet Log 1.18 — 업로드 자료

versionCode 23 / versionName 1.18. iOS 1.18(build 1) 동기화.

"음악" 탭이 "라이프"로 바뀌고 발레 학원 지도 기능이 묵직하게 하나 통째로
들어가서 **1.17/1.17.1 전례와 같은 기준으로 1.18(minor bump)** — 패치 급
기능 하나가 아니라 새 화면 3개(지도·My Studios·학원별 기록) + 새 권한
(위치) + 체크인 데이터 모델이 같이 들어가는 번들.

빌드 산출물:
- 원스토어: `app/build/outputs/apk/release/BalletLog-1.18.apk`
- Play Store: `app/build/outputs/bundle/release/app-release.aab`

```bash
./gradlew :app:assembleRelease :app:bundleRelease   # APK·AAB 같은 시점에 같이
```

---

## 1.18 Release Notes (Play Store / 원스토어 공용)

스토어 "이번 버전의 새로운 기능" 필드에 그대로 붙여넣기. iOS `WHATS-NEW-1.18.md`와 같은 문구.

### 한국어

```
✨ 1.18
• 발레 학원 지도 추가 — 내 주변 발레 학원을 찾고, 내 학원으로 등록하고, 수업 후 체크인해보세요. 음악 탭은 이제 "라이프"로, 학원 지도도 여기서 함께 만나보세요.
```

### English

```
✨ 1.18
• New: Ballet Studio Map — find ballet studios near you, save your favorites, and check in after class. The Music tab is now "Life," with the map alongside it.
```

### 日本語

```
✨ 1.18
• バレエスタジオ地図を追加 — 近くのバレエスタジオを探して登録し、クラスの後にチェックインできます。ミュージックタブは「ライフ」に変わり、スタジオ地図もここでまとめて使えます。
```

---

## 1.18 변경사항 (개발자 메모)

iOS와 동일 구조로 포팅 (커밋 `9941057` → `32f463e`):

1. **발레 학원 지도** — Places SDK (New) `searchByText`로 "ballet" 검색
   (iOS는 MKLocalSearch, Android는 Google Places API 필요 — 사용자가 직접
   Google Cloud Console에서 키 발급·제한 설정 완료). 지도 핀 탭 시트에서
   내 학원 등록/제거, 체크인(300m 이내만 — 수동 등록 학원은 좌표 없어서 예외),
   방문 횟수·마지막 방문일 표시, 직접 추가(지도에 없는 학원용) 다이얼로그.
2. **My Studios 화면** — 체크인 횟수 많은 순 정렬, 탭하면 그 학원 태그 붙은
   ClassLog/PhotoLog 모아보기(`StudioHistoryScreen`, 읽기 전용).
3. **체크인 알림** — Health Connect 운동 동기화(기존 foreground auto-import)
   시 학원 선택 다이얼로그(`CheckInPromptDialog`) — 시스템 알림 없음(Android는
   백그라운드 동기화가 없어서 앱 켤 때만 체크).
4. **Room 스키마 변경** — `photo_log_tags`에 `latitude`/`longitude` 컬럼
   추가, `studio_visits` 테이블 신규(마이그레이션 7→8).
5. **새 권한** — `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` (지도
   중심·검색 바이어스·체크인 거리 확인용, foreground에서만 사용).

**실기기(SM-S926N) 테스트 완료**: Places 검색 실제 학원 다수 반환, 핀 상세
시트, 등록/제거, 체크인 300m 제한(DB 좌표 직접 조회로 거리 계산 검증), My
Studios 정렬·삭제, 직접 추가 — 모두 확인. 체크인 *활성화*(근처에 있을 때)는
mock location 앱이 없어서 스킵(비활성화 쪽과 같은 코드 경로라 문제 없을 것).

**release 빌드가 한 번 막혔었음**: `play-services-maps`의 POM이
`androidx.fragment`를 1.0.0으로 선언해놔서(Gradle은 1.3.6으로 알아서 올려
실제 빌드엔 문제없음), `lintVitalRelease`의
`InvalidFragmentVersionForActivityResult` 검사가 그 원본 1.0.0을 보고
`MainActivity`의 기존 `registerForActivityResult` 호출에 가짜 에러를 60번
찍어서 release만 실패(`assembleDebug`는 이 검사를 안 돌려서 안 걸렸음).
`androidx.fragment:fragment-ktx:1.8.5` 직접 의존성 추가로 해결(`2b4fc95`) —
lint가 참조하는 모델에 실제 해결된 버전이 바로 보이게 함. **versionCode
22(1.17.1) 빌드 산출물이 폴더에 남아있던 걸 모르고 업로드해서 "이미 사용된
버전코드" 에러 받은 적 있음** — 업로드 전엔 꼭 `output-metadata.json`에서
versionCode 재확인할 것.

**Google Play Data Safety 섹션 업데이트 필요** — "위치" 데이터 타입을
수집/사용으로 새로 선언해야 함:
- 수집 항목: 대략적 위치 + 정확한 위치
- 목적: 앱 기능(지도 중심, 검색, 체크인 거리 확인)
- 제3자 공유: Google Places API 호출에 한해 Google로 전송(앱 자체 서버 없음,
  저장 안 함)
- 암호화 전송 여부: Yes (HTTPS)
- 사용자가 삭제 요청 가능 여부: 해당 없음(서버에 저장 안 하므로)

**Room 스키마 변경 있음(마이그레이션 7→8, 비파괴적 — 기존 데이터 영향 없음).
새 권한 있음(위치, foreground만).**

---

## ACCESS_FINE_LOCATION 권한 선언 (Permissions Declaration Form)

Play Console → 모니터링 및 개선 → 정책 및 프로그램 → 앱 콘텐츠 →
"민감한 권한" 선언에서 쓸 내용.

**사용자 대상 기능**: "주변 검색" 하나만 체크 (지오펜싱·실시간 추적 등은
해당 없음 — 체크인은 버튼 누른 순간 한 번 거리 계산하는 거지 백그라운드
구역 감시가 아님).

**COARSE로 부족한 이유 + (API 37+ 타겟 시) 위치 버튼으로 부족한 이유**
— 자유 서술형 텍스트박스에 아래 영문 그대로 붙여넣기:

```
Ballet Log's Studio Map lets users search for nearby ballet studios and
Check In once they've arrived, which only becomes enabled after we verify
the user is within 300 meters of the studio's coordinates.

Coarse location is intentionally fuzzed to roughly 1-3km, which is far too
imprecise for a 300-meter proximity check — it could block a user who is
actually on-site, or allow a check-in from someone who is genuinely
kilometers away. Precise location is required for this feature to work as
intended.

A one-time "use precise location" button is not sufficient because the app
needs location at multiple, unpredictable moments within a single session:
once when the map first opens (to center it and bias the initial "ballet"
search), again each time the user pans to a new area and taps "search this
area," and again whenever they decide to check in, which can happen at any
point during their visit rather than one predictable moment. Requiring a
manual button tap before each of these actions would interrupt the normal
map-browsing flow and would specifically break Check In, which needs an
accurate location at the exact moment the button is tapped, not a
possibly-stale one from an earlier one-time grant.
```

(한국어 참고 — 폼에는 영문 넣을 것): 학원 검색 + 300m 이내일 때만 체크인
활성화하는 기능. Coarse는 일부러 1~3km로 흐려져서 300m 판정에 못 씀.
위치 버튼 방식은 지도 열 때·지역 재검색할 때·체크인할 때, 한 세션 안에서
여러 번 서로 다른 타이밍에 위치가 필요해서 매번 버튼 누르게 하면 지도
탐색 흐름이 깨지고, 특히 체크인은 "누른 그 순간"의 정확한 위치가 필요해서
예전에 받아둔 위치로는 안 됨.

---

## 출시 전 확인

- [x] release AAB/APK 빌드 — 2026-12-04 20:27, versionCode 23 확인
      (`BalletLog-1.18.apk`, `app-release.aab`)
- [x] 개인정보처리방침 — balletclass.cc/privacy·/ko 위치 데이터 사용 문구 반영 완료
- [x] 데이터 세이프티 섹션 — 위치 데이터 선언 완료, ACCESS_FINE_LOCATION 민감한
      권한 선언 폼도 같이 제출
- [x] App Store·Google Play·원스토어 모두 2026-12-18 승인·출시 완료

> versionCode 23은 어떤 트랙에든 업로드되는 순간 영구 점유됨.
> 태그 `v1.18` = `2b4fc95` (Android), `9ad50f3` (iOS).

---

## 원스토어 업로드 절차

1. 원스토어 개발자 센터 → 앱 관리 → Ballet Log → 새 버전 등록
2. APK 업로드: `BalletLog-1.18.apk` (versionCode 23)
3. 위 "1.18 Release Notes" 한국어 텍스트 붙여넣기
4. 심사 제출

## Play Store 업로드

Play Console → Production 트랙 → Create new release → AAB 업로드 → Release notes 붙여넣기.
**업로드 전 Data Safety 섹션 먼저 갱신할 것** (위 항목 참고).
