# NeverMiss design

Material You with a fixed red seed, based on the reference provided for NeverMiss. Use warm blush surfaces in light mode and dark burgundy surfaces in dark mode. Reserve saturated red for the brand, primary actions, and selected states. Keep warning and recording status distinct with both labels and semantic colors.

Use Android system typography with compact metadata and larger section headings. The history screen starts with the title, recording summary, and search. Keep category and date controls together. Use full-width notification rows with one border and keep secondary actions available from the row menu. The four native destinations are History, Apps, Status, and Settings.

## Implementation

- Color and status roles live in `ui/theme/Color.kt`. Font, spacing, and shape tokens live alongside it.
- Use outlined navigation icons and filled icons for the selected destination. Keep Material touch targets and system bar insets.
- Use solid fills and static brand geometry. Limit animation to state changes. Use real counts, record text, and recording status.
- Keep the Android package, existing recording behavior, and stored history compatible with the previous build.

Run `gradlew.bat :app:lintDebug :app:testDebugUnitTest :app:verifyRoborazziDebug` before handing off visual changes.
