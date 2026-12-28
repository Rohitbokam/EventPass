# Run the EventPass offline demo

The demo uses a distinct APK ID, `com.eventpass.app.demo`. It is debug-signed for evaluation; it is not a production or Play Store APK. It contains no production credentials and does not ask for account login, network, camera or SMS access. It uses Room storage and the same admission parser and repository as the organizer app.

## Build from source

Use JDK 17, Android SDK 36.1 and the included Gradle wrapper.

```sh
./gradlew :app:assembleDemo
./gradlew :app:testDebugUnitTest --tests 'com.example.util.PassCodeParserTest' --tests 'com.example.data.EventRepositoryTest'
```

An APK is generated at `app/build/outputs/apk/demo/` after a successful build. Build artifacts and test reports are available from successful [EventPass verification runs](https://github.com/Rohitbokam/EventPass/actions/workflows/android-build.yml). GitHub may require sign-in to download workflow artifacts. For installation on an Android emulator or test device, use an APK you trust from the matching commit, for example `adb install app/build/outputs/apk/demo/app-demo.apk`.

## Five-minute technical walkthrough

1. Launch **EventPass Demo**; generate a new fictional event with three sample guest names.
2. Choose the event; the dashboard shows zero admissions.
3. Tap one guest's **Token** button, then **Verify**. Exactly one entry should be admitted.
4. Verify the same token again: the result should be **ALREADY CHECKED IN** and the count should stay unchanged.
5. Tap another guest's **Morse** button; verify the full pattern. The result should be **ADMITTED**.
6. Pause the event, select the remaining guest's token and verify it. The result should be **EVENT PAUSED**; no new admission.
7. Resume, verify the remaining guest, then close and relaunch. The roster and counts should persist locally.
8. Verify an invalid code (e.g. `BAD99999`). It should not change a count.

These are manual acceptance steps to perform on a device. Mark each as passed only after observing it. Camera recognition, Firebase login and SMS delivery belong to the separately configured organizer app, not this demo.
