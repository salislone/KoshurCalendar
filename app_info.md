# Koshur Calendar 2026-2027

Koshur Calendar is a comprehensive mobile application designed for the community of Jammu & Kashmir. It provides a detailed, triple-view calendar that integrates Gregorian, Hijri, and the traditional Kashmiri Saptarishi calendar systems.

## 🚀 Key Features

### 📅 Triple-Calendar System
- **Integrated View**: Displays Gregorian, Hijri, and Kashmiri dates in a single, easy-to-read grid.
- **Accuracy**: Features high-precision date math for all three calendar systems.
- **Lunar Tracking**: Dynamic Hijri engine that accounts for moon sightings with remote override capabilities.

### 🏔️ Cultural Experience
- **Seasonal Headers**: Automatically changing headers with beautiful Kashmiri landscapes matching the current season.
- **Heritage Indicators**: Important Kashmiri cultural and religious festivals are integrated and highlighted.
- **Kashmiri Labels**: Accurate representation of the Kashmiri solar calendar (Saptarishi).

### 🏛️ J&K Official Holidays
- **Comprehensive Database**: Includes all official J&K government holidays (Annexure A, B, C, and D).
- **Interactive Details**: Tap on any date to see the holiday details and their cultural significance.
- **Visual Distinction**: Clear color coding for public and restricted holidays.

### ⚡ Performance & Stability
- **O(1) Direct Math**: Instantaneous date calculations without iterative loops.
- **Month Caching**: Super-fast navigation between months using an intelligent caching system.
- **Offline First**: Works perfectly without an internet connection.
- **Crash-Proof Design**: Robust error handling ensuring the app never exits during complex date transitions.

## 🛠️ Technical Specifications
- **Framework**: Jetpack Compose (Modern Android UI)
- **Language**: Kotlin 2.1
- **Architecture**: MVVM (Model-View-ViewModel) for clean data flow.
- **Caching**: Room Database & Jetpack DataStore.
- **Minimum SDK**: Android 9.0 (API 28)

## 🎨 UI Refinements
- **Compact View**: Optimized date cell height (62dp) and medium-sized seasonal headers (155dp) for maximum data visibility.
- **Smooth Transitions**: Fluid month-swiping animations using `AnimatedContent`.
- **Glassmorphism**: Modern, translucent labels for calendar tags (K for Kashmiri, H for Hijri).

---
Developed by **SANA Softs**
*Empowering Heritage through Technology*
