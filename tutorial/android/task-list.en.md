<a id="भाष-से-ऑफ़लाइन-android-कार्य-सूची-offline-task-list"></a>

# Offline Android task list with Bhash

[हिन्दी संस्करण](task-list.md)

Build **मेरी कार्य सूची** (my task list). Kotlin/Jetpack Compose provide the screen; Bhash validates titles and stores tasks in the phone's private SQLite database. The compiler generates Kotlin functions and JNI bridges at build time.

<a id="१-नया-ऐप-बनाएँ"></a>

## 1. Create an application

Prepare JDK/Android SDK according to [your first Android app](README.en.md). In VS Code, run **Bhash: New Android Project** and choose **Hindi Offline Task List**. Select the destination; use, for example, directory `hindi-tasks` and identity `org.example.hinditasks`. The extension creates the project with its compiler and opens a new window.

Start an emulator. In the new window, check tools with **Bhash: Android Check Setup** and run **Bhash: Android Run**. View messages with **Bhash: Android Logcat**.

For CLI creation, obtain a standalone compiler with `--template task-list`, named `bhash-compiler.jar` below:

```text
java -jar bhash-compiler.jar android init hindi-tasks --id org.example.hinditasks --template task-list
cd hindi-tasks
java -jar bhash/compiler.jar android doctor
java -jar bhash/compiler.jar android run
```

Connect an emulator/phone first. Use `android build` for APK-only output. Set a custom display name by adding `--name "मेरे काम"` to `init`. After `android run`, enter `किताब पढ़ें 😀` in **नया कार्य** and click **जोड़ें**. Mark it complete and find it under **पूरे**. Close/reopen the app; the list reappears.

<a id="२-स्क्रीन-से-डेटाबेस-तक-का-रास्ता-देखें"></a>

## 2. Follow the path from screen to database

1. The Compose screen in `MainActivity.kt` accepts the title. `TaskListModel` sends work to `BhashRuntime.onWorker { ... }` so the main screen remains responsive while awaiting results.
2. `NativeTaskStore.kt` calls `BhashBindings.bhash_tasks_add` with `BhashHandle` and `String` arguments, returning `Long`.
3. `bhash.exports` maps that Kotlin name to a function in `src/tasks.bhash`. `कार्यजोड़ो` validates the title, binds SQLite parameters, commits the transaction and returns a new ID. Invalid titles return ०.
4. When the screen is removed, the model closes the store on the same worker. Bhash `भंडारबंदकरो` closes SQLite first, then Kotlin `use` releases the handle. Database and Bhash GC can thus clean their respective resources.

<a id="३-अपना-निर्यात-जोड़ें"></a>

## 3. Add an export

Append a screen-heading function to `src/tasks.bhash`:

```bhash
फलन स्क्रीनशीर्षक() -> पाठ {
    लौटाओ "आज के काम";
}
```

Add this line to `bhash.exports`:

```text
bhash_tasks_heading = स्क्रीनशीर्षक() -> पाठ
```

Import `BhashBindings` and `produceState` in `app/src/main/java/org/bhashitva/tasks/MainActivity.kt`:

```kotlin
import androidx.compose.runtime.produceState
import org.bhashitva.tasks.bhash.BhashBindings
```

In `TaskList`, add state before `Column`, then replace the first argument of old `Text("मेरी कार्य सूची", ...)` with `heading`:

```kotlin
val heading by produceState("मेरी कार्य सूची") {
    value = BhashRuntime.onWorker { BhashBindings.bhash_tasks_heading() }
}
```

Rerun `android run`; **आज के काम** appears. Gradle `buildBhashNative` generates JNI bridges for both ABIs and `app/build/generated/bhash/kotlin/BhashBindings.kt` from the new export. Always edit Bhash source/exports; later builds overwrite generated files.

| Bhash type | Kotlin type |
| --- | --- |
| `पूर्णांक` | `Long` |
| `तार्किक` | `Boolean` |
| `पाठ` | `String` |
| Class/record accepted in exports | `BhashHandle` |
| `शून्य` result | `Unit` |

The bridge encodes standard UTF-8. Handles reference live Bhash objects; use and `close()` them on the same worker. The compiler records the expected exported class in the C interface and checks it at runtime calls. Releasing handles differs from closing application resources; follow the SQLite-store order above.

Bhash exceptions become Kotlin `BhashException`, containing status and available Bhash messages. Screen cancellation can discard queued work. Already running writes finish; next use rereads the database. If a worker directly returns a new handle and its result is cancelled, the worker releases it. Clean multiple handles/application resources within the worker using `use` or `finally`.

<a id="४-परीक्षण-और-रिलीज़"></a>

## 4. Tests and release

Run on an active emulator; PowerShell uses `./gradlew.bat connectedDebugAndroidTest`.

```sh
./gradlew connectedDebugAndroidTest
```

The runner forces repeated Bhash GC from the first allocation. Tests cover Hindi/emoji, screen recreation, calling after exceptions, handle closure and database reopening. CI also reads persisted tasks in separate Android processes. When ready, create a [signed APK and App Bundle](release.en.md).
