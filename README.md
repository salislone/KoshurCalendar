# Koshur Calendar 2026 (J&K Dual Calendar)

**Koshur Calendar** is a flagship Android application developed by **SA softs**, specifically tailored for the Jammu & Kashmir community. It provides a highly accurate, dual-view calendar integrating Gregorian, Hijri, and the traditional Kashmiri Saptarishi calendar systems.

## 🌟 Key Features

### 📅 Advanced Multi-Calendar Grid
- **Main Interface**: Opens directly to the interactive calendar for instant access.
- **Triple Date Display**: Each calendar cell displays the Gregorian date (Large), Hijri date (H:), and Kashmiri date (K:) for maximum utility.
- **Dynamic Headers**: Features seasonal Kashmiri photography that changes automatically according to the current month.
- **Swipe Navigation**: Fluid touch gestures for navigating between months.

### 🏮 Official J&K Holidays
- **Hardcoded Database**: Full integration of J&K Government holidays for 2026 (Annexure A & B).
- **Intelligent Tracking**: Fixed dates (Republic Day, etc.) and lunar-based dates (Eid, Shab-i-Miraj) are all automatically computed.
- **Visual Indicators**: Public holidays are marked in **Bright Red**, while Restricted holidays are in **Lite Red**.
- **Interactive Info**: Tapping a holiday date provides detailed information about its cultural and administrative significance.

### 🌙 High-Precision Hijri Engine
- **Correction-First**: Ramadan 1447 is fixed to 30 days, and Shawwal starts on March 21, 2026, as per regional requirements.
- **Remote Overrides**: Live updates for moon sightings via GitHub ensure the calendar is always accurate without needing an app update.
- **Landing URL**: Fetches live config from `https://raw.githubusercontent.com/salone1/JKCalendarApp/refs/heads/main/config.json`.

### 🖋️ Heritage & Language
- **Daily Koshur Parman**: A daily featured Kashmiri proverb on the home screen with translation and transliteration.
- **Branding**: Proudly developed by **SA softs**, appearing across all app interfaces.

### 🔄 Modern Sync & Offline Support
- **Success Feedback**: Visual confirmation ("Sync Successful!") after manual updates.
- **Offline Reliability**: 100% functional without internet (holidays, engine, proverbs).
- **Data Persistence**: Uses Room and Jetpack DataStore for high-performance caching.

---

## 🛠️ Tech Stack
- **Language**: Kotlin 2.1.10
- **Min Android**: API 28 (Android 9.0 Pie)
- **UI**: Jetpack Compose (Material 3)
- **Architecture**: Clean MVVM + Repository
- **Database**: Room Persistence Library
- **Networking**: Retrofit + Moshi

---

## 🚀 Deployment Instructions

### Assets Preparation
1. **App Icon**: Ensure `ic_launcher_foreground.xml` contains the Chinar leaf path provided.
2. **Donation QR**: Place `qr_code.png` in `app/src/main/res/drawable/`.
3. **Monthly Photos**: Add `month_1.jpg` through `month_12.jpg` in the same `drawable` folder.

### Build Steps
1. Sync Gradle files in Android Studio.
2. Ensure Compile SDK is 36 and Min SDK is 28.
3. Deploy to a physical device or emulator running Android 9.0+.

---

## 🤝 Community & Support
- **Developer**: SA softs
- **Donations**: Supports direct UPI payments via the integrated link.
- **Link**: `upi://pay?pa=salisaminlone@upi&pn=Salis%20Amin%20Lone...`

*Empowering the Kashmiri community through technology.*
