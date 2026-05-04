# Project Plan

KoshurCalendar: A Kashmiri calendar app that likely includes local dates, festivals, and cultural information. Features include a dual-view calendar, festival guide, daily proverbs, and notifications. Built with Kotlin, Jetpack Compose, and MVVM.

## Project Brief

# Project Brief: KoshurCalendar

A culturally immersive Kashmiri calendar application designed to keep the community connected with their roots through local dates, festivals, and traditional insights.

## Features
1.  **Integrated Kashmiri Calendar**: A dual-view interface displaying Gregorian dates alongside Kashmiri lunar/solar dates and Hijri dates.
2.  **Festival & Holiday Guide**: A comprehensive list of Kashmiri festivals (such as Herath, Navreh, and Eid) and local public holidays with detailed cultural context.
3.  **Daily "Koshur Parman" (Proverbs)**: A daily featured Kashmiri proverb or cultural snippet on the home screen to promote language and heritage.
4.  **Cultural Event Notifications**: Automated reminders for upcoming significant local dates, festivals, and seasonal transitions.

## High-Level Tech Stack
-   **Language**: Kotlin
-   -   **UI Framework**: Jetpack Compose (Material Design 3)
-   -   **Concurrency**: Kotlin Coroutines & Flow
-   -   **Code Generation**: KSP (Kotlin Symbol Processing)
-   -   **Networking**: Retrofit & OkHttp (for fetching dynamic festival data)
-   -   **Image Loading**: Coil (for displaying cultural imagery and icons)
-   -   **Architecture**: MVVM (Model-View-ViewModel) with Clean Architecture principles

## Implementation Steps

### Task_1_DataAndLogic: Define data models for Kashmiri/Hijri dates, Festivals, and Proverbs. Implement the date conversion logic (Gregorian to Kashmiri/Hijri) and setup the data layer with Room and Repository.
- **Status:** COMPLETED
- **Updates:** Implemented data models (KashmiriDate, HijriDate, Festival, Proverb), date conversion logic in CalendarConverter, Room database with FestivalEntity and ProverbEntity, and KCalendarRepository. Verified with unit tests.
- **Acceptance Criteria:**
  - Data models (KashmiriDate, Festival, Proverb) are defined
  - Conversion logic for Kashmiri and Hijri dates is implemented and functional
  - Room database and Repository are set up for local data storage

### Task_2_CalendarAndHomeUI: Build the main Home screen featuring the Dual-View Calendar (Gregorian, Kashmiri, Hijri) and the 'Daily Koshur Parman' (Proverbs) section using Jetpack Compose and MVVM.
- **Status:** COMPLETED
- **Updates:** Implemented HomeViewModel, HomeScreen with Dual-View Calendar and Koshur Parman Card using Jetpack Compose and MVVM. Updated MainActivity and KoshurCalendarApp for dependency injection and database seeding. Verified with successful build.
- **Acceptance Criteria:**
  - Home screen displays the dual-view calendar correctly
  - Daily proverbs are fetched and displayed in a Material 3 Card
  - MVVM architecture is implemented with ViewModel providing data to Compose UI

### Task_3_FestivalsAndNotifications: Implement the Festival & Holiday Guide screen and the Cultural Event Notification system for upcoming significant dates.
- **Status:** COMPLETED
- **Updates:** Implemented Navigation system with NavHost, FestivalViewModel, FestivalScreen with search/filter, and NotificationWorker for upcoming cultural events. Updated MainActivity and Home screen to support navigation and scheduled notifications in KoshurCalendarApp. Verified with successful build.
- **Acceptance Criteria:**
  - Festival Guide screen shows a comprehensive list of Kashmiri holidays and cultural events
  - Notification system triggers alerts for upcoming festivals or seasonal transitions
  - Search or filtering functionality is available for the festival list
- **Duration:** N/A

### Task_4_PolishAndVerify: Apply final Material 3 theming (light/dark), implement full Edge-to-Edge display, and create an adaptive app icon. Perform a final run and verify all requirements.
- **Status:** IN_PROGRESS
- **Acceptance Criteria:**
  - Material 3 vibrant color scheme and theme applied
  - Adaptive app icon is created and functional
  - Full Edge-to-Edge display is implemented
  - Project builds successfully, all existing tests pass, and app does not crash
  - Final verification confirms alignment with all user requirements and stability
- **StartTime:** 2026-04-09 23:45:42 IST

