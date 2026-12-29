# Koshur Calendar 2026-2027 (J&K Dual Calendar)

**Koshur Calendar** is a high-performance Android application developed by **SANA Softs**, specifically tailored for the Jammu & Kashmir community. It provides a highly accurate, triple-view calendar integrating Gregorian, Hijri, and the traditional Kashmiri Saptarishi calendar systems.

## 🌟 Key Features

### 📅 Advanced Multi-Calendar Grid
- **Instant Swipe Navigation**: Navigating between months is instantaneous thanks to a background pre-calculation and caching engine.
- **Triple Date Display**: Each calendar cell displays the Gregorian date (Large), Hijri date (H), and Kashmiri date (K) for maximum utility.
- **Dynamic Headers**: Features seasonal Kashmiri landscapes that change automatically.
- **Compact UI**: Optimized cell heights (56dp) and headers (140dp) ensure all important information fits on one screen.

### 🏮 Official J&K Holidays
- **Hardcoded Database**: Full integration of J&K Government holidays (Annexure A, B, C, and D).
- **Intelligent Tracking**: Lunar-based dates (Eid, Shab-i-Miraj) are computed with high precision.
- **Visual Indicators**: Public holidays are marked in **Bright Red**, with details available on tap.

### 🌙 High-Precision Hijri Engine
- **O(1) Math Logic**: All Hijri and Kashmiri dates are calculated using direct mathematical formulas, ensuring no lag even when jumping years.
- **Regional Correction**: Includes region-specific overrides for Hijri months like Ramadan and Shawwal.
- **Live Sync**: Moon sighting updates are fetched automatically from a remote GitHub configuration.

### 🔄 Modern Architecture
- **Tech Stack**: Kotlin 2.1, Jetpack Compose (Material 3), Room, and Coroutines.
- **Crash-Proof Design**: Robust error handling prevents the app from exiting during complex date transitions or resource failures.
- **Memory Efficient**: Optimized image pipeline using RGB_565 configuration to support a wide range of physical devices.

---

## 🛠️ Tech Stack
- **Framework**: Jetpack Compose (Modern Declarative UI)
- **Min Android**: API 28 (Android 9.0 Pie)
- **Architecture**: MVVM + Repository Pattern
- **Performance**: month-level caching for O(1) navigation speed.

---

## 🚀 Deployment & Installation

### Build Steps
1. Sync Gradle files in Android Studio.
2. Build the **Release APK** via `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
3. Locate the APK at `app/build/outputs/apk/release/app-release.apk`.

### Requirements
- Android 9.0 or higher.
- 50MB free storage.

---

## 🤝 Community & Support
- **Developer**: SANA Softs
- **Contact**: Through the integrated "Report Issue" section in the app.

*Empowering the Kashmiri community through technology.*
