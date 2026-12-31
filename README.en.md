# TV Reminder

[Tiếng Việt](README.md) | **English**

A Google TV app that helps children watch TV in moderation. It counts TV and YouTube time, reminds them to take a break twice, and the third time locks the TV until they have rested long enough or a parent enters a PIN.

| Break reminder | TV locked | Parent page |
|---|---|---|
| ![First break reminder](plans/261230-1817-tv-reminder/visuals/man-hinh/en/reminder.png) | ![Lock screen with a countdown](plans/261230-1817-tv-reminder/visuals/man-hinh/en/lock.png) | ![Home page with the settings](plans/261230-1817-tv-reminder/visuals/man-hinh/en/home.png) |

## How it works

| | Reminder 1 | Reminder 2 | Lock |
|---|---|---|---|
| YouTube | minute 30 | minute 35 | minute 40 |
| All TV, including YouTube | minute 60 | minute 65 | minute 70 |

- A small notice appears in the corner when 5 minutes are left.
- The first two reminders can be skipped after 10 seconds. The lock cannot be skipped, and it locks the whole TV, not just YouTube.
- After 30 minutes of rest in a row, counting starts again from zero. TV off, screensaver, reminder screen and lock screen all count as rest.
- Turning the TV off and on, or pulling the plug, neither erases the time already watched nor opens the lock.

You can change these times in the app, except the 5-minute notice and the 10-second wait.

## Read this before installing

