# Key Alarm

Android app that turns the "left behind" notification of a Chipolo POP/LOOP tag into a real,
looping alarm, and that complains loudly when it is not able to protect you.

## How it works

- A notification listener watches the Chipolo app and Google Find Hub. When either shows its
  out-of-range or left-behind alert, the app plays the alarm sound on the alarm stream at full
  volume, vibrates, and shows a full-screen stop button. Silent mode does not mute it.
- A permanent foreground service checks Bluetooth, Location and notification access. If one is
  switched off it tries to repair it (Bluetooth is switched back on), and if it is still broken
  after 20 seconds it sounds a 30 second warning, repeated every 15 minutes until fixed.
- "Disable" (1 hour, 8 hours, or until re-armed) silences everything on purpose. The status
  notification always shows ARMED, DISABLED or NOT PROTECTED.

The app cannot see the tag itself. It depends on the Chipolo app or Find Hub raising the alert.

## Build

Every push to `main` runs `.github/workflows/build.yml`, which builds a signed APK and
publishes it as a GitHub release. Nothing needs to be installed locally.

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
3. Open Key Alarm and tap every "Fix" button until the checklist is all OK.
4. Settings > Apps > Key Alarm > Battery > Unrestricted. Do the same for the Chipolo app and
   Find Hub.
5. Settings > Battery > Background usage limits: make sure Key Alarm, Chipolo and Find Hub are
   not in "Sleeping apps" or "Deep sleeping apps", and add all three to "Never auto sleeping
   apps".
6. In the Chipolo app turn on Out of Range Alerts for the tag. In Find Hub open the tag, tap
   the gear and turn on "Notify when left behind".
7. In Key Alarm run "Test the full chain". Then do one real test: walk away from the keys, wait
   for the alarm or the plain notification, and on the Learn section tap "Use as trigger" on
   the alert that appeared.

## Files

- `GuardListener.kt`: reads notifications, decides what is a left-behind alert.
- `GuardService.kt`: watchdog, status notification, warning logic.
- `AlarmPlayer.kt`: sound, vibration, alarm notification.
- `Health.kt`: the checks and the self repair.
- `MainActivity.kt`, `AlarmActivity.kt`: the two screens.
