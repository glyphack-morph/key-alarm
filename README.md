# Key Alarm

Android app that turns the "left behind" notification of a Chipolo POP/LOOP tag into a real,
looping alarm. Otherwise it stays quiet: no permanent notification, and one notice only when it
stops being able to protect you.

## How it works

- A notification listener watches the Chipolo app and Google Find Hub. When either shows its
  out-of-range or left-behind alert, the app plays the alarm sound on the alarm stream at full
  volume, vibrates, and shows a full-screen alarm when the phone is locked. Silent mode does not
  mute it. One touch stops it: "Stop" on the notification, a tap on the notification itself
  (also on Samsung's small pop-ups, which hide buttons), swiping it away, or the big "Stop" on
  the full-screen alarm.
- There is no permanent notification. The app only shows something when the keys alarm rings,
  or once when it stops working: if Bluetooth, Location or notification access is switched off
  and cannot be repaired within a minute (Bluetooth is switched back on automatically), one
  notification appears. It is never repeated for the same problem and disappears once fixed.
  It can be turned off in Settings.
- The watchdog runs inside the notification listener (which Android keeps running) and a
  15 minute background job as a safety net.
- "Pause" (1 hour, 8 hours, or until resumed) silences everything on purpose.

The app cannot see the tag itself. It depends on the Chipolo app or Find Hub raising the alert.

## Screens

There are no tabs. Home is the state: one colour, one ring, one headline (on, paused, not
working, or set up) and one button, which pauses, turns it back on, or opens the fix. Three pages
sit behind it:

- Setup: four steps in the order you do them, one open at a time (turn four switches on, set up
  the tracker app, keep it awake, try it).
- Tracker message: shows the messages of the tracker apps, one per kind, and asks which one said
  the keys were left behind. "Ring for this" makes that kind of message always ring, whatever
  its wording.
- Settings: sound, vibration, the one warning, and the way to the other pages.

Pause, the two tests and "How it works" are bottom sheets. The alarm is a screen of its own with
one large "Stop". Built with Jetpack Compose and Material 3, in mint green and light blue, with
coral only for what is really wrong. It follows the phone's dark mode. All colours and text
sizes are in `ui/Theme.kt`.

The words are kept strict: "alarm" is what Key Alarm does, "message" is the notification of
Chipolo or Find Hub, "switch" is one of the four phone settings it needs.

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
3. Open Key Alarm, tap "Start setup" and follow the four steps. Steps 4 to 7 below are the same
   steps, in more words.
4. Settings > Apps > Key Alarm > Battery > Unrestricted. Do the same for the Chipolo app and
   Find Hub.
5. Settings > Battery > Background usage limits: make sure Key Alarm, Chipolo and Find Hub are
   not in "Sleeping apps" or "Deep sleeping apps", and add all three to "Never auto sleeping
   apps".
6. In the Chipolo app turn on Out of Range Alerts for the tag. In Find Hub open the tag, tap
   the gear and turn on "Notify when left behind".
7. In Key Alarm run the lock screen test (Setup, "Try it"). Then do one real test: walk away
   from the keys, wait for the alarm or the plain notification, and on the Tracker message page
   tap "Ring for this" on the message that appeared.

## Files

- `GuardListener.kt`: reads notifications, decides what is a left-behind message.
- `Watchdog.kt`: notices when the app stops working, repairs it or shows the one-time notice.
- `Health.kt`: the switches the app needs, their texts, and the self repair.
- `AlarmPlayer.kt`: sound, vibration, alarm notification, notification channels.
- `MainActivity.kt`, `AlarmActivity.kt`: the two activities.
- `ui/`: the Compose screens (`HomeScreen`, `SetupScreen`, `MessageScreen`, `SettingsScreen`,
  `AlarmScreen`, `Sheets`), the navigation (`App`), shared parts (`Components`), theme and icons.
