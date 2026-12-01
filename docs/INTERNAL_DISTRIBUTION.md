# 내부 배포 (APK / AAB)

[출시 체크리스트](RELEASE_CHECKLIST.md) · [개발 환경](SETUP.md)

`feature/unintended-tap-detection`(및 `main`)에 푸시할 때마다 GitHub Actions **CI**가 아래 파일을 만든다.
받는 곳: 저장소 **Actions** 탭 → 최신 초록색 CI 실행 → 맨 아래 **Artifacts**. 버전은 `0.1.{실행 번호}`로 자동 증가한다.

| 아티팩트 | 파일 | 용도 |
|---|---|---|
| `nfcguard-internal-apk` | `nfcguard-0.1.N-internal.apk` | **팀 내부 설치용.** 모든 빌드가 같은 테스트 키로 서명되어 새 버전을 덮어쓰기 설치 가능(기록 유지) |
| `nfcguard-release` | `nfcguard-0.1.N-release.aab` / `.apk` | **Play Console 업로드용** (R8 축소 적용). 업로드 키가 등록돼 있을 때만 서명됨 |
| | `...-release-UNSIGNED.aab/.apk` | 업로드 키가 아직 없을 때. 설치·업로드 불가, 빌드 확인용 |

## 공개 베타 배포 (GitHub Releases) - 외부 테스터 공유용
태그를 푸시하면 `Beta release` 워크플로가 베타 APK를 빌드해 [Releases](https://github.com/warden-sc/nfc-guard-/releases)에 올린다.
```bash
git tag v0.1.0-beta.2 && git push origin v0.1.0-beta.2
```
- `nfcguard-<버전>-beta.N.apk`: release와 같은 코드·R8, **비공개 베타 키 서명** → 로그인 없이 누구나 받고, 받은 파일을 다른 사람에게 보내도 설치된다
- 베타 키 Secrets(`NFCGUARD_BETA_*`)가 없으면 워크플로가 **게시하지 않고 실패**한다. 공개된 `internal-debug.keystore`로 서명하면 누구나 같은 키로 변조 APK를 만들어 "업데이트"로 덮어써 기기 내 기록(위치 포함)을 가져갈 수 있기 때문이다
- 같은 버전의 서명 AAB가 `distribution/v<버전>/`에 있으면 함께 첨부된다 (Play 업로드용)
- 베타 APK의 versionCode는 1000+실행번호라서 CI 내부용 APK 위에 덮어 설치된다. 반대로 베타 위에 CI 내부용(낮은 versionCode)은 설치되지 않으니 베타 테스터는 Releases 버전만 쓴다
- 정식 배포는 Play(업로드 키 → Play 앱 서명)로 한다. 베타 APK와 Play 버전은 서명이 달라 서로 덮어쓰기 설치가 안 된다

### 베타 서명 키 등록 (1회, 운영 담당자)
Play 업로드 키와 **다른 키**를 쓴다(베타 키가 새어도 Play 앱에는 영향이 없게).
```bash
keytool -genkeypair -v -keystore nfcguard-beta.jks -alias beta -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=NFC Guard Beta"
certutil -encode nfcguard-beta.jks beta.b64     # Windows (BEGIN/END 줄 삭제) · Linux: base64 -w0 nfcguard-beta.jks > beta.b64
```
저장소 **Settings → Secrets and variables → Actions**에 등록: `NFCGUARD_BETA_KEYSTORE_BASE64`(beta.b64 내용), `NFCGUARD_BETA_STORE_PASSWORD`, `NFCGUARD_BETA_KEY_ALIAS`(`beta`), `NFCGUARD_BETA_KEY_PASSWORD`.
`gh`가 있으면 `gh secret set NFCGUARD_BETA_KEYSTORE_BASE64 < beta.b64` 처럼 등록할 수 있다. 등록 후 `beta.b64`는 지우고 `.jks`·비밀번호는 업로드 키와 따로 백업한다.

## 팀원 폰에 설치하기 (internal APK)
1. `nfcguard-internal-apk` 받기 → 압축 풀기
2. 폰으로 옮겨 설치("출처를 알 수 없는 앱" 허용) 또는 `adb install -r nfcguard-0.1.N-internal.apk`
3. 다음 버전부터는 **그냥 덮어써서 설치**하면 된다
   - 2026-11-30 이전에 받은 debug APK가 설치돼 있으면 서명이 달라 한 번은 삭제 후 설치해야 한다

**서버 주소:** 기본값은 `http://localhost:8080`이라 서버 기능(데이터 제공·라벨 전송)은 PC에 USB로 연결하고
`tools/local/connect-phone`을 실행한 폰에서만 동작한다. 감지·알림·기록은 서버 없이 동작한다.
서버를 빌린 뒤에는 저장소 **Settings → Secrets and variables → Actions → Variables**에
`NFCGUARD_BACKEND_URL` = `https://내-서버-도메인` 을 등록하면 이후 빌드부터 그 주소로 연결된다(HTTPS만 가능).

## Play 업로드 키 등록 (1회, 운영 담당자)
Play에 올리는 AAB는 **업로드 키**로 서명해야 한다. 키를 잃어버리거나 유출되면 곤란하므로 담당자 PC에서 만들고 안전하게 보관한다.

```bash
# 1) 키 만들기 (JDK의 keytool). 비밀번호·이름을 묻는다
keytool -genkeypair -v -keystore nfcguard-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000

# 2) GitHub Secrets에 넣을 수 있게 base64로 변환
base64 -w0 nfcguard-upload.jks > upload.b64        # Linux
base64 -i nfcguard-upload.jks -o upload.b64        # Mac
certutil -encode nfcguard-upload.jks upload.b64    # Windows (첫 줄·마지막 줄의 BEGIN/END 줄은 지우고 붙여넣기)
```

3) GitHub 저장소 **Settings → Secrets and variables → Actions → New repository secret** 에 4개 등록

| Secret 이름 | 값 |
|---|---|
| `NFCGUARD_UPLOAD_KEYSTORE_BASE64` | `upload.b64` 내용 전체 |
| `NFCGUARD_UPLOAD_STORE_PASSWORD` | 키스토어 비밀번호 |
| `NFCGUARD_UPLOAD_KEY_ALIAS` | `upload` |
| `NFCGUARD_UPLOAD_KEY_PASSWORD` | 키 비밀번호 |

4) 다음 CI부터 `nfcguard-release`에 서명된 `.aab`가 나온다. `upload.b64`는 지우고, `.jks`와 비밀번호는 비밀번호 관리자 등에 백업한다.

## Play Console 내부 테스트에 올리기
1. Play Console → 앱 만들기 (패키지명 `com.nfcguard.app`)
2. **테스트 → 내부 테스트** → 테스터 이메일 목록(최대 100명) 지정
3. 새 버전 만들기 → **Play App Signing** 사용 → 서명된 `nfcguard-0.1.N-release.aab` 업로드
4. 테스터에게 참여 링크 공유 → Play 스토어에서 설치·자동 업데이트

※ 내부 테스트는 정식 출시 조건(비공개 테스트 12명·14일)에 포함되지 않는다. 그 조건은 **비공개 테스트** 트랙에서 채운다.
※ 내부용 테스트 키(`android/app/internal-debug.keystore`, 비밀번호 `android`)는 공개되어 있으므로 Play 업로드에 쓰면 안 된다.
