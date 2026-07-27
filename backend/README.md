# Fitness Tracker – PHP/MySQL Backend

This is the server-side half of the app: a MySQL database plus a small PHP REST
API. The Android app is offline-first (Room is its real source of truth), so
the app works fully without this running — but you need this deployed for the
"user data securely stored on a MySQL Server Database via a PHP-based web
service" requirement, and to demo cross-device sync.

## 1. Install a local server stack

Easiest option: [XAMPP](https://www.apachefriends.org/) (Windows/Mac/Linux) or
MAMP (Mac). Both bundle Apache + MySQL + PHP.

## 2. Import the database

1. Start Apache and MySQL from the XAMPP control panel.
2. Open `http://localhost/phpmyadmin`.
3. Click **Import**, choose `sql/schema.sql`, and run it.
   This creates the `fitness_tracker_db` database with `users`, `workouts`,
   and `goals` tables.

## 3. Deploy the API scripts

Copy the entire `api/` folder into your server's web root as
`fitness_tracker_api`:

- XAMPP on Windows: `C:\xampp\htdocs\fitness_tracker_api\`
- XAMPP on Mac/Linux: `/Applications/XAMPP/htdocs/fitness_tracker_api/`
  (or `/opt/lampp/htdocs/...`)

Check `api/db_connect.php` — the default credentials (`root` / no password)
match a fresh XAMPP install. Change `DB_USER`/`DB_PASS` if yours differs.

Test it's alive by visiting:
`http://localhost/fitness_tracker_api/get_workouts.php`
(you should get a JSON `Unauthorized` response, not a blank page or PHP error —
that confirms PHP + MySQL are talking to each other correctly).

## 4. Point the Android app at your server

The app is configured to call `http://10.0.2.2/fitness_tracker_api/` —
`10.0.2.2` is the special address the **Android emulator** uses to reach your
computer's `localhost`. This is set in:

`app/src/main/java/com/example/fitnesstracker/data/remote/RetrofitClient.kt`

- **Testing on the emulator**: no changes needed.
- **Testing on a physical device**: replace `10.0.2.2` with your computer's
  actual local network IP (e.g. `192.168.1.42`), and make sure your phone is
  on the same Wi-Fi network as your computer.

## API endpoints

| Endpoint                | Method | Purpose                                            |
|-------------------------|--------|-----------------------------------------------------|
| `register.php`          | POST   | Create a user, returns an auth token                |
| `login.php`             | POST   | Verify credentials, returns a fresh token           |
| `get_workouts.php`      | GET    | List all workouts for a user (auth req'd)           |
| `add_workout.php`       | POST   | Insert/update a workout (auth req'd)                |
| `delete_workout.php`    | POST   | Delete a workout (auth req'd)                       |
| `update_profile.php`    | POST   | Update username/weight/height, optionally password (auth req'd) |
| `delete_account.php`    | POST   | Delete the account and its data (auth req'd)        |
| `forgot_password.php`   | POST   | Email a password-reset code                         |
| `reset_password.php`    | POST   | Reset password using that code                      |
| `leaderboard.php`       | GET    | Top users by workout count in the last N days, plus your own rank (auth req'd) |

Auth is a simple bearer token stored in `users.auth_token` and sent back as
the `Authorization` header — enough to demonstrate secure, authenticated
access to the MySQL data for this assignment without pulling in a full
JWT/OAuth library.
