<a id="android-पर-ऑफ़लाइन-कार्य-सूची"></a>

# Offline task list on Android

[हिन्दी संस्करण](README.md)

In **मेरी कार्य सूची**, add tasks, mark completion and select **सभी**, **बाकी** or **पूरे** (all/pending/completed). Tasks persist in private phone storage. Close/reopen the app and continue from the same list.

<a id="बनाने-और-चलाने-की-तैयारी"></a>

## Build and run prerequisites

To generate your own copy with the standalone compiler, see the [Android offline-task-list starter](../../tutorial/android/task-list.en.md). Commands below build the checked-in example directly.

Compiler/Gradle require JDK 17 or 21 and Android SDK. The wrapper uses Gradle 8.10.2. In SDK Manager, install Platform 35, Build-Tools 35.0.0, Platform-Tools and NDK 28.2.13676358. Open this directory as a separate Gradle project in Android Studio if desired. Devices/emulators need Android 10 (API 29) or newer.

From the repository root:

```sh
mvn --batch-mode -DskipTests package
bash examples/android-offline-task-list/gradlew -p examples/android-offline-task-list assembleDebug
adb install -r examples/android-offline-task-list/app/build/outputs/apk/debug/app-debug.apk
```

Open **मेरी कार्य सूची**, enter `किताब पढ़ें 😀` under **नया कार्य** and click **जोड़ें**. Toggle completion and find it under **पूरे**. Close/reopen in airplane mode and check the list. The app requests neither internet nor shared-storage permission.

<a id="एक-कार्य-कहाँ-से-होकर-जाता-है"></a>

## A task's path

1. The [Compose screen](app/src/main/java/org/bhashitva/tasks/MainActivity.kt) accepts a title. Its ViewModel sends database work to a dedicated thread.
2. The [Kotlin store](app/src/main/java/org/bhashitva/tasks/NativeTaskStore.kt) passes title/store handle to generated `BhashBindings`. The compiler generates a JNI bridge from `bhash.exports`, using standard UTF-8 text.
3. [Bhash source](src/tasks.bhash) rejects control characters, empty titles and titles above १२० Unicode scalars. It binds titles to a SQLite statement using `?` and returns the new ID after commit.
4. Bhash creates a JSON list with IDs as decimal text to preserve ६४-bit integers. The bridge copies UTF-8 results into Kotlin `String` and frees the native buffer.
5. `संसाधन` closes statements/transactions. ViewModel removal closes the database and releases its handle on the same thread. If Android terminates the process, the next starts from committed transactions.

Each C name in [exports](bhash.exports) maps to a Bhash signature, for example `bhash_tasks_add = कार्यजोड़ो(कार्यभंडार, पाठ) -> पूर्णांक`. Success returns an ID; invalid titles return ०. `स्थितिरखो` sets task status and returns `असत्य` for unknown IDs.

<a id="केवल-साझा-लाइब्रेरी-बनाएँ"></a>

## Build only the shared library

Set `ANDROID_NDK_HOME` to the SDK's NDK directory, or supply `--ndk` below.

```sh
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile examples/android-offline-task-list/bhash.project \
  --target android --abi arm64-v8a --android-api 29 \
  --exports examples/android-offline-task-list/bhash.exports -o target/tasks-arm64
```

Output must be a new directory. It contains `libbhash_app.so`, `bhash_app.h`, `bhash_embed.h`, ABI details and separate debug symbols. `--abi x86_64` builds x86-64. To run the same C interface without Android on Linux x86-64, use `native library` and LLVM 18.

For bindings in another Android Gradle project, add `--jni-package org.example.myapp.bhash`. Output also includes `BhashBindings.kt` and `bhash_jni.c`. Add Kotlin to app sources and link JNI through the NDK with `libbhash_app.so`. The prepared starter automates this in Gradle.

<a id="परीक्षण"></a>

## Tests

```sh
# Linux x86-64 पर clang-18, llvm-objcopy-18 और nm के साथ।
python3 scripts/test_native_embedding.py

# चल रहे Android एमुलेटर या जुड़े उपकरण के साथ।
bash examples/android-offline-task-list/gradlew -p examples/android-offline-task-list connectedDebugAndroidTest
```

The first test forces collection on every allocation and checks zero live allocations at shutdown. It covers UTF-8, invalid handles, exceptions and the database across two processes. The second checks adding/completing tasks, filters and screen recreation under the same GC mode on Android. In Windows PowerShell, run `& .\examples\android-offline-task-list\gradlew.bat -p examples/android-offline-task-list connectedDebugAndroidTest`.

See the [C interface contract and Android design](../../docs/android-native-mobile-design.md) for handle, byte and thread rules.
