<a id="भाष-से-पहला-android-ऐप-bhash-android-starter-kit"></a>

# Your first Android app with Bhash (starter kit)

[हिन्दी संस्करण](README.md)

Build an Android application whose screen uses Kotlin/Jetpack Compose and whose greeting comes from a Bhash function. Change that function and rerun the same application on a phone/emulator.

<a id="१-निर्माण-के-औज़ार-तैयार-करें"></a>

## 1. Prepare build tools

On Windows/Linux x86-64, install JDK 17 or 21 and Android SDK. Select these in Android Studio **SDK Manager**:

| Component | Version |
| --- | --- |
| Android SDK Platform | 36 |
| Android SDK Build-Tools | 35.0.0 |
| Android SDK Platform-Tools | Install; includes `adb`. |
| NDK (Side by side) | 28.2.13676358 |
| Android Emulator and Android 10 x86-64 image | Select API 29 for the emulator. |

Builds use the NDK's own Clang. Separate LLVM, C development tools or WSL on Windows are unnecessary. Initial Gradle/Android-library downloads need internet.

With multiple JDKs, point `JAVA_HOME` at JDK 17 or 21. Set `ANDROID_HOME` to the SDK root. Android Studio may also store SDK paths as `sdk.dir` in project `local.properties`. These machine-specific paths need not be committed.

<a id="२-नया-प्रोजेक्ट-बनाएँ"></a>

## 2. Create a project

Obtain a standalone compiler JAR containing Android starter commands; below it is named `bhash-compiler.jar`. Commands work in Windows PowerShell and Linux.

```text
java -jar bhash-compiler.jar android init "My Bhash App" --id org.example.myapp
cd "My Bhash App"
java -jar bhash/compiler.jar android doctor
```

`--id` is the Android application identity. Choose dot-separated lowercase English segments such as `org.example.myapp`. The default display name is **भाष ऐप**. Set `--name "My Bhash App"` on creation or edit `app/src/main/res/values/strings.xml` later.

`doctor` reports JDK, SDK, NDK, compiler SHA-256 and ADB status. APKs can be built without an active device. `bhash/compiler.jar` copies the compiler used to create the project. On another computer, put that exact JAR there; Gradle verifies its expected SHA-256.

<a id="३-ऐप-बनाएँ-और-चलाएँ"></a>

## 3. Build and run

Start an API 29+ emulator through Android Studio **Device Manager**. For a phone, enable USB debugging, connect it and authorize the computer on the phone.

```text
java -jar bhash/compiler.jar android build
java -jar bhash/compiler.jar android run
```

`build` produces Bhash libraries for both supported ABIs and includes them in the APK. Debug output is `app/build/outputs/apk/debug/app-debug.apk`. `run` builds, installs and opens the app. With multiple devices, supply the serial reported by `doctor`:

```text
java -jar bhash/compiler.jar android run --device emulator-5554
```

To use Android Studio, open the new directory as a Gradle project, select JDK 17 or 21 for Gradle, choose a device and press **Run**.

In VS Code, open the project root. **Bhash: Android Check Setup** checks tools; **Bhash: Android Select Device** chooses emulator/phone. **Bhash: Android Build** creates a debug APK; **Bhash: Android Run** installs/opens it. **Bhash: Android Logcat** shows the running application's main-process messages in the terminal. Restart the Logcat task after restarting the application.

<a id="४-भाष-फलन-बदलें"></a>

## 4. Change a Bhash function

Open `src/greeting.bhash`:

```bhash
फलन अभिवादन(नाम: पाठ) -> पाठ {
    स्थिर शुरुआत: पाठ = "नमस्ते" + ", ";
    लौटाओ शुरुआत + नाम + "! 😀";
}
```

Initially the screen shows **नमस्ते, भाष! 😀**. Replace `"नमस्ते"` with `"स्वागत"`, save and rerun `android run`. The screen now shows **स्वागत, भाष! 😀**. Gradle sees the changed source and rebuilds the native library.

`bhash.exports` exports `अभिवादन` as `bhash_greeting`. Gradle generates Kotlin `BhashBindings.bhash_greeting` and its JNI bridge from this list. The bridge forwards UTF-8 text, copies results and frees the C buffer. Add functions through Bhash source and `bhash.exports`; their Kotlin functions appear on the next build. Call from Compose inside `BhashRuntime.onWorker { ... }`.

<a id="५-परीक्षण-चलाएँ"></a>

## 5. Run tests

Restore the original greeting and run on a connected emulator. In PowerShell, use `./gradlew.bat` instead of `./gradlew`.

```sh
./gradlew connectedDebugAndroidTest
```

Tests recreate the screen and check multiple UTF-8 greetings. The runner enables forced Bhash GC at every allocation; ordinary CLI debug applications do not enable this test mode.

Next, create an [offline task-list starter](task-list.en.md) and add your own Bhash function. For Google Play, create a [signed release and App Bundle](release.en.md).
