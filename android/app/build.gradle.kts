plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// 로컬/CI에서 넘기는 설정값: ~/.gradle/gradle.properties 또는 -P옵션 (저장소에 커밋하지 않음)
fun prop(name: String): String? = (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.nfcguard.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nfcguard.app"
        minSdk = 26   // HCE + LINEAR_ACCELERATION 안정 지원 기준
        targetSdk = 36 // Google Play: 2026-08-31부터 신규 앱/업데이트는 API 36 타깃 필수
        // Play 업로드마다 versionCode는 반드시 증가해야 함
        versionCode = (prop("nfcguard.versionCode") ?: "1").toInt()
        versionName = prop("nfcguard.versionName") ?: "0.1.0"
        // server-java 주소. 기본값 localhost + `adb reverse tcp:8080 tcp:8080` 이면
        // 실기기·에뮬레이터 모두 PC에서 실행 중인 서버에 연결된다 (CI가 만든 APK 그대로 사용 가능).
        // 실배포는 -Pnfcguard.backendUrl=https://... (또는 ~/.gradle/gradle.properties)
        val backendUrl = prop("nfcguard.backendUrl") ?: "http://localhost:8080"
        buildConfigField("String", "BACKEND_URL", "\"$backendUrl\"")
        // 개인정보처리방침 공개 URL (Play Console에도 같은 주소 등록). 기본: 서버가 서빙하는 정적 페이지
        val privacyUrl = prop("nfcguard.privacyPolicyUrl") ?: "$backendUrl/privacy.html"
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"$privacyUrl\"")
        // Play Integrity: Play Console에 연결한 Google Cloud 프로젝트 번호 (0 = 지정 안 함)
        buildConfigField("long", "PLAY_CLOUD_PROJECT_NUMBER", "${prop("nfcguard.cloudProjectNumber") ?: "0"}L")
        // ml-python/model_export.py --generate-key 가 출력한 공개키(base64). 비우면 서명 검증 생략(개발용)
        buildConfigField("String", "MODEL_SIGNING_PUBLIC_KEY", "\"\"")
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    // 업로드 키 서명 (Play App Signing 사용 시 이 키는 "업로드 키"). 키 파일·비밀번호는 커밋 금지
    signingConfigs {
        // 내부 테스트용 고정 키 (저장소에 공개된 테스트 전용 키, Play 업로드에 절대 사용 금지).
        // 기본 debug 키는 PC·CI마다 달라서 새 빌드를 덮어쓰기 설치할 수 없었음 -> 모든 debug 빌드가 같은 서명
        getByName("debug") {
            storeFile = file("internal-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("upload") {
            prop("nfcguard.signing.storeFile")?.let { storeFile = file(it) }
            storePassword = prop("nfcguard.signing.storePassword")
            keyAlias = prop("nfcguard.signing.keyAlias")
            keyPassword = prop("nfcguard.signing.keyPassword")
        }
        // 공개 베타 배포용 비공개 키 (업로드 키와 분리: 유출돼도 Play 앱에는 영향 없음).
        // CI는 GitHub Secrets NFCGUARD_BETA_* 에서 받는다. 키 파일·비밀번호는 커밋 금지
        create("beta") {
            prop("nfcguard.beta.signing.storeFile")?.let { storeFile = file(it) }
            storePassword = prop("nfcguard.beta.signing.storePassword")
            keyAlias = prop("nfcguard.beta.signing.keyAlias")
            keyPassword = prop("nfcguard.beta.signing.keyPassword")
        }
    }

    buildTypes {
        release {
            // R8 코드 축소·난독화 + 미사용 리소스 제거
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // 서명 정보가 없으면 서명 안 된 AAB/APK (CI 빌드 검증용)
            if (prop("nfcguard.signing.storeFile") != null) signingConfig = signingConfigs.getByName("upload")
        }
        // 공개 베타 테스트용: release와 같은 코드·R8 최적화, 서명은 비공개 베타 키.
        // 공개된 internal-debug 키로 서명하면 누구나 같은 키로 변조 APK를 만들어 "업데이트"로 덮어쓸 수 있으므로 쓰지 않는다.
        // 베타 키가 없으면 서명 없이 빌드되어 설치 불가 -> 워크플로가 게시를 중단한다
        create("beta") {
            initWith(getByName("release"))
            signingConfig = if (prop("nfcguard.beta.signing.storeFile") != null) signingConfigs.getByName("beta") else null
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3") // enableEdgeToEdge
    implementation("com.google.android.material:material:1.12.0")
    implementation("org.tensorflow:tensorflow-lite:2.16.1")
    implementation("com.google.android.play:integrity:1.4.0")

    testImplementation("junit:junit:4.13.2")
}
