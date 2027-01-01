# Design

## Decisions

- **The page reports its language.** A script that runs at the start of every calendar page reads `<html lang>` once the page is loaded and on every change, and sends it to the app through a web message listener. Both are limited by the web engine to the origin `https://calendar.<HOMEBUDDY_DOMAIN>`, so authBuddy's English pages cannot reset the choice. Asking the page after each load would miss a change made in the settings. An engine without these features leaves the app English.
- **Only `de` and `en`** are accepted from the page; anything else counts as English.
- **Texts are set from code** with a context for the stored language, also those that the layout names. The device's language must not decide, which the layout's own lookup would do.
- **No switch in the app** and no per-app language of Android 13: the tablet has Android 8, and a second setting could contradict the calendar's.
