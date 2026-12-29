# My Workout

An Android app for a three-day, upper-body workout plan (about 40 minutes per session), built for dumbbells that convert to a barbell.

## Plan

| Tab | Focus |
|---|---|
| 0.33 | Push: chest, shoulders, triceps |
| 0.66 | Pull: back, rear shoulders, biceps |
| 0.99 | Full upper body |

## Features

- Set counter and daily progress bar
- Progress screen: weekly sessions, total sets and recent history
- "Last time" note on each exercise
- Warm-up with a video button for each step; no bench needed
- Collapsible warm-up and exercise cards
- Rest timer (tap to skip) that keeps the screen on
- Weight and rep buttons with a log of each set and undo
- Overload hints, personal records and simple charts
- Superset flow that jumps to the paired exercise
- Backup and restore to a JSON file
- **▶ Video** button that opens a YouTube search for proper form
- Menu with training tips, share and reset
- Light and dark mode

## Requirements

- Android Studio with Android Gradle Plugin 9.5.3
- Android SDK 37
- A phone or emulator running Android 13 (API 33) or newer

## Run

1. Open the `WORKOUT` folder in Android Studio.
2. Click **Sync Now** if prompted.
3. Select a device and press **Run**.

## Project structure

All paths are under `app/src/main/`.

| File | Purpose |
|---|---|
| `java/com/evu/workout/MainActivity.kt` | Screen logic and timer |
| `java/com/evu/workout/Workout.kt` | Exercises, sets, reps and rest times |
| `res/layout/activity_main.xml` | Main screen |
| `res/layout/item_exercise.xml` | Exercise card |
| `res/drawable/` | Card background and app icon |
| `res/values/`, `res/values-night/` | Colours and theme |

## Customise

Edit `Workout.kt` to change the plan. Saved notes and set counts are linked to exercise names, so renaming an exercise starts it fresh.

## Safety

Warm up first and stop a set when your form breaks down. Without a spotter, keep 1 rep in reserve on barbell presses.

## Data

Your notes and set counts are stored by the app on your device. Set counts start fresh each day.