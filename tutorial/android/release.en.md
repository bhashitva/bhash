<a id="भाष-android-ऐप-की-हस्ताक्षरित-रिलीज़-signed-release"></a>

# Signed release of a Bhash Android app

[हिन्दी संस्करण](release.md)

Create two application files from a Bhash Android project: upload the **Android App Bundle (AAB)** to Google Play Console; install the **APK** directly on a test phone/emulator. A third file contains native debug symbols so Play Console crash investigations can identify functions/source lines.

<a id="१-रिलीज़-की-तैयारी"></a>

## 1. Prepare the release

Following [your first Android app](README.en.md), install JDK 17 or 21, SDK Platform 36, Build-Tools 35.0.0 and NDK 28.2.13676358. Use a compiler containing release commands to create a new `android init` project. For older starters, migrate Bhash files, exports, Compose screens and resources to the new project. Preserve `applicationId` for already published apps.

In `app/build.gradle.kts`, `versionName` is the user-visible version. Increment `versionCode` for every subsequent Play release. The starter targets API 36 and runs from API 29. [Google Play target API requirements](https://developer.android.com/google/play/requirements/target-sdk)

<a id="२-अपलोड-कुंजी-तैयार-करें"></a>

## 2. Prepare an upload key

Use **Play App Signing**. You sign the AAB with your **upload key**; Google Play uses the **app signing key** for APKs delivered to users. Existing apps must use their registered upload key. [Android signing guide](https://developer.android.com/studio/publish/app-signing)

For new apps, JDK `keytool` prompts for a password. Keep keystores outside the project and maintain a secure backup.

```text
keytool -genkeypair -keystore "../myapp-upload.p12" -storetype PKCS12 -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Set four environment variables in the same terminal. Enter passwords through hidden prompts instead of shell history. PKCS12 may use the same store/key password.

Windows PowerShell:

```powershell
$env:BHASH_ANDROID_KEYSTORE = (Resolve-Path "../myapp-upload.p12").Path
$env:BHASH_ANDROID_KEY_ALIAS = "upload"
$env:BHASH_ANDROID_STORE_PASSWORD = [Net.NetworkCredential]::new("", (Read-Host "Keystore password" -AsSecureString)).Password
$env:BHASH_ANDROID_KEY_PASSWORD = $env:BHASH_ANDROID_STORE_PASSWORD
```

Linux Bash:

```bash
export BHASH_ANDROID_KEYSTORE="$(realpath ../myapp-upload.p12)"
export BHASH_ANDROID_KEY_ALIAS=upload
read -rs -p 'Keystore password: ' BHASH_ANDROID_STORE_PASSWORD; echo
export BHASH_ANDROID_STORE_PASSWORD
export BHASH_ANDROID_KEY_PASSWORD="$BHASH_ANDROID_STORE_PASSWORD"
```

If key passwords differ, read the key password separately into `BHASH_ANDROID_KEY_PASSWORD`. Automated builds should obtain these values from CI secrets. Keep keystores/passwords out of Git, build logs and release files.

<a id="३-हस्ताक्षर-करें-और-पैकेज-जाँचें"></a>

## 3. Sign and inspect packages

Run from the project root:

```text
java -jar bhash/compiler.jar android release
```

The command verifies both package signatures and matching certificates. It checks 16 KB ELF segment alignment, reads the AAB's 16 KB packaging setting, generates a test APK and checks library ZIP alignment in that APK and the signed release APK. It also matches Bhash/JNI symbol identities for both Android ABIs against packaged libraries. [Android 16 KB guide](https://developer.android.com/guide/practices/page-sizes)

On success, `app/build/outputs/bhash-release/` contains:

| File | Use |
| --- | --- |
| `app-release.aab` | Upload to Play Console **Internal testing**. |
| `app-release.apk` | Install directly on a phone/emulator for testing. |
| `native-debug-symbols.zip` | Keep with that release. Symbols are also in the AAB; use this ZIP where separate symbol uploads are required. |

For direct installation, run `adb install -r app/build/outputs/bhash-release/app-release.apk` on a connected device. If an existing debug app uses another signing key, use a separate test device/emulator. After Play Console upload, install through your test group and verify. [Using symbols in Play Console](https://developer.android.com/build/include-native-symbols)

Close the terminal or remove both password environment variables when finished.
