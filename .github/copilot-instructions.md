# SMS Forward repository instructions

## Build, test, and lint

Run Gradle through the checked-in wrapper. The project requires JDK 17 and an
Android SDK with API 34.

```bash
# Build the release APK (the README's standard build)
./gradlew assembleRelease

# Build all variants, as CI does
./gradlew assemble --stacktrace

# Run Android lint, as CI does
./gradlew lintRelease --stacktrace

# Run local JVM tests
./gradlew testDebugUnitTest

# Run one local test method
./gradlew testDebugUnitTest \
  --tests "com.pierreduchemin.smsforward.ExampleUnitTest.addition_isCorrect"

# Run instrumented tests on a connected device or emulator
./gradlew connectedDebugAndroidTest

# Run one instrumented test class
./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.pierreduchemin.smsforward.ExampleInstrumentedTest
```

There is no separate formatter or style-lint task. Local tests live under
`app/src/test`; device tests live under `app/src/androidTest`.

## Architecture

This is a single-module Kotlin/XML Android application using MVVM, ViewBinding,
Navigation, Hilt, Room, LiveData, and coroutines.

- `App` initializes Hilt. `AppModule` owns the singleton Room database and
  provides repositories and `RedirectionManager`. Room entities and DAOs are in
  `data/source/database`; repository classes implement the corresponding
  `*DataSource` interfaces.
- `MainActivity` hosts the Navigation graph and the shared runtime-permission
  launcher. Feature fragments own ViewBindings and render state exposed by
  Hilt ViewModels. Database work from ViewModels normally runs in
  `viewModelScope` on `Dispatchers.IO`.
- The forwarding path is independent of the UI:
  `SmsReceiver` reads and joins multipart incoming SMS messages, normalizes the
  sender with `PhoneNumberUtils`, and calls `RedirectionManager`.
  `RedirectionManager` checks global activation, loads forwarding rules, matches
  the sender exactly or by regex, formats the forwarded body, and uses
  `SmsManager` to send one or multiple outgoing messages.
- `GlobalModel` stores application-wide activation and advanced-mode state.
  `ForwardModel` stores each sender-to-destination rule. Room `LiveData`
  observers in `RedirectListViewModel` keep the list, activation switch,
  notification, and dynamically registered receiver synchronized.
- The manifest also declares the SMS and boot receivers. Boot handling restores
  receiver registration and the persistent notification when forwarding is
  active, so changes to activation behavior must account for app startup,
  process lifetime, and device reboot—not only the visible fragment.

## Repository-specific conventions

- A normal forwarding rule stores phone numbers twice: `from`/`to` are unified
  E.164 values used for matching and sending, while `vfrom`/`vto` are
  user-facing national-format values. `vfromName` is an optional contact label.
  Use `PhoneNumberUtils` when creating or comparing normal-mode rules.
- Advanced mode changes only the source side: `from` and `vfrom` contain the
  validated regex and `isRegex` is true; the destination remains a normalized
  phone number. Keep regex validation in the rule-creation path because the
  receiver treats an invalid persisted regex as an exceptional state.
- Activation is persisted in the single `GlobalModel` row (created with ID 1).
  Toggling it also controls the persistent notification and dynamic SMS
  receiver. Deleting the final forwarding rule deactivates forwarding.
- UI state is represented by feature-local sealed interfaces such as
  `SwitchState` and `ButtonState`, exposed through LiveData and rendered by the
  fragment. Preserve this fragment/ViewModel split when extending a screen.
- Runtime permissions are coordinated through `MainActivity`'s
  `PermissionRegisterer`/`PermissionSubscriber` contract. Android 13 and newer
  additionally request `POST_NOTIFICATIONS`.
- UI uses ViewBinding-generated classes rather than view lookup. Navigation
  actions belong in `res/navigation/nav_graph.xml`; user-visible text belongs
  in resources. Keep English and French strings aligned, and account for both
  portrait and `layout-land` variants where a screen has both.
- Room currently uses schema version 5 with `fallbackToDestructiveMigration()`
  and does not export schemas. Entity or DAO changes must update the database
  version and deliberately preserve or accept the existing destructive
  migration behavior.
- A forwarding rule may store `sourceSubscriptionId`. This criterion is only
  applied while multiple SIM subscriptions are active; null means any SIM, and
  mono-SIM devices retain the unfiltered behavior.
- The project is hosted and reviewed on GitLab. Follow `CONTRIBUTING.md`: match
  the existing code style and avoid cosmetic-only patches.