- **Tested on:** a TCL Smart TV Pro and the Google TV emulator, both running Android 14. Other brands have not been tested. HDMI and external speakers have not been tested on a real TV.
- **The app has a lot of power over the TV:** it covers the screen, blocks keys and prevents itself from being uninstalled. See [Permissions and privacy](#permissions-and-privacy).
- **Keep the computer you install from.** If you forget the PIN, you need that same computer to get back in. If you lose both, you may have to factory reset the TV.
- **It cannot stop every workaround.** See [What it cannot block](#what-it-cannot-block).

## Install

There is no prebuilt APK yet, so you build it from source.

### 1. Prepare the computer

- macOS. Linux may work but has not been tested, and there you must type the TV's `IP:port` because `auto` only works on macOS.
- JDK 17.
- The Android SDK with API 36 and `adb`. The easiest way is to install [Android Studio](https://developer.android.com/studio) and open this project once; it offers to download whatever is missing.

If you do not use Android Studio, tell Gradle where the SDK is. On macOS, for example:

```bash
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
```

### 2. Turn on debugging on the TV

The TV and the computer must be on the same Wi-Fi network. Menu names vary a little between brands.

1. Open Settings → System → About and press OK 7 times on the Android TV build number to enable Developer options.
2. Go back to System → Developer options and turn on Wireless debugging.
3. Inside it, choose "Pair device with pairing code". The TV shows a code and an `IP:port`.
4. On the computer, run this and type the code:

   ```bash
   adb pair <pairing IP:port>
   ```

The pairing port is different from the connection port shown on the Wireless debugging page. Each computer only needs to be paired once.

### 3. Build and install

```bash
./gradlew assembleRelease
scripts/setup-tv.sh auto
```

`auto` finds the TV on your network. If it finds nothing, or several devices have debugging on, use the connection port:

```bash
scripts/setup-tv.sh <IP:port>
```

Always install with this script. A plain `adb install` leaves out the permissions and does not turn the service on. Script messages follow the computer's language; put `LANG=en` in front of the command to force English.

### 4. Set the PIN

1. On the TV, open TV Reminder and set a 4-digit PIN. **Nothing is counted until a PIN is set.**
2. Enter the PIN to open the home page. You should see four ✓ marks on a TCL TV, three on other brands.

It is worth trying it once right away: open "Time limits", lower the YouTube limit to 5 minutes and the time between reminders to 1 minute, open YouTube, wait for the lock, then set the times back.

### Language

The app is in Vietnamese when the TV is set to Vietnamese, and in English for every other language. From Android 13 on, you can choose a language for this app alone:

```bash
adb -s <IP:port> shell cmd locale set-app-locales com.giapmn.tvreminder --locales en
```

Use `vi` for Vietnamese.

### Updating

Get the new code and repeat step 3. The PIN and settings are kept. Build on the same computer as the first time: the APK is signed with that computer's own debug key, and Android refuses an update signed with a different key. To move to another computer, [uninstall](#uninstall) first, then install again.

## Everyday use

- **When a reminder or the lock is on screen:** choose "Parent", enter the PIN, then start counting from zero, allow another 15 minutes, or turn the limits off for 1 hour, 2 hours or until the TV is turned off.
- **Before a long movie for the grown-ups:** open TV Reminder → "Pause or start over".
- **Changing the times:** open "Time limits". Saving starts the session over from zero.
- **Changing the messages:** open "Messages" and type your own. Leave a field empty to use the default.
- **Music apps:** open "Counted apps" and switch them to "Not counted". Switch other YouTube players, such as SmartTube, to "YouTube".
- **TV Settings** also asks for the PIN, so children cannot turn the service off there. You can turn this off on the home page.

After 5 wrong PINs you wait 1 minute, after 5 more 5 minutes, then 15 minutes each time.

## Forgot the PIN

1. On the TV, open TV Reminder and press "Forgot PIN?". This only turns wireless debugging back on, because Android may turn it off after a restart. The TV must be on Wi-Fi, and if it asks, tick "Always allow on this network" and choose "Allow".
2. On the computer you installed from, run:

   ```bash
   scripts/setup-tv.sh auto --reset
   ```

   This erases the PIN and all settings.
3. Open TV Reminder again and set a new PIN.

If the TV is locked, wait for the break to end so it unlocks by itself, then do step 1. It does no harm if a child presses "Forgot PIN?": step 2 only works from a paired computer.

Without that computer, the only ways left are starting the TV in safe mode to reach Settings, or a factory reset.

## Uninstall

Open TV Reminder, enter the PIN, choose "Uninstall this app" → "Continue", then choose OK in the system dialog. The system refuses to uninstall it from the home screen, the Play Store or with `adb uninstall`. If you forgot the PIN, follow the section above first.

If you cancel at the system dialog, the uninstall protection is already gone and the home page shows ✗. Run `scripts/setup-tv.sh auto` again to restore it.

After uninstalling, to let the TV forget computers after 7 days without a connection again, as it does by default, run:

```bash
adb -s <IP:port> shell settings delete global adb_allowed_connection_time
```

## Troubleshooting

| Problem | What to do |
|---|---|
| `SDK location not found` when building | Set `ANDROID_HOME` as in step 1, or open the project once in Android Studio |
| `auto` does not find the TV | The TV must be on and on the same network. The debugging port changes every time the TV restarts; look it up in Settings and run `scripts/setup-tv.sh <IP:port>` |
| "Could not install" when updating | Usually the APK was built on another computer, so the signing key differs. See [Updating](#updating) |
| "Timer service" shows ✗ on the home page | Press "Turn on the timer service". If it is still ✗, run `scripts/setup-tv.sh auto` again |
| No counting after a power cut | The TCL TV took back the auto-start permission, usually because "Auto manager" was turned on in Safety Guard. Turn it off and run `scripts/setup-tv.sh auto` again |

When you report a problem, include the TV brand and model, the Android version, which app was open, and the log:

```bash
adb -s <IP:port> logcat -d -s TvReminder > tv-log.txt
```

The log contains the names of opened apps and the times they were opened, but no PIN. Read it and remove anything you do not want to make public before posting. Log messages are partly in Vietnamese. Issues in English are welcome.

## What it cannot block

- Starting the TV in safe mode, a factory reset, or watching on another device.
- The voice assistant still hears commands while the TV is locked, although nothing shows and there is no sound.
- Turning the picture off to listen only may still count as watching.
- If the service dies while a child is watching and the TV is then restarted, that gap counts as rest.
- If you change the limits while the service is off, the time already watched is kept instead of starting from zero.

## Permissions and privacy

The app **does not ask for internet access**, so it cannot send anything out. All data stays on the TV.

| Permission | What it is for |
|---|---|
| Accessibility service | To know which app is open, draw the reminder and lock screens, and block keys while locked. It only takes the app's name and does not read what is on screen |
| Device administrator | Only so the system refuses to uninstall the app; no other admin policy is declared |
| `WRITE_SECURE_SETTINGS` | To turn the service back on if it is turned off, and to turn on wireless debugging when "Forgot PIN?" is pressed |
| Start with the TV | To check the service after the TV starts |
| Request uninstall | To open the uninstall dialog for this app itself |

- **Stored on the TV:** settings, the PIN as a salted hash, the minutes of the current session, and a log of opened app names and times (roughly the last 512 KB).
- **`setup-tv.sh` changes two more things on the TV:** it lets the app start automatically (if the TV has that permission), and it makes the TV remember paired computers forever instead of forgetting them after 7 days. That is what keeps the way back in open if you forget the PIN.
- A paired computer can control the TV while wireless debugging is on. You can turn debugging off after installing; "Forgot PIN?" turns it on again when needed.

## For developers

```bash
./gradlew testDebugUnitTest                 # counting rules, PIN, Settings gate, storage
./gradlew lintDebug                         # also fails if a string lacks a translation
./gradlew assembleDebug -PtimeScale=60      # 1 minute becomes 1 second, for the emulator
scripts/setup-tv.sh <emulator> app/build/outputs/apk/debug/app-debug.apk
```

- `domain/`: all the rules, plain Kotlin with no Android dependency. Start reading at `SessionEngine`.
- `service/`: `TvGuardService` is the accessibility service. Every second it reads which app is open, passes it to `SessionEngine` and draws the result through `PromptPresenter`.
- `data/`: stores the session and settings with DataStore.
- `ui/`: the reminder, lock and settings screens, written with Compose for TV.
- `res/values/strings.xml` is English, `res/values-vi/strings.xml` is Vietnamese. To add a language, add another `values-<code>` folder.

Keep `targetSdk` at 34: from SDK 35 on, a background app cannot take audio focus, so it could not stop the video.

Code comments, test names, [CLAUDE.md](CLAUDE.md) (architecture and platform constraints) and [plan.md](plans/261230-1817-tv-reminder/plan.md) (design decisions) are in Vietnamese.

## License

[MIT](LICENSE). You install it on your TV at your own risk.

This is a personal project, not affiliated with Google, YouTube or TCL. Names and trademarks belong to their owners.
