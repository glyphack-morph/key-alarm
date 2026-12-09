# Key Alarm

Android app that turns the "left behind" notification of a Chipolo POP/LOOP tag into a real,
looping alarm. Otherwise it stays quiet: no permanent notification, and one notice only when it
stops being able to protect you.

## How it works

- A notification listener watches the Chipolo app and Google Find Hub. When either shows its
  out-of-range or left-behind alert, the app plays the alarm sound on the alarm stream at full
  volume, vibrates, and shows a full-screen alarm when the phone is locked. Silent mode does not
  mute it. One touch acknowledges it: "Got it" on the notification, a tap on the notification
  itself (also on Samsung's small pop-ups, which hide buttons), swiping it away, or "Got it" on
  the full-screen alarm.
- There is no permanent notification. The app only shows something when the keys alarm rings,
  or once when protection stops: if Bluetooth, Location or notification access is switched off
  and cannot be repaired within a minute (Bluetooth is switched back on automatically), one
  notification appears. It is never repeated for the same problem and disappears once fixed.
  It can be turned off in Settings.
- The watchdog runs inside the notification listener (which Android keeps running) and a
  15 minute background job as a safety net.
- "Pause" (1 hour, 8 hours, or until resumed) silences everything on purpose.

The app cannot see the tag itself. It depends on the Chipolo app or Find Hub raising the alert.

## Screens

Home (status, pause, last alarm), Alerts (learned triggers and recent tracker notifications),
Settings (warnings, alarm sound, vibration, tests) and Setup (the checklist). Built with Jetpack
Compose and Material 3 in a mint green and light blue palette (`ui/Theme.kt`).

## Build

Every pull request runs `.github/workflows/build.yml` as a check (build only; the APK is attached
to the run). Every push to `main` builds a signed APK and publishes it as a GitHub release, so
merging a pull request makes a new version. Nothing needs to be installed locally.

Latest APK: https://github.com/glyphack-morph/key-alarm/releases/latest/download/key-alarm.apk

The signing key lives in the repository secrets `KEYSTORE_B64` and `KEYSTORE_PASSWORD`, with a
backup in `.signing/` on the machine that created the project (not in git). Keep it: an APK
signed with another key cannot be installed over the existing app.

`targetSdk` is 32 on purpose, see the comment in `app/build.gradle.kts`.

## Install on the phone (Samsung, One UI)

1. Download `key-alarm.apk` from the latest release and install it. Allow installing from the
   browser when asked. If Play Protect warns that the app was built for an older Android
   version, choose "Install anyway".
2. Settings > Apps > Key Alarm > three dots, top right > "Allow restricted settings". Without
   this, Android refuses to give a sideloaded app notification access.
3. Open Key Alarm, tap "Continue setup" and tap every "Fix" button until the checklist is done.
4. Settings > Apps > Key Alarm > Battery > Unrestricted. Do the same for the Chipolo app and
   Find Hub.
5. Settings > Battery > Background usage limits: make sure Key Alarm, Chipolo and Find Hub are
   not in "Sleeping apps" or "Deep sleeping apps", and add all three to "Never auto sleeping
   apps".
6. In the Chipolo app turn on Out of Range Alerts for the tag. In Find Hub open the tag, tap
   the gear and turn on "Notify when left behind".
7. In Key Alarm run "Test the whole chain" (Settings). Then do one real test: walk away from the
   keys, wait for the alarm or the plain notification, and on the Alerts tab tap "Use as trigger"
   on the alert that appeared.

## Files

- `GuardListener.kt`: reads notifications, decides what is a left-behind alert.
- `Watchdog.kt`: notices when protection stops, repairs it or shows the one-time notice.
- `Health.kt`: the checks and the self repair.
- `AlarmPlayer.kt`: sound, vibration, alarm notification, notification channels.
- `MainActivity.kt`, `AlarmActivity.kt`: the two activities.
- `ui/`: the Compose screens, theme and icons.
