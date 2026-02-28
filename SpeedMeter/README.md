# SpeedMeter

A native Android application for recording and displaying GPS-based speed data.

## Features

- Real-time GPS speed tracking
- Speed recording with pause/resume functionality
- Maximum and average speed calculations
- CSV export for recorded speed data
- Share recorded data via email or other apps
- Visual speed chart

## Requirements

- Android API 26+ (Android 8.0 Oreo)
- Location permissions required

## Building

### Prerequisites

- JDK 17+ (JDK 21 is fine)
- Android SDK (API 35)
- Uses the included **Gradle Wrapper** (no system Gradle required)

> Note: CI (GitHub Actions) installs the Android SDK automatically. Locally, you must have Android SDK installed and ANDROID_HOME (or local.properties with sdk.dir=) configured.

### Build Commands

```bash
# Run unit tests
./gradlew test

# Run instrumentation tests (requires emulator or device)
./gradlew connectedDebugAndroidTest

# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease
```

## Project Structure

```
SpeedMeter/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/speedmeter/app/
│   │   │   │   ├── MainActivity.kt       # Main UI activity
│   │   │   │   ├── MainViewModel.kt      # UI state management
│   │   │   │   ├── SpeedRecorder.kt      # GPS tracking service
│   │   │   │   ├── CsvWriter.kt          # CSV file handling
│   │   │   │   ├── SpeedChartManager.kt  # Chart visualization
│   │   │   │   └── FileShareHelper.kt    # File sharing utilities
│   │   │   └── res/                      # Android resources
│   │   ├── test/                         # Unit tests
│   │   └── androidTest/                  # Instrumentation tests
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── gradle/wrapper/
```

## Testing

The project includes:
- Unit tests for business logic (SpeedRecorder, CsvWriter, SpeedChartManager, MainViewModel, FileShareHelper)
- Integration tests for end-to-end recording flow
- UI tests using Espresso

Run tests with:
```bash
./gradlew test
./gradlew connectedDebugAndroidTest
```

## CI/CD

GitHub Actions workflows are configured to run:
- Unit tests on every push and pull request
- Instrumentation tests on Android emulator (API 35)

## Data Storage

Speed data is saved to CSV files in the app's external files directory. CSV format:
```
timestamp,x,y,speed_mph
2024-01-01 12:00:00.000,-122.4194,37.7749,55.5
```

## License

MIT License
