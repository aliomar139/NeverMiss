# Changelog

## 2.0.0

First public release.

### Changed
- New app ID, `io.github.aliomar139.nevermiss`. It installs next to version 1.3 and can't read its history. Export what you need from 1.3 first.
- Android 8.0 is now the oldest supported version.
- Clearer wording across the app.

### Fixed
- A gap is now logged when Android kills the recorder. Before, Status could claim full coverage.
- Notifications with several lines were saved twice after a restart.
- Alerts that carry an old date, such as a late-synced email, are now saved. Before, they counted as already expired.
- Rotating the phone no longer closes the open app or chat.
- The setup screen no longer flashes at start-up.
- The Status card stays usable at large text sizes.
- Messages with the same time are shown in the right order.
- Chrome and Play Store notifications are no longer labelled System.
- The copy button next to a link now copies it instead of opening it.
- Each group message is listed under its own sender when several arrive at once.
