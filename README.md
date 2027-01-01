<div align="center">
  <h1>AI To-Do List (`My-First-App`)</h1>
  <p><strong>A clean, offline-first Android task planner built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and smart local scheduling.</strong></p>

  <p>
    <a href="https://github.com/priyanshusingh9247/My-First-App/actions/workflows/ci.yml"><img src="https://github.com/priyanshusingh9247/My-First-App/actions/workflows/ci.yml/badge.svg" alt="CI" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" /></a>
    <img src="https://img.shields.io/badge/Android-SDK%2024--36-3DDC84?logo=android&logoColor=white" alt="Android SDK 24-36" />
    <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Compose-Material%203-4285F4" alt="Jetpack Compose" />
  </p>

  <p>
    <a href="#features">Features</a> •
    <a href="#architecture">Architecture</a> •
    <a href="#getting-started">Getting Started</a> •
    <a href="#configuration">Configuration</a>
  </p>
</div>

---

## Features

- **Tasks (`TasksScreen`)**: Quick natural-keyword entry (e.g., `"Submit report tomorrow high 45m"`), priority/duration validation (`5–480m`), subtasks, filtering, search, and undo support.
- **Interactive Calendar (`CalendarScreen`)**: Month navigation and day-by-day task scheduling.
- **Notes (`NotesScreen`)**: Pin/unpin notes, search ideas, and turn bullet lines into tasks with one tap.
- **Smart Day Planner (`PlannerScreen` & `SmartPlannerEngine`)**: Auto-plan daily schedules, reschedule overdue tasks to today, clear completed items, and toggle dark/light theme.
- **Offline-First Local Storage**: Tasks and notes persist locally via **Room** (`AppDatabase`, `TaskDao`, `NoteDao`); preferences persist via **DataStore**.
- **Typography & Theme**: Custom `Plus Jakarta Sans` and `Space Grotesk` fonts with Material 3 light/dark themes.

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Language & Build** | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.5`, `minSdk 24` / `targetSdk 36` |
| **UI** | Jetpack Compose, Material 3, Navigation Compose, Material Icons Extended |
| **Persistence** | Room `2.7.0`, DataStore Preferences `1.1.7` |
| **Tests** | JUnit 4, Robolectric `4.16.1`, Coroutines Test, Espresso |

## Architecture

```text
My-First-App/
├── app/src/main/java/com/example/
│   ├── MainActivity.kt
│   ├── data/
│   │   ├── local/            # AppDatabase, Entities, NoteDao, TaskDao
│   │   ├── preferences/      # UserPreferencesRepository (DataStore)
│   │   └── repository/       # TodoRepository
│   ├── domain/               # CalendarDate, Models, SmartPlannerEngine
│   └── ui/
│       ├── AiTodoApp.kt
│       ├── components/       # CommonComponents, NoteEditorSheet, TaskEditorSheet
│       ├── screens/          # Tasks, Calendar, Notes, Planner
│       ├── theme/            # Color, Theme, Type
│       └── viewmodel/        # AppViewModel
├── app/src/test/             # JUnit & Robolectric tests
├── app/src/androidTest/      # Instrumented test
├── gradle/libs.versions.toml # Version catalog
└── .env.example              # Secrets Gradle Plugin template
```

## Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/priyanshusingh9247/My-First-App.git
   cd My-First-App
   ```
2. Open the project in **Android Studio** (syncs Gradle automatically via `gradle/libs.versions.toml` and `gradle-wrapper.properties`).
3. *(Optional)* Copy `.env.example` to `.env` (gitignored) if configuring a `GEMINI_API_KEY` for optional Secrets Gradle Plugin builds.
4. Build and run on an emulator or Android device (`API 24+`).

## Configuration & Security

- **Secrets Gradle Plugin** reads optional keys from `.env` (never committed) with `.env.example` as defaults.
- Release signing reads `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` from environment variables.
- Never commit `.env`, `local.properties`, `*.jks`, `*.keystore`, or `google-services.json`.

## Community & License

- [CONTRIBUTING.md](CONTRIBUTING.md) • [SECURITY.md](SECURITY.md) • [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)
- Released under the [MIT License](LICENSE) — Copyright © 2027 Priyanshu Kumar Singh.
