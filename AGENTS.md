# AGENTS.md

## Build & Test Commands

### Android
```bash
./gradlew assembleDebug   # Build debug APK
./gradlew installDebug    # Build + install on device
./gradlew test            # Run unit tests
```

### iOS (requires XcodeGen)
```bash
cd iosApp
xcodegen generate
xcodebuild -workspace iosApp.xcworkspace -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,name=iPhone 15' build
```

## Key Conventions

- **Widget refresh:** Any DB modification must call `WorkoutWidget().updateAll(context)` to update the home screen widget (Android)
- **Threading:** All database operations run on `Dispatchers.IO` via coroutines
- **Time values:** Use `System.currentTimeMillis()` for logging, `TimeUtils` for all display formatting
- **Workout types:** Fixed list in `Constants.kt` — do not make user-configurable

## Architecture (Cross-Platform)

- `shared/` — Kotlin Multiplatform module
  - `src/commonMain/` — Cross-platform code (UI, business logic, data models)
  - `src/androidMain/` — Android-specific implementations
  - `src/iosMain/` — iOS-specific implementations
- `androidApp/` — Android application (Compose + Glance widget)
- `iosApp/` — iOS application (Compose Multiplatform + SwiftUI WidgetKit)

## SDK Requirements

- **Android:** Min SDK 26, Target/Compile SDK 35
- **iOS:** Minimum iOS 15.0

## Dependencies

### Shared (Cross-Platform)
- Compose Multiplatform 1.7.0-beta03
- Kotlin Coroutines 1.8.1
- SQLDelight 2.0.1

### Android Only
- Jetpack Glance 1.1.0 (widget)

### iOS Only
- SwiftUI WidgetKit (native)
