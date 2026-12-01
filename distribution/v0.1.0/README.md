# NFC Guard 0.1.0 내부 베타 배포물

[내부 배포 안내](../../docs/INTERNAL_DISTRIBUTION.md) · [출시 체크리스트](../../docs/RELEASE_CHECKLIST.md)

| 항목 | 값 |
|---|---|
| 패키지명 | `com.nfcguard.app` |
| 버전 | versionName 0.1.0 / versionCode 1 |
| SDK | minSdk 26 / targetSdk 36 |
| 소스 | 브랜치 `feature/unintended-tap-detection`, 커밋 `61da548` |
| 빌드 | 2026-12-01 09:32 KST, AGP 8.10.1, Gradle 8.11.1, JDK 21 (JBR 21.0.11), R8 적용 |
| 서명 | 팀 업로드 키 `CN=NFC Guard, OU=NFC Guard, O=NFC Guard, C=KR` (유효 2026-12-01 ~ 2054-04-18) |
| 업로드 인증서 SHA-256 | `F4:D5:2D:FA:9C:23:D5:73:0B:70:7D:2D:DF:24:B5:8F:41:2F:D4:27:90:5F:8F:29:50:EC:5C:E7:01:D3:E9:6D` |
| 서버 주소 | `http://localhost:8080` (운영 서버 미구축. 감지·알림·기록은 서버 없이 동작) |

## 파일
| 파일 | 용도 |
|---|---|
| `nfcguard-0.1.0-release.aab` | **Play Console 내부 테스트 업로드용.** 폰에 직접 설치할 수 없음 |
| 베타 APK | **[GitHub Releases](https://github.com/warden-sc/nfc-guard-/releases)의 `nfcguard-0.1.0-beta.N.apk`** - 같은 코드·R8, 비공개 베타 키 서명(GitHub Secrets). 누구나 받아 설치하고 다른 사람에게 넘겨도 설치 가능 |

파일 무결성 확인: `sha256sum -c SHA256SUMS` (Windows: `certutil -hashfile <파일> SHA256`)

## 베타 테스트 방법
- **Play 내부 테스트:** Play Console → 테스트 → 내부 테스트 → 새 버전에 AAB 업로드 → 테스터 링크 공유
- **APK 직접 설치:** Releases에서 받은 APK를 폰에서 열어 설치("출처를 알 수 없는 앱" 허용). 파일을 다른 사람에게 보내도 된다
- Play로 설치한 앱과 APK로 설치한 앱은 서명(Play 앱 서명 키 vs 업로드 키)이 달라 서로 덮어쓰기 설치가 안 된다. 한쪽으로 통일할 것
- 다음 버전은 versionCode 2 이상으로 빌드
