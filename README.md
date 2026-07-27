# Fitness Tracker – Android App

A fitness tracking app built in Kotlin for Android Studio: log runs, rides and
lifts, see stats/analytics, set goals, and sync everything to a MySQL database
through a PHP REST API.

## Opening the project

1. Android Studio (Hedgehog/2023.1+ recommended) → **Open** → select the
   `FitnessTracker` folder.
2. Let Gradle sync (first sync downloads dependencies - needs internet).
   If Android Studio asks to create a Gradle wrapper, accept - the project
   doesn't ship a wrapper jar since it can't be generated in this environment.
3. Run on an emulator (API 26+ recommended so you get proper location
   permission prompts) or a physical device.

The app works immediately with **no backend running** - it's offline-first,
storing everything in a local Room database. To get MySQL sync working too,
see `backend/README.md`.

## Project structure

```
app/src/main/java/com/example/fitnesstracker/
├── model/          Domain classes: WorkoutActivity hierarchy, User, Goal
├── data/local/      Room database, entities, DAOs, mappers
├── data/remote/     Retrofit API + DTOs for the PHP backend
├── data/repository/ Offline-first repositories tying local+remote together
├── ui/              Activities + adapters, one package per screen
├── viewmodel/       ViewModels backing each screen
└── util/            Location, notifications, sessions, password hashing

backend/
├── sql/schema.sql   MySQL schema (users, workouts, goals)
├── api/*.php        REST endpoints (register/login/get/add/delete workout)
└── README.md        Deployment steps (XAMPP/MAMP)
```

## Where each assignment task lives

- **Task 1(a) offline access / notifications**: `data/repository/WorkoutRepository.kt`
  (offline-first sync logic), `util/ReminderReceiver.kt` + `AlarmScheduler.kt`
  (push notifications).
- **Task 4(b) UI components**: `ui/dashboard/` (RecyclerView + FAB),
  `util/LocationHelper.kt` + `ui/logworkout/LogWorkoutActivity.kt` (Geolocation).
- **Task 4(c) database**: `backend/sql/schema.sql` (MySQL) + `data/local/` (Room
  cache) + `backend/api/` (PHP web service).
- **Task 5 OOP/inheritance**: `model/WorkoutActivity.kt` (abstract base),
  `model/CardioActivity.kt` (abstract, extends WorkoutActivity),
  `model/RunningActivity.kt` / `CyclingActivity.kt` (extend CardioActivity),
  `model/WeightliftingActivity.kt` (extends WorkoutActivity directly).

## Known simplifications (worth mentioning honestly in your report)

- Calorie calculations use a fixed 70kg placeholder in a couple of screens
  (`DashboardActivity`, `StatsViewModel`) instead of the logged-in user's
  actual stored weight - marked with `TODO` comments where a small
  `UserViewModel` would wire the real value through.
- The bearer-token auth on the PHP side is intentionally simple (no
  expiry/refresh) - enough to demonstrate secure, authenticated MySQL access
  for this assignment, not production-grade auth.
- `SWIMMING`, `YOGA`, `WALKING` are defined as `ActivityType` values but don't
  have a concrete class yet - they're there as a ready-made extension point if
  you want to add another activity type for the higher-marks extension task.
