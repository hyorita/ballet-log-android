# Ballet Log 1.17.1 — 업로드 자료

versionCode 22 / versionName 1.17.1. iOS 1.17.1(build 1) 동기화.

패치 버전 — 크리스마스 아이콘 + 음악 부스트 하나짜리라 1.17 같은 minor bump가
아니라 1.16.1 급 패치로 분류(사용자 결정).

빌드 산출물:
- 원스토어: `app/build/outputs/apk/release/BalletLog-1.17.1.apk`
- Play Store: `app/build/outputs/bundle/release/app-release.aab`

```bash
./gradlew :app:assembleRelease :app:bundleRelease   # APK·AAB 같은 시점에 같이
```

---

## 1.17.1 Release Notes (Play Store / 원스토어 공용)

스토어 "이번 버전의 새로운 기능" 필드에 그대로 붙여넣기. iOS `WHATS-NEW-1.17.1.md`와 같은 문구.

### 한국어

```
✨ 1.17.1
• 크리스마스 한정 앱 아이콘과 시즌 음악 추천 — 12월 8일부터 25일까지만 자동으로 적용됐다가, 다시 평소대로 돌아와요.
```

### English

```
✨ 1.17.1
• A Christmas app icon and themed music picks for the season — both switch automatically December 8-25, then back to normal.
```

### 日本語

```
✨ 1.17.1
• 期間限定のクリスマスアイコンとシーズン音楽のおすすめ — 12月8日から25日の間だけ自動で切り替わり、終わるといつも通りに戻ります。
```

---

## 1.17.1 변경사항 (개발자 메모)

iOS와 동일 커밋 순서로 포팅:

1. **크리스마스 대체 앱 아이콘** — `LauncherChristmas` activity-alias 추가,
   `SeasonalAppIcon`이 Default/Halloween/Christmas 중 하나 선택. 사용자 제공
   이미지("4a" — 순록뿔 쓴 포인트슈즈 + 빨간 코, 점 없는 버전), 라이트/다크
   구분 없이 단일 이미지.
2. **크리스마스 음악 가중치 부스트** — `CatalogRepository.isChristmasSeason` +
   `christmasBoostWeight`(14). 카탈로그에 이미 "christmas" 테마 태그가
   빌드 타임에 자동으로 붙어있어서 파이프라인 변경 불필요.

**창은 12/8~25** — 처음엔 할로윈처럼 12/19~25(크리스마스 당일로 끝나는 한 주)로
시작했다가, 사용자 요청으로 12/8(Immaculate Conception, 트리를 전통적으로
이날부터 장식하는 날)부터로 넓힘. 아이콘·음악 부스트 둘 다 같은 창 — 할로윈 때
아이콘만 좁게 냈다가 나중에 넓힌 실수를 반복 안 하려고 처음부터 통일.

**Room 스키마 변경 없음. 새 권한 없음.**

---

## 출시 전 확인

- [x] release AAB/APK 빌드 — 2026-12-02 14:09, versionCode 22 확인
- [x] 개인정보처리방침 URL — 변경 없음
- [x] 데이터 세이프티 섹션 — 변경 없음 (앱이 새로 수집하는 데이터 없음)
- [x] App Store·Google Play·원스토어 모두 승인·출시 완료 (2026-12-04)

> versionCode 22는 어떤 트랙에든 업로드되는 순간 영구 점유됨.
> 태그 `v1.17.1` = `28103dc` (Android), `154343b` (iOS).

**타이밍 중요했음**: 12/8 전에 세 스토어 모두 승인·출시 완료 — 할로윈 때 늦게 제출해서 기간이 거의
끝나갈 때 겨우 나갔던 전례를 반복하지 않음.

---

## 원스토어 업로드 절차

1. 원스토어 개발자 센터 → 앱 관리 → Ballet Log → 새 버전 등록
2. APK 업로드: `BalletLog-1.17.1.apk` (versionCode 22)
3. 위 "1.17.1 Release Notes" 한국어 텍스트 붙여넣기
4. 심사 제출

## Play Store 업로드

Play Console → Production 트랙 → Create new release → AAB 업로드 → Release notes 붙여넣기.
