# Flow - AI Voice Typing with Floating Overlay

[![Build Status](https://github.com/yourusername/flow/actions/workflows/android-build.yml/badge.svg)](https://github.com/yourusername/flow/actions/workflows/android-build.yml)
[![Platform](https://img.shields.io/badge/platform-Android-green.svg)](https://developer.android.com/)
[![API](https://img.shields.io/badge/API-26%2B-brightgreen.svg)](https://android-arsenal.com/api?level=26)

Flow is an Android app that provides AI-powered voice typing with a floating overlay button. It uses speech recognition and Cerebras AI to format your spoken text with proper punctuation and grammar, then inserts it at your cursor position in any app.

## Features

- 🎤 **Floating Microphone Button** - Appears over any app, draggable and always accessible
- 🧠 **AI Text Formatting** - Uses Cerebras API to add punctuation and fix grammar
- ⌨️ **Smart Text Insertion** - Accessibility service inserts text at cursor position
- 📊 **Daily Quota Tracking** - 1000 API calls per day with visual indicator
- 🌐 **Offline Mode** - Falls back to raw text when offline
- 🔒 **Secure API Key Storage** - Android Keystore encryption

## Architecture

```
┌─────────────────────────────────────────────────┐
│              Flow App Architecture              │
├─────────────────────────────────────────────────┤
│                                                 │
│  ┌─────────────┐    ┌─────────────────────┐    │
│  │  Floating   │───▶│  Speech Recognizer  │    │
│  │  Overlay    │    │  (Android API)      │    │
│  │  Service    │    └─────────────────────┘    │
│  │             │              │                │
│  │  - Mic UI   │              ▼                │
│  │  - Drag     │    ┌─────────────────────┐    │
│  │  - States   │    │  Cerebras AI API    │    │
│  └─────────────┘    │  (Text Formatting)  │    │
│         │           └─────────────────────┘    │
│         │                        │             │
│         ▼                        ▼             │
│  ┌─────────────────────────────────────┐      │
│  │   Accessibility Service             │      │
│  │   - Insert text at cursor           │      │
│  │   - Switch keyboards                │      │
│  └─────────────────────────────────────┘      │
│                                                 │
└─────────────────────────────────────────────────┘
```

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Language | Kotlin |
| Min SDK | API 26 (Android 8.0) |
| Target SDK | API 34 |
| Speech Recognition | Android SpeechRecognizer API |
| AI API | Cerebras REST API |
| Overlay | SYSTEM_ALERT_WINDOW permission |
| Text Insertion | AccessibilityService |
| Secure Storage | AndroidX Security (Keystore) |
| Networking | Retrofit + OkHttp |
| Build System | Gradle 8.2 (Kotlin DSL) |
| CI/CD | GitHub Actions |

## Setup

### Prerequisites

- Android Studio Hedgehog or newer
- JDK 17
- Android SDK 34
- Cerebras API key (get from https://cloud.cerebras.ai/)

### Installation

1. Clone the repository:
```bash
git clone https://github.com/yourusername/flow.git
cd flow
```

2. Build the project:
```bash
./gradlew assembleDebug
```

3. Install on device:
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Configuration

1. **Open the app** and tap "Settings"
2. **Enter your Cerebras API key** in the settings screen
3. **Enable Accessibility Service** when prompted
4. **Grant Overlay Permission** for floating button

## Usage

1. **Start the floating button** from the main screen
2. **Tap the mic button** to start listening
3. **Speak your text** (e.g., "hey how are you doing today")
4. **Wait for AI formatting** (e.g., "Hey, how are you doing today?")
5. **Confirm insertion** or cancel to retry
6. **Text appears at cursor** in your active app

### UI States

| State | Appearance | Action |
|-------|------------|--------|
| Idle | Gray mic | Tap to start listening |
| Listening | Blue pulsing | Tap to cancel |
| Processing | Yellow spinner | Wait for AI |
| Ready | Green check | Confirm or cancel text |

## Permissions

The app requires the following permissions:

```xml
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MICROPHONE" />
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.VIBRATE" />
```

## GitHub Actions CI/CD

The project includes automated builds via GitHub Actions:

- **Triggers**: Push to main/develop, PRs, manual dispatch
- **Outputs**: Debug APK artifact (30-day retention)
- **Error Reporting**: Full stacktrace logs on failure
- **Caching**: Gradle dependencies cached for faster builds

### Manual Build Trigger

1. Go to **Actions** tab
2. Select **Android APK Build**
3. Click **Run workflow**
4. Download APK from artifacts

### Troubleshooting Build Errors

If the build fails:

1. Check the **build-logs** artifact
2. Look for specific error messages
3. Verify `gradle-wrapper.properties` version
4. Clear Gradle cache: `./gradlew clean --no-build-cache`

## Project Structure

```
flow/
├── app/
│   ├── src/main/
│   │   ├── java/com/flow/voice/
│   │   │   ├── ui/              # Activities
│   │   │   ├── service/         # Overlay & Accessibility services
│   │   │   ├── data/            # API models and repository
│   │   │   └── util/            # Utilities (Keystore, Quota, Network)
│   │   ├── res/                 # Resources
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── .github/workflows/
│   └── android-build.yml        # CI/CD pipeline
└── build.gradle.kts
```

## Known Limitations

1. **Battery Usage**: Floating overlay + accessibility service consumes more battery
2. **Secure Fields**: Text insertion disabled in password/banking fields
3. **Speech Recognition Quality**: Varies by device manufacturer
4. **API Rate Limits**: 1000 calls/day resets at midnight local time

## Roadmap

- [ ] Custom wake word ("Hey Flow")
- [ ] Multiple language support
- [ ] Text history and favorites
- [ ] Custom formatting prompts
- [ ] Widget for home screen
- [ ] Dark mode theme

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'feat: add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## Support

For issues and feature requests, please create an issue in the GitHub repository.

---

**Built with ❤️ using Kotlin and Cerebras AI**
