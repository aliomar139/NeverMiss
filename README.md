<div align="center">

# NeverMiss
### *Keep a local history of notifications Android delivers.*

[![Android](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84.svg?style=for-the-badge&logo=android)](https://www.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin%202.0-7F52FF.svg?style=for-the-badge&logo=kotlin)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-4285F4.svg?style=for-the-badge&logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![Room Database](https://img.shields.io/badge/Storage-100%25%20On--Device%20Room-FF6F00.svg?style=for-the-badge&logo=sqlite)](https://developer.android.com/training/data-storage/room)
[![Privacy First](https://img.shields.io/badge/Privacy-Zero%20Network%20%7C%20No%20Tracking-00C853.svg?style=for-the-badge&logo=adguard)](https://github.com)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=for-the-badge)](https://opensource.org/licenses/MIT)

</div>

---

## 🌟 Overview

**NeverMiss** is a private notification history app for Android. It captures notifications through Android's `NotificationListenerService` and stores them in an on-device database.

NeverMiss keeps a history of notifications Android makes available while recording is active. Muted messages, hidden content, and notifications missed during a disconnect may be unavailable.

---

## 🚀 Key Features

- 💬 **Deleted Message Recovery & Chat Threading**:
  - Automatically reconstructs conversational threads from messaging apps (**WhatsApp**, **WhatsApp Business**, **Telegram**, **Signal**, **Facebook Messenger**, **Instagram Direct**, **Viber**, **SMS/RCS**, **Discord**, **Slack**, and more).
  - Preserves deleted messages even after "Delete for Everyone" is triggered by the sender.
  - Dedicated **Full Chat View** with chronological message ordering, message selection, copy, and export.

- 🔒 **100% Private, Offline & Secure**:
  - **Offline capture**: The APK has no Internet permission. Android backup and device transfer exclude the notification database.
  - **100% Local Storage**: All logs, chats, and metadata are securely stored on your device using Android Jetpack Room (SQLite).
  - **No Analytics / No Telemetry**: No third-party SDKs, tracking pixels, or external servers.

- ⚡ **Intelligent Deduplication & Streamlined Timeline**:
  - Automatic filtering and collapsing of spammy progress bars (download meters, sync bars, media player playback state changes).
  - Distinguishes between new conversations, incoming alerts, and system telemetry.

- 🔍 **Search & Filters**:
  - Search notification contents, titles, and senders.
  - Granular filtering by Category (*Messaging*, *Progress*, *System*, *Standard*), App, and Date Ranges (*Today*, *Yesterday*, *Last 7 Days*, *All Time*).

- ⏱️ **Flexible Retention Policies & Storage Limits**:
  - Configure granular retention policies globally, per app, or per individual chat thread:
    - **Permanent**: Never expires until manually deleted.
    - **Temporary (Auto-Expire)**: Automatically purge logs after 1 Day, 3 Days, 7 Days, or 30 Days.
    - **Ignore**: Exclude privacy-sensitive apps (e.g. banking, password managers, 2FA authenticators) from recording.

- 📤 **Comprehensive Data Export**:
  - Export your notifications or specific chat threads into **TXT**, **CSV**, or **JSON** formats with a single tap.
  - Quick multi-select copy to clipboard for fast sharing.

- 🎨 **Modern Material Design 3 Interface**:
  - Clean, high-contrast layouts with distinct borders and subtle elevation.
  - Full support for **Light Mode (Default)**, **Dark Mode**, and **System Default**.

- 🔋 **Minimal Battery & Resource Footprint**:
  - Event-driven background architecture with coroutine flows and zero active battery polling.

---

## 🛠️ Architecture & Tech Stack

- **UI Framework**: Modern declarative UI built with **Jetpack Compose** and **Material Design 3 (M3)**.
- **Architecture**: **MVVM (Model-View-ViewModel)** with Kotlin Coroutines & StateFlow.
- **Local Persistence**: **Jetpack Room Database** with modern type converters and indexing.
- **Service Layer**: Native Android `NotificationListenerService` with auto-rebind health checks.
- **Settings Store**: **Jetpack DataStore** for persistent preferences (Theme, retention defaults, app policies).

---

## 📱 Supported Apps & Use Cases

| Category | Supported Applications & Services |
| :--- | :--- |
| **Instant Messengers** | WhatsApp, WhatsApp Business, Telegram, Signal, Viber, WeChat, LINE, KakaoTalk |
| **Social Platforms** | Instagram Direct, Facebook Messenger, X / Twitter, Threads, Reddit, Discord, Snapchat |
| **Work & Productivity** | Slack, Microsoft Teams, Skype, Google Chat, Asana, Trello |
| **SMS & System** | Google Messages, Samsung Messages, Default SMS/MMS, Android System alerts, Package Installer |
| **Email & Delivery** | Gmail, Outlook, Yahoo Mail, Uber, Amazon, DoorDash, Food Delivery updates |

---

## 📥 Installation & Setup

1. Download the latest release APK from the [Releases](../../releases) tab.
2. Install the APK on your Android device (Android 8.0 Oreo or newer).
3. Open **NeverMiss** and follow setup to grant notification access (`android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`).
4. Check the Status tab for the listener connection. Review battery settings if your phone pauses background capture.
5. Send a notification from another app and confirm it appears in Timeline.

---

## Build locally

Use JDK 17 or newer and install Android SDK 36.1. On Windows, run
`.gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.

If this Windows user already has the NeverMiss local signing key, run
`powershell -File .uild-local-release.ps1`. Install
`appuildoutputsapkeleaseapp-release.apk` to update the local release.
Keep the signing key and its password available for future updates.

---

## 🏷️ Keywords & SEO

`notification history log` • `whatsapp deleted messages recovery` • `recover deleted whatsapp messages` • `unseen messenger` • `notification saver` • `notification logger` • `anti-delete messages` • `save notifications android` • `chat history recorder` • `private notification log` • `read deleted messages` • `notification tracker` • `local room database` • `jetpack compose notification listener` • `android message backup`

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
