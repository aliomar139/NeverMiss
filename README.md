<div align="center">
  <img src="docs/images/icon.svg" alt="" width="88" height="88">
  <h1>NeverMiss</h1>
  <p>A private notification history for Android that tells you when it missed something.</p>

[![CI](https://github.com/aliomar139/NeverMiss/actions/workflows/ci.yml/badge.svg)](https://github.com/aliomar139/NeverMiss/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/aliomar139/NeverMiss)](https://github.com/aliomar139/NeverMiss/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](LICENSE)
</div>

| History | Chats | Gaps | Dark |
| --- | --- | --- | --- |
| <img src="docs/images/history-light.png" width="200" alt="History screen: recording is on, eight saved notifications in a list"> | <img src="docs/images/chat-light.png" width="200" alt="A group chat rebuilt from its notifications, with sender and time"> | <img src="docs/images/gaps-light.png" width="200" alt="Status screen listing two times the recorder was off"> | <img src="docs/images/history-dark.png" width="200" alt="History screen in the dark theme"> |

<sub>Drawn by the app's own screenshot tests with made-up data.</sub>

NeverMiss saves notifications as Android delivers them, so you can still read one after you swiped it away or the sender deleted the message. The history stays on your phone. The app has no internet permission.

<details>
<summary>Watch it save two notifications and show a gap (12 seconds)</summary>
<br>
<img src="docs/images/demo.gif" width="340" alt="Two notifications arrive and are saved, the group chat opens, and the Status tab lists a 15 second recording gap">

Recorded on an Android 15 emulator. The sender is called Shell because the test notifications come from Android's command line.
</details>

## Install

1. Download the APK from the [latest release](https://github.com/aliomar139/NeverMiss/releases/latest).
2. Open it on a phone with Android 8.0 or newer, and allow the install when Android asks.
3. Open NeverMiss and grant notification access.

Some phones stop background apps to save battery. If the Status tab shows gaps, turn off battery optimization for NeverMiss.

NeverMiss is not registered with Google's [developer verification](https://developer.android.com/developer-verification/guides). Google plans to apply it to all apps on certified phones in 2027, so installing may take extra steps then.

## What it does

- **Groups messages into chats** when an app sends conversation details with its notifications.
- **Skips noise.** A download that updates 100 times is saved once, and repeated alerts are not saved again.
- **Shows its own gaps.** If Android stops the recorder, the Status tab lists when it was off.
- **Keeps what you choose.** Set a rule per app or chat: keep, delete after a set time, or never save. The default is one week.
- **Finds and exports.** Search, filter by type, app or date, and export to TXT, CSV or JSON.

## Limits

- It can only save what Android puts in a notification. Muted chats, hidden previews and messages read in the app don't appear.
- It can't recover anything sent before you installed it, or while the recorder was off. A notification still on screen when the recorder comes back is saved.
- The history is not encrypted by the app and has no lock of its own. Anyone who can open your unlocked phone can read it.
- Exported files leave the app's protection. Share them with care.

## Permissions

| Permission | Why |
| --- | --- |
| Notification access | To read and save notifications. You grant it in Android settings and can remove it there. |
| Run at startup | To keep deleting expired history on schedule after a restart. |

The build removes the internet permission, and the database is left out of Android backups.

## How it works

```mermaid
flowchart LR
  A[Android notification] --> B[NotificationRecorderService]
  B --> C[NotificationProcessor]
  C -->|repeat or progress update| X[Skipped]
  C -->|new| D[(Room database)]
  D --> E[MainViewModel]
  E --> F[Compose screens]
  G[ExpiredHistoryJob] -->|deletes expired rows| D
```

Kotlin, Jetpack Compose with Material 3, Room, DataStore and coroutines. [CONTRIBUTING.md](CONTRIBUTING.md) explains where things are.

## Build

You need JDK 21 or newer and the Android SDK.

```bash
git clone https://github.com/aliomar139/NeverMiss.git
cd NeverMiss
./gradlew :app:assembleDebug
```

On Windows, use `.\gradlew.bat` instead of `./gradlew`. The APK is saved to `app/build/outputs/apk/debug/`.

## License

[MIT](LICENSE)
