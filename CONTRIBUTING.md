# Contributing

Bug reports and small pull requests are welcome. For a larger change, open an issue first.

## Where things are

Everything is under `app/src/main/java/io/github/aliomar139/nevermiss/`.

| Folder | Holds | A change here affects |
| --- | --- | --- |
| `service/` | The notification listener and the cleanup job | What is captured, and gap tracking |
| `domain/engine/` | Parsing, duplicate detection, progress filtering | What is saved. Add a test |
| `data/local/` | Room entities, queries and migrations | Existing users' history. Raise the version and add a migration |
| `data/repository/` | Database and preferences access, exports | Every screen |
| `ui/screens/` | One folder per tab | That tab |
| `ui/theme/` | Colors, type, spacing, shapes | Every screen. Read [DESIGN_RULES.md](DESIGN_RULES.md) |

Database schemas are saved in `app/schemas/`. Commit the new file when the version changes.

## Test

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The tests run on your computer, no phone needed. To try capture by hand, post a notification to a device or emulator:

```bash
adb shell cmd notification post -t "Sara" demo "See you at five"
```

## Pull requests

Keep each one to a single topic, say how you tested it, and add a screenshot for visual changes. Never include real notifications in screenshots, tests or issues.
